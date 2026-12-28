package minesweeper.server;
import java.io.IOException;
import java.net.*;
import java.util.concurrent.*;

public class Server {
    final RoomManager rooms = new RoomManager();
    final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();

    public void start(int port) throws IOException {
        ExecutorService pool = Executors.newCachedThreadPool();
        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("Сервер запущен, порт " + port);
            while (true) pool.execute(new ClientHandler(ss.accept(), this));
        } finally {
            pool.shutdownNow();
            timer.shutdownNow();
        }
    }
    public static void main(String[] args) throws IOException {
        new Server().start(args.length > 0 ? Integer.parseInt(args[0]) : 5555);
    }
}
