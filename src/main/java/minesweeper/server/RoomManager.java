package minesweeper.server;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

class RoomManager {
    private static final String ABC = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    String create(Server server) {
        while (true) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 5; i++) b.append(ABC.charAt(random.nextInt(ABC.length())));
            String code = b.toString();
            if (rooms.putIfAbsent(code, new Room(code, server)) == null) return code;
        }
    }
    Room find(String code) { return code == null ? null : rooms.get(code.trim().toUpperCase()); }
    Room findByToken(String token) {
        return rooms.values().stream().filter(r -> r.hasToken(token)).findFirst().orElse(null);
    }
    void remove(String code) { rooms.remove(code); }
}
