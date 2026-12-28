package minesweeper.server;
import java.io.IOException;
import java.net.*;
import java.util.Set;
import java.util.concurrent.*;

public class Server {
    final RoomManager rooms = new RoomManager();
    final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();
    private volatile boolean running = true;
    private volatile ServerSocket serverSocket;

    public void stop() throws IOException {
        running = false;
        if (serverSocket != null) serverSocket.close();
        clients.forEach(ClientHandler::disconnect);
    }

    public void start(int port) throws IOException {
        ExecutorService pool = Executors.newCachedThreadPool();
        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("Сервер запущен, порт " + port);
            serverSocket = ss;
            while (running) {
                ClientHandler handler = new ClientHandler(ss.accept(), this);
                clients.add(handler);
                pool.execute(() -> {
                    try { handler.run(); } finally { clients.remove(handler); }
                });
            }
        } catch (SocketException e) {
            if (running) throw e;
        } finally {
            pool.shutdownNow();
            timer.shutdownNow();
        }
    }
    public static void main(String[] args) throws IOException {
        new Server().start(args.length > 0 ? Integer.parseInt(args[0]) : 5555);
    }
}
