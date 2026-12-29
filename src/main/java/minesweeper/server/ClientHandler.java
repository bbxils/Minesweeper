package minesweeper.server;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import minesweeper.protocol.*;
import minesweeper.protocol.dto.*;
import minesweeper.util.JsonUtils;

class ClientHandler implements Runnable {
    private final Socket socket;
    private final Server server;
    private BufferedWriter out;
    volatile Room room;
    String playerId, nickname, token;

    ClientHandler(Socket socket, Server server) { this.socket = socket; this.server = server; }

    @Override
    public void run() {
        try (socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            socket.setKeepAlive(true);
            while (true) {
                String id = null;
                try {
                    String line = JsonUtils.readLine(in, 16384);
                    if (line == null) break;
                    ProtocolMessage m = JsonUtils.fromJson(line);
                    id = m.getRequestId();
                    if (m.getData().entrySet().stream().anyMatch(e -> e.getValue().isJsonNull()))
                        throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Пустое поле в data");
                    handle(m);
                } catch (ProtocolException e) {
                    send(MessageType.ERROR, id, new ErrorData(e.getErrorCode().name(), e.getMessage()));
                    if (e.getErrorCode() == ErrorCode.MESSAGE_TOO_LONG) break;
                } catch (RuntimeException e) {
                    e.printStackTrace();
                    send(MessageType.ERROR, id,
                            new ErrorData(ErrorCode.INTERNAL_ERROR.name(), "Внутренняя ошибка сервера"));
                }
            }
        } catch (IOException e) {
            System.out.println("Соединение потеряно: " + nickname);
        } finally {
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

    synchronized void send(MessageType type, String id, Object data) {
        try {
            out.write(JsonUtils.toJson(JsonUtils.message(type, id, data)));
            out.write('\n');
            out.flush();
        } catch (IOException e) {
            try { socket.close(); } catch (IOException ignored) { }
        }
    }
}
