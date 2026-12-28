package minesweeper.gui;

import minesweeper.client.Client;
import minesweeper.client.MessageListener;
import minesweeper.protocol.MessageType;
import minesweeper.protocol.ProtocolMessage;
import minesweeper.protocol.dto.CellCoordsData;
import minesweeper.protocol.dto.CellOutcome;
import minesweeper.protocol.dto.CellResultData;
import minesweeper.protocol.dto.ChatMessageData;
import minesweeper.protocol.dto.ConnectData;
import minesweeper.protocol.dto.ConnectResultData;
import minesweeper.protocol.dto.ErrorData;
import minesweeper.protocol.dto.FlagData;
import minesweeper.protocol.dto.GameOverData;
import minesweeper.protocol.dto.GameStartData;
import minesweeper.protocol.dto.OpenedCellData;
import minesweeper.protocol.dto.PlayerInfoData;
import minesweeper.protocol.dto.PlayerProgressData;
import minesweeper.protocol.dto.ProgressUpdateData;
import minesweeper.protocol.dto.ReadyData;
import minesweeper.protocol.dto.RoomCodeData;
import minesweeper.protocol.dto.RoomUpdateData;
import minesweeper.util.JsonUtils;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Связывает GUI и сеть. Действия пользователя превращает в сообщения,
 * сообщения сервера - в обновления панелей. Все обработчики сообщений
 * выполняются в EDT.
 */
public class AppController implements MenuActions, LobbyActions, GameActions {
    private enum Phase { MENU, CONNECTING, LOBBY, GAME, RESULT }

    private static final int DEFAULT_PORT = 5555;
    private static final int STUN_SECONDS = 3;
    private static final int RECONNECT_SECONDS = 30;

    private MainFrame frame;
    private ResultPanel resultPanel;
    private Client client;
    private Phase phase = Phase.MENU;

    private String myPlayerId;
    private String myNickname;
    private String serverAddress;
    private boolean pendingCreate;
    private String pendingJoinCode;
    private List<PlayerInfoData> players = new ArrayList<>();

    public void attach(MainFrame frame) {
        this.frame = frame;
        resultPanel = new ResultPanel(this::backToMenu);
        frame.addScreen(MainFrame.RESULT, resultPanel);
        frame.getMenuPanel().setConnectionStatus(false, "Нет соединения");
    }

    public void shutdown() {
        disconnect();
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
        // Отдельного сообщения о выходе нет: выход из комнаты = закрытие соединения
        frame.getLobbyPanel().resetState();
        backToMenu();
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
    public void onSendChat(String text) {
        send(MessageType.CHAT, new ChatMessageData(null, null, text));
    }

    // Подключение

    private void startConnection(String address, String nickname, boolean create, String joinCode) {
        final String host;
        final int port;
        try {
            int colon = address.lastIndexOf(':');
            host = colon < 0 ? address : address.substring(0, colon);
            port = colon < 0 ? DEFAULT_PORT : Integer.parseInt(address.substring(colon + 1));
            if (host.isBlank()) {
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
        pendingCreate = create;
        pendingJoinCode = joinCode;
        players = new ArrayList<>();

        MenuPanel menu = frame.getMenuPanel();
        menu.showMessage(" ");
        menu.setBusy(true);
        menu.setConnectionStatus(false, "Подключение...");

        Client c = new Client();
        client = c;
        new Thread(() -> {
            try {
                c.connect(host, port, listenerFor(c));
                c.send(MessageType.CONNECT, new ConnectData(nickname));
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
                        connectionLost();
                    }
                });
            }
        };
    }

    private void send(MessageType type, Object data) {
        Client c = client;
        if (c == null) {
            return;
        }
        try {
            c.send(type, data);
        } catch (IOException e) {
            connectionLost();
        }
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
    }

    private void connectionLost() {
        if (phase == Phase.MENU || phase == Phase.RESULT) {
            return;
        }
        failToMenu("Соединение с сервером потеряно");
    }

    private void failToMenu(String text) {
        disconnect();
        phase = Phase.MENU;
        MenuPanel menu = frame.getMenuPanel();
        menu.setBusy(false);
        menu.setConnectionStatus(false, "Нет соединения");
        menu.showMessage(text);
        frame.showMenu();
    }

    private void backToMenu() {
        disconnect();
        phase = Phase.MENU;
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
                default -> {
                }
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
    }

    private void onConnectResult(ProtocolMessage m) {
        myPlayerId = JsonUtils.data(m, ConnectResultData.class).getPlayerId();
        frame.getMenuPanel().setConnectionStatus(true, "Подключено: " + serverAddress);
        if (pendingCreate) {
            send(MessageType.CREATE_ROOM, null);
        } else {
            send(MessageType.JOIN_ROOM, new RoomCodeData(pendingJoinCode));
        }
    }

    private void onRoomUpdate(ProtocolMessage m) {
        RoomUpdateData d = JsonUtils.data(m, RoomUpdateData.class);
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
    }

    private void onCellResult(ProtocolMessage m) {
        CellResultData d = JsonUtils.data(m, CellResultData.class);
        GamePanel game = frame.getGamePanel();
        if (d.getCells() != null) {
            for (OpenedCellData c : d.getCells()) {
                if (c.getResult() == CellOutcome.MINE) {
                    game.showMineHit(c.getX(), c.getY(), STUN_SECONDS);
                } else {
                    int around = c.getAdjacentMines() == null ? 0 : c.getAdjacentMines();
                    game.showOpenedCell(c.getX(), c.getY(), around);
                }
            }
        }
        game.setMyProgress(d.getOpenedSafeCount());
        // Поле charges появится в CELL_RESULT после правки протокола
        if (m.getData().has("charges")) {
            game.setCharges(m.getData().get("charges").getAsInt());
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
            case "INVALID_REQUEST" -> "Некорректные данные";
            case "PLAYER_STUNNED" -> "Вы оглушены";
            default -> fallback;
        };
    }
}