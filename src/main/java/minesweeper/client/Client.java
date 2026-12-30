package minesweeper.client;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import minesweeper.protocol.MessageType;
import minesweeper.util.JsonUtils;

public class Client implements Closeable {
    private final Socket socket = new Socket();
    private BufferedWriter out;
    private int nextId;
    private volatile boolean closing;

    /** Блокирующий вызов: не запускать в EDT */
    public void connect(String host, int port, MessageListener listener) throws IOException {
        socket.connect(new InetSocketAddress(host, port), 5000);
        socket.setSoTimeout(15_000); // сервер отвечает на каждый PING
        BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

        Thread reader = new Thread(() -> {
            try {
                String line;
                while ((line = JsonUtils.readLine(in, 16384)) != null) {
                    try {
                        var message = JsonUtils.fromJson(line);
                        if (message.getType() != MessageType.PING) listener.onMessage(message);
                    } catch (RuntimeException e) {
                        System.err.println("Не удалось обработать сообщение: " + e.getMessage());
                    }
                }
            } catch (IOException | RuntimeException e) {
                if (!closing) System.err.println("Ошибка чтения: " + e.getMessage());
            } finally {
                if (!closing) listener.onDisconnected();
            }
        }, "server-reader");
        reader.setDaemon(true);
        reader.start();
        Thread ping = new Thread(() -> {
            try {
                while (!closing) {
                    send(MessageType.PING, null);
                    Thread.sleep(5000);
                }
            } catch (IOException | InterruptedException e) {
                // соединение закрыто, об этом сообщит поток чтения
            }
        }, "ping");
        ping.setDaemon(true);
        ping.start();
    }

    public synchronized String send(MessageType type, Object data) throws IOException {
        String id = String.valueOf(++nextId);
        out.write(JsonUtils.toJson(JsonUtils.message(type, id, data)));
        out.write('\n');
        out.flush();
        return id;
    }

    @Override
    public void close() throws IOException {
        closing = true;
        socket.close();
    }
}
