package minesweeper.server;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import minesweeper.protocol.*;
import minesweeper.protocol.dto.*;
import minesweeper.util.JsonUtils;

class ClientHandler implements Runnable {
    private final Socket socket;
    private final Server server;
    private Thread writer;
    private final BlockingQueue<String> outbox = new LinkedBlockingQueue<>(2000);
    private final Set<String> seenIds = new LinkedHashSet<>();
    private long windowStart;
    private int windowCount;
    volatile Room room;
    volatile String playerId;
    String nickname, token;

    ClientHandler(Socket socket, Server server) { this.socket = socket; this.server = server; }

    @Override
    public void run() {
        try (socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            socket.setSoTimeout(15_000); // клиент шлёт PING каждые 5 с
            writer = new Thread(this::writeLoop, "writer");
            writer.start();
            server.timer.schedule(() -> {
                if (playerId == null) disconnect(); // так и не представился
            }, 10, TimeUnit.SECONDS);
            while (true) {
                String id = null;
                try {
                    String line = JsonUtils.readLine(in, 16384);
                    if (line == null) break;
                    if (flooding()) {
                        EventLog.add("Слишком много сообщений, отключаю " + nickname);
                        break;
                    }
                    ProtocolMessage m = JsonUtils.fromJson(line);
                    if (m.getType() == MessageType.PING) {
                        send(MessageType.PING, null, null);
                        continue;
                    }
                    id = m.getRequestId();
                    if (id != null && !remember(id))
                        throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Повторный requestId");
                    if (m.getData().entrySet().stream().anyMatch(e -> e.getValue().isJsonNull()))
                        throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Пустое поле в data");
                    handle(m);
                } catch (ProtocolException e) {
                    EventLog.add("Отклонён запрос " + nickname + ": " + e.getErrorCode() + ", " + e.getMessage());
                    send(MessageType.ERROR, id, new ErrorData(e.getErrorCode().name(), e.getMessage()));
                    if (e.getErrorCode() == ErrorCode.MESSAGE_TOO_LONG) break;
                } catch (RuntimeException e) {
                    EventLog.add("Внутренняя ошибка у " + nickname + ": " + e);
                    e.printStackTrace();
                    send(MessageType.ERROR, id,
                            new ErrorData(ErrorCode.INTERNAL_ERROR.name(), "Внутренняя ошибка сервера"));
                }
            }
            // даём отправить то, что уже в очереди (например, последний ERROR)
            outbox.offer("");
            writer.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            EventLog.add("Соединение потеряно: " + nickname + " (" + e.getMessage() + ")");
        } finally {
            if (writer != null) writer.interrupt();
            if (playerId != null) EventLog.add("Отключился " + nickname);
            Room r = room;
            if (r != null) r.leave(this);
        }
    }

    void sendConnected(String requestId) {
        com.google.gson.JsonObject result = new com.google.gson.JsonObject();
        result.addProperty("success", true);
        result.addProperty("playerId", playerId);
        result.addProperty("sessionToken", token);
        send(MessageType.CONNECT_RESULT, requestId, result);
    }

    void disconnect() {
        try { socket.close(); } catch (IOException ignored) { }
    }

    private void handle(ProtocolMessage m) {
        if (m.getType() == MessageType.CONNECT) {
            String name = JsonUtils.data(m, ConnectData.class, "nickname").getNickname();
            if (playerId != null || name == null || name.isBlank() || name.length() > 20)
                throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Неверный ник или повторный CONNECT");
            nickname = name.trim();
            playerId = UUID.randomUUID().toString();
            token = UUID.randomUUID().toString();
            EventLog.add("Подключился " + nickname + " " + socket.getRemoteSocketAddress());
            sendConnected(m.getRequestId());
            return;
        }

        if (m.getType() == MessageType.RECONNECT) {
            if (playerId != null)
                throw new ProtocolException(ErrorCode.INVALID_REQUEST, "RECONNECT заменяет CONNECT");
            String sent = JsonUtils.data(m, ReconnectData.class, "sessionToken").getSessionToken();
            Room target = server.rooms.findByToken(sent);
            if (target == null)
                throw new ProtocolException(ErrorCode.INVALID_TOKEN, "Матч для переподключения не найден");
            target.reconnect(this, sent, m.getRequestId());
            return;
        }

        if (playerId == null) throw new ProtocolException(ErrorCode.NOT_CONNECTED, "Сначала CONNECT");
        boolean create = m.getType() == MessageType.CREATE_ROOM;

        if (create || m.getType() == MessageType.JOIN_ROOM) {
            if (room != null) throw new ProtocolException(ErrorCode.ALREADY_IN_ROOM, "Вы уже в комнате");
            String code = create ? server.rooms.create(server)
                    : JsonUtils.data(m, RoomCodeData.class, "roomCode").getRoomCode();
            Room target = server.rooms.find(code);
            if (target == null) throw new ProtocolException(ErrorCode.ROOM_NOT_FOUND, "Комната не найдена");
            if (create) send(MessageType.ROOM_CREATED, m.getRequestId(), new RoomCodeData(code));
            target.join(this);
            return;
        }

        Room r = room;
        if (r == null) throw new ProtocolException(ErrorCode.NOT_IN_ROOM, "Вы не в комнате");
        r.handle(this, m);
    }

    /** Не блокирует комнату: в сокет пишет отдельный поток */
    void send(MessageType type, String id, Object data) {
        if (!outbox.offer(JsonUtils.toJson(JsonUtils.message(type, id, data)) + "\n"))
            disconnect(); // клиент не успевает читать
    }

    private void writeLoop() {
        try {
            Writer out = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            for (String line = outbox.take(); !line.isEmpty(); line = outbox.take()) {
                out.write(line);
                out.flush();
            }
        } catch (IOException e) {
            disconnect();
        } catch (InterruptedException e) {
            // соединение закрывается
        }
    }

    private boolean flooding() {
        long now = System.nanoTime();
        if (now - windowStart > 1_000_000_000L) {
            windowStart = now;
            windowCount = 0;
        }
        return ++windowCount > 50;
    }

    private boolean remember(String id) {
        if (!seenIds.add(id)) return false;
        if (seenIds.size() > 100) seenIds.remove(seenIds.iterator().next());
        return true;
    }
}
