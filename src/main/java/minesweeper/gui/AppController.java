package minesweeper.gui;

import minesweeper.client.Client;
import minesweeper.client.MessageListener;
import minesweeper.protocol.MessageType;
import minesweeper.protocol.ProtocolMessage;
import minesweeper.protocol.dto.*;
import minesweeper.util.JsonUtils;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Связывает GUI и сеть. Действия пользователя превращает в сообщения,
 * сообщения сервера - в обновления панелей. Все обработчики сообщений
 * выполняются в EDT.
 */
public class AppController implements MenuActions, LobbyActions, GameActions {
    private enum Phase { MENU, CONNECTING, LOBBY, GAME, RECONNECTING, RESULT }

    private static final int DEFAULT_PORT = 5555;
    private static final int RECONNECT_SECONDS = 30;
    private static final int RECONNECT_TRY_MS = 2000;
    private String serverHost;
    private int serverPort;
    private String sessionToken;
    private Timer reconnectTimer;
    private long reconnectDeadline;
    private boolean reconnectAttemptInProgress;

    private MainFrame frame;
    private ResultPanel resultPanel;
    private volatile Client client;
    private Phase phase = Phase.MENU;

    private String myPlayerId;
    private String myNickname;
    private String serverAddress;
    private boolean pendingCreate;
    private String pendingJoinCode;
    private List<PlayerInfoData> players = new ArrayList<>();

    private final Preferences prefs = Preferences.userNodeForPackage(AppController.class);
    private final ExecutorService sendExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "client-sender");
        thread.setDaemon(true);
        return thread;
    });
    private String roomCode;
    private boolean rejoinFromMenu;

    public void attach(MainFrame frame) {
        this.frame = frame;
        resultPanel = new ResultPanel(this::backToMenu);
        frame.addScreen(MainFrame.RESULT, resultPanel);
        frame.getMenuPanel().setConnectionStatus(false, "Нет соединения");
    }

    private String sessionKey(String code) {
        return "session" + (serverAddress + "|" + code + "|" + myNickname).hashCode();
    }

    public void shutdown() {
        stopReconnectTimer();
        disconnect();
        sendExecutor.shutdownNow();
    }

    // MenuActions

    @Override
    public void onCreateRoom(String address, String nickname) {
        startConnection(address, nickname, true, null);
    }

    @Override
    public void onJoinRoom(String address, String nickname, String roomCode) {
        startConnection(address, nickname, false, roomCode);
    }

    @Override
    public void onExit() {
        shutdown();
        System.exit(0);
    }

    // LobbyActions

    @Override
    public void onReadyChanged(boolean ready) {
        send(MessageType.READY, new ReadyData(ready));
    }

    @Override
    public void onLeaveRoom() {
        // Сначала гарантированно ставим LEAVE_ROOM в сеть, затем закрываем соединение.
        send(MessageType.LEAVE_ROOM, null, () -> {
            frame.getLobbyPanel().resetState();
            backToMenu();
        });
    }

    //  GameActions

    @Override
    public void onOpenCell(int x, int y) {
        send(MessageType.OPEN_CELL, new CellCoordsData(x, y));
    }

    @Override
    public void onPlaceFlag(int x, int y, boolean flagged) {
        send(MessageType.PLACE_FLAG, new FlagData(x, y, flagged));
    }

    @Override
    public void onUseAbility(AbilityType type, AreaData target) {
        send(MessageType.USE_ABILITY, new AbilityRequestData(type, target));
    }

    @Override
    public void onSendChat(String text) {
        send(MessageType.CHAT, new ChatMessageData(null, null, text));
    }

    // Подключение

    private void startConnection(String address, String nickname, boolean create, String joinCode) {
        if (phase != Phase.MENU) {
            return;
        }

        final String host;
        final int port;
        try {
            int colon = address.lastIndexOf(':');
            host = colon < 0 ? address : address.substring(0, colon);
            port = colon < 0 ? DEFAULT_PORT : Integer.parseInt(address.substring(colon + 1));
            if (host.isBlank() || port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            frame.getMenuPanel().showMessage("Адрес сервера: хост или хост:порт");
            return;
        }

        disconnect();
        phase = Phase.CONNECTING;
        myNickname = nickname;
        serverAddress = address;
        serverHost = host;
        serverPort = port;
        pendingCreate = create;
        pendingJoinCode = joinCode;
        players = new ArrayList<>();

        MenuPanel menu = frame.getMenuPanel();
        menu.showMessage(" ");
        menu.setBusy(true);
        menu.setConnectionStatus(false, "Подключение...");

        String saved = create ? null : prefs.get(sessionKey(joinCode), null);
        rejoinFromMenu = saved != null;
        if (rejoinFromMenu) {
            phase = Phase.RECONNECTING;
            sessionToken = saved;
            roomCode = joinCode;
        }

        Client c = new Client();
        client = c;
        new Thread(() -> {
            try {
                c.connect(host, port, listenerFor(c));
                if (saved != null) {
                    c.send(MessageType.RECONNECT, new ReconnectData(saved));
                } else {
                    c.send(MessageType.CONNECT, new ConnectData(nickname));
                }
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {
                    if (client == c) {
                        failToMenu("Не удалось подключиться к серверу");
                    }
                });
            }
        }, "connect").start();
    }

    private MessageListener listenerFor(Client c) {
        return new MessageListener() {
            @Override
            public void onMessage(ProtocolMessage message) {
                SwingUtilities.invokeLater(() -> {
                    if (client == c) {
                        handle(message);
                    }
                });
            }

            @Override
            public void onDisconnected() {
                SwingUtilities.invokeLater(() -> {
                    if (client == c) {
                        if (phase == Phase.RECONNECTING) {
                            client = null;
                            reconnectAttemptInProgress = false;
                        }
                        connectionLost();
                    }
                });
            }
        };
    }

    private void send(MessageType type, Object data) {
        send(type, data, null);
    }

    private void send(MessageType type, Object data, Runnable afterSend) {
        Client c = client;
        if (c == null) {
            if (afterSend != null) {
                afterSend.run();
            }
            return;
        }
        sendExecutor.execute(() -> {
            if (client != c) {
                return;
            }
            try {
                c.send(type, data);
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {
                    if (client == c) {
                        connectionLost();
                    }
                });
            } finally {
                if (afterSend != null) {
                    SwingUtilities.invokeLater(afterSend);
                }
            }
        });
    }

    private void disconnect() {
        Client c = client;
        client = null;
        if (c != null) {
            try {
                c.close();
            } catch (IOException ignored) {
            }
        }
        reconnectAttemptInProgress = false;
    }

    private void connectionLost() {
        switch (phase) {
            case GAME -> beginReconnect();
            case MENU, RESULT, RECONNECTING -> {
            }
            default -> failToMenu("Соединение с сервером потеряно");
        }
    }

    private void beginReconnect() {
        rejoinFromMenu = false;
        disconnect();
        phase = Phase.RECONNECTING;
        reconnectAttemptInProgress = false;
        reconnectDeadline = System.currentTimeMillis() + RECONNECT_SECONDS * 1000L;
        GamePanel game = frame.getGamePanel();
        game.setPaused(true, "Соединение потеряно. Матч на паузе.");
        game.startReconnectCountdown(RECONNECT_SECONDS);
        game.setConnectionStatus(false, "Переподключение...");
        reconnectTimer = new Timer(RECONNECT_TRY_MS, e -> tryReconnect());
        reconnectTimer.setInitialDelay(0);
        reconnectTimer.start();
    }

    private void tryReconnect() {
        if (phase != Phase.RECONNECTING) {
            stopReconnectTimer();
            return;
        }
        long left = (reconnectDeadline - System.currentTimeMillis() + 999) / 1000;
        if (left <= 0) {
            stopReconnectTimer();
            failToMenu("Не удалось вернуться в матч");
            return;
        }
        frame.getGamePanel().setConnectionStatus(false, "Переподключение... " + left + " с");
        if (reconnectAttemptInProgress) {
            return;
        }
        reconnectAttemptInProgress = true;

        Client c = new Client();
        client = c;
        String host = serverHost;
        int port = serverPort;
        String token = sessionToken;
        new Thread(() -> {
            try {
                c.connect(host, port, listenerFor(c));
                c.send(MessageType.RECONNECT, new ReconnectData(token));
            } catch (IOException e) {
                try {
                    c.close();
                } catch (IOException ignored) {
                }
                SwingUtilities.invokeLater(() -> {
                    if (client == c && phase == Phase.RECONNECTING) {
                        client = null;
                        reconnectAttemptInProgress = false;
                    }
                });
            }
        }, "reconnect").start();
    }

    private void stopReconnectTimer() {
        if (reconnectTimer != null) {
            reconnectTimer.stop();
            reconnectTimer = null;
        }
    }

    private void failToMenu(String text) {
        stopReconnectTimer();
        disconnect();
        phase = Phase.MENU;
        sessionToken = null;
        myPlayerId = null;
        roomCode = null;
        rejoinFromMenu = false;
        frame.getGamePanel().resetForMenu();
        MenuPanel menu = frame.getMenuPanel();
        menu.setBusy(false);
        menu.setConnectionStatus(false, "Нет соединения");
        menu.showMessage(text);
        frame.showMenu();
    }

    private void backToMenu() {
        stopReconnectTimer();
        disconnect();
        phase = Phase.MENU;
        sessionToken = null;
        myPlayerId = null;
        roomCode = null;
        rejoinFromMenu = false;
        frame.getGamePanel().resetForMenu();
        MenuPanel menu = frame.getMenuPanel();
        menu.setBusy(false);
        menu.setConnectionStatus(false, "Нет соединения");
        menu.showMessage(" ");
        frame.showMenu();
    }

    // Сообщения сервера

    private void handle(ProtocolMessage m) {
        try {
            switch (m.getType()) {
                case CONNECT_RESULT -> onConnectResult(m);
                case ROOM_UPDATE -> onRoomUpdate(m);
                case GAME_START -> onGameStart(m);
                case CELL_RESULT -> onCellResult(m);
                case FLAG_RESULT -> {
                    FlagData f = JsonUtils.data(m, FlagData.class);
                    frame.getGamePanel().setFlag(f.getX(), f.getY(), f.isFlagged());
                }
                case PLAYER_PROGRESS -> onProgress(m);
                case CHAT -> onChat(m);
                case GAME_PAUSED -> onPaused(m);
                case GAME_RESUMED -> frame.getGamePanel().setPaused(false, null);
                case RECONNECT_TIMEOUT ->
                        frame.getGamePanel().setPaused(true, "Время ожидания соперника вышло.");
                case GAME_OVER -> onGameOver(m);
                case ERROR -> onError(m);
                case ABILITY_RESULT -> frame.getGamePanel().setCharges(
                        JsonUtils.data(m, AbilityResultData.class).getChargesLeft());
                case ABILITY_EFFECT -> {
                    EffectData d = JsonUtils.data(m, EffectData.class);
                    frame.getGamePanel().addEffect(d.getEffectId(), d.getAbilityType(),
                            d.getTargetPlayerId().equals(myPlayerId), d.getTarget(),
                            d.getDurationSeconds());
                }
                case EFFECT_EXPIRED -> frame.getGamePanel().removeEffect(
                        JsonUtils.data(m, EffectExpiredData.class).getEffectId());
                default -> {
                }
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
    }

    private void onConnectResult(ProtocolMessage m) {
        ConnectResultData d = JsonUtils.data(m, ConnectResultData.class, "playerId");
        myPlayerId = d.getPlayerId();
        if (d.getSessionToken() != null) {
            sessionToken = d.getSessionToken();
        }
        if (phase == Phase.RECONNECTING) {
            reconnectAttemptInProgress = false;
            // После CONNECT_RESULT сервер пришлёт GAME_START и полное состояние поля.
            return;
        }
        frame.getMenuPanel().setConnectionStatus(true, "Подключено: " + serverAddress);
        if (pendingCreate) {
            send(MessageType.CREATE_ROOM, null);
        } else {
            send(MessageType.JOIN_ROOM, new RoomCodeData(pendingJoinCode));
        }
    }

    private void onRoomUpdate(ProtocolMessage m) {
        RoomUpdateData d = JsonUtils.data(m, RoomUpdateData.class);
        roomCode = d.getRoomCode();
        players = d.getPlayers() == null ? new ArrayList<>() : d.getPlayers();
        LobbyPanel lobby = frame.getLobbyPanel();

        if (phase == Phase.CONNECTING) {
            phase = Phase.LOBBY;
            lobby.resetState();
            lobby.setRoomCode(d.getRoomCode());
            frame.getMenuPanel().setBusy(false);
            frame.showLobby();
        }
        if (phase != Phase.LOBBY) {
            return;
        }

        List<LobbyPanel.PlayerInfo> infos = new ArrayList<>();
        for (PlayerInfoData p : players) {
            boolean me = p.getPlayerId().equals(myPlayerId);
            infos.add(new LobbyPanel.PlayerInfo(p.getNickname() + (me ? " (вы)" : ""), p.isReady()));
            if (me) {
                lobby.setMyReady(p.isReady());
            }
        }
        lobby.setPlayers(infos);
    }

    private void onGameStart(ProtocolMessage m) {
        GameStartData d = JsonUtils.data(m, GameStartData.class);
        String opponent = "Соперник";
        for (PlayerInfoData p : players) {
            if (!p.getPlayerId().equals(myPlayerId)) {
                opponent = p.getNickname();
            }
        }
        phase = Phase.GAME;
        frame.getGamePanel().startGame(d.getRows(), d.getColumns(), d.getSafeCellCount(),
                myNickname, opponent);
        frame.showGame();
        frame.getMenuPanel().setBusy(false);
        if (sessionToken != null) {
            prefs.put(sessionKey(roomCode), sessionToken);
        }
    }

    private void onCellResult(ProtocolMessage m) {
        CellResultData d = JsonUtils.data(m, CellResultData.class);
        GamePanel game = frame.getGamePanel();
        if (d.getCells() != null) {
            boolean restoringSnapshot = m.getRequestId() == null;
            boolean animateMine = !restoringSnapshot && d.getStunRemainingMs() > 0;
            boolean mineAnimationUsed = false;
            for (OpenedCellData c : d.getCells()) {
                if (c.getResult() == CellOutcome.MINE) {
                    boolean animateThisMine = animateMine && !mineAnimationUsed;
                    game.showMine(c.getX(), c.getY(), animateThisMine);
                    if (animateThisMine) {
                        mineAnimationUsed = true;
                    }
                } else {
                    int around = c.getAdjacentMines() == null ? 0 : c.getAdjacentMines();
                    game.showOpenedCell(c.getX(), c.getY(), around);
                }
            }
        }
        game.setMyProgress(d.getOpenedSafeCount());
        game.setStreak(d.getStreak());
        if (m.getData().has("charges")) {
            game.setCharges(m.getData().get("charges").getAsInt());
        }
        if (d.getStunRemainingMs() > 0) {
            game.showMineStun((int) Math.ceil(d.getStunRemainingMs() / 1000.0));
        }
    }

    private void onProgress(ProtocolMessage m) {
        GamePanel game = frame.getGamePanel();
        for (PlayerProgressData p : JsonUtils.data(m, ProgressUpdateData.class).getPlayers()) {
            if (p.getPlayerId().equals(myPlayerId)) {
                game.setMyProgress(p.getOpenedSafeCount());
            } else {
                game.setOpponentProgress(p.getOpenedSafeCount());
            }
        }
    }

    private void onChat(ProtocolMessage m) {
        ChatMessageData d = JsonUtils.data(m, ChatMessageData.class);
        boolean mine = d.getSenderId() != null && d.getSenderId().equals(myPlayerId);
        frame.getGamePanel().addChatMessage(mine ? "Вы" : d.getNickname(), d.getText());
    }

    private void onPaused(ProtocolMessage m) {
        int seconds = RECONNECT_SECONDS;
        if (m.getData().has("reconnectTimeoutSeconds")) {
            seconds = m.getData().get("reconnectTimeoutSeconds").getAsInt();
        }
        GamePanel game = frame.getGamePanel();
        game.setPaused(true, "Соперник отключился. Матч на паузе.");
        game.startReconnectCountdown(seconds);
    }

    private void onGameOver(ProtocolMessage m) {
        GameOverData d = JsonUtils.data(m, GameOverData.class);
        boolean won = myPlayerId != null && myPlayerId.equals(d.getWinnerId());
        resultPanel.showResult(won, nameOf(d.getWinnerId()), nameOf(d.getLoserId()),
                reasonText(d.getReason(), won));
        phase = Phase.RESULT;
        stopReconnectTimer();
        if (roomCode != null) {
            prefs.remove(sessionKey(roomCode));
        }
        sessionToken = null;
        frame.getGamePanel().resetForMenu();
        frame.showScreen(MainFrame.RESULT);
    }

    private void onError(ProtocolMessage m) {
        ErrorData d = JsonUtils.data(m, ErrorData.class);
        String text = errorText(d.getCode(), d.getMessage());
        switch (phase) {
            case CONNECTING -> failToMenu(text);
            case LOBBY -> JOptionPane.showMessageDialog(frame, text, "Ошибка",
                    JOptionPane.WARNING_MESSAGE);
            case GAME -> frame.getGamePanel().addChatMessage("Система", text);
            case RECONNECTING -> {
                reconnectAttemptInProgress = false;
                System.out.println("Переподключение: " + d.getCode() + " " + d.getMessage());
                if (("INVALID_TOKEN".equals(d.getCode()) || "SESSION_NOT_FOUND".equals(d.getCode()))
                        && rejoinFromMenu) {
                    if (roomCode != null) {
                        prefs.remove(sessionKey(roomCode));
                    }
                    String address = serverAddress;
                    String nickname = myNickname;
                    boolean create = pendingCreate;
                    String code = pendingJoinCode;
                    disconnect();
                    phase = Phase.MENU;
                    sessionToken = null;
                    roomCode = null;
                    rejoinFromMenu = false;
                    startConnection(address, nickname, create, code);
                } else if ("INVALID_TOKEN".equals(d.getCode()) || "SESSION_NOT_FOUND".equals(d.getCode())) {
                    if (roomCode != null) {
                        prefs.remove(sessionKey(roomCode));
                    }
                    failToMenu(text);
                } else if (rejoinFromMenu) {
                    failToMenu(text);
                } else {
                    disconnect();
                }
            }
            default -> {
            }
        }
    }

    // Тексты

    private String nameOf(String playerId) {
        for (PlayerInfoData p : players) {
            if (p.getPlayerId().equals(playerId)) {
                return p.getNickname() + (playerId.equals(myPlayerId) ? " (вы)" : "");
            }
        }
        return "?";
    }

    private String reasonText(String reason, boolean won) {
        if ("DISCONNECT_TIMEOUT".equals(reason)) {
            return (won ? "Соперник не вернулся за " : "Вы не вернулись за ")
                    + RECONNECT_SECONDS + " секунд";
        }
        if ("ALL_CELLS_OPENED".equals(reason)) {
            return "Открыты все безопасные клетки";
        }
        if ("SURRENDER".equals(reason)) {
            return won ? "Соперник покинул матч" : "Вы покинули матч";
        }
        return reason == null ? "" : reason;
    }

    private String errorText(String code, String fallback) {
        if (code == null) {
            return fallback;
        }
        return switch (code) {
            case "ROOM_NOT_FOUND" -> "Комната с таким кодом не найдена";
            case "ROOM_FULL" -> "В комнате уже два игрока";
            case "GAME_ALREADY_STARTED" -> "Матч в этой комнате уже идёт";
            // Сервер передаёт полезное пояснение, например «Этот ник в комнате уже занят».
            case "INVALID_REQUEST" -> fallback;
            case "PLAYER_STUNNED" -> "Вы оглушены";
            case "SESSION_NOT_FOUND", "INVALID_TOKEN" -> "Не удалось восстановить матч: токен недействителен или время возвращения истекло";
            case "NO_CHARGES" -> "Не хватает зарядов";
            case "CELL_BLOCKED" -> "Клетка заблокирована способностью";
            default -> fallback;
        };
    }
}