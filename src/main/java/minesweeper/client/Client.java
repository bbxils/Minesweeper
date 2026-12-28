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

    /** Блокирующий вызов: не запускать в EDT */
    public void connect(String host, int port, MessageListener listener) throws IOException {
        socket.connect(new InetSocketAddress(host, port), 5000);
        BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        Thread reader = new Thread(() -> {
            try {
                String line;
                while ((line = JsonUtils.readLine(in, 65536)) != null)
                    listener.onMessage(JsonUtils.fromJson(line));
            } catch (IOException | RuntimeException e) {
                System.err.println("Ошибка чтения: " + e.getMessage());
            } finally {
                listener.onDisconnected();
            }
        }, "server-reader");
        reader.setDaemon(true);
        reader.start();
    }
    public synchronized String send(MessageType type, Object data) throws IOException {
        String id = String.valueOf(++nextId);
        out.write(JsonUtils.toJson(JsonUtils.message(type, id, data)));
        out.write('\n');
        out.flush();
        return id;
    }
    @Override
    public void close() throws IOException { socket.close(); }
}
