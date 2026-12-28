package minesweeper.protocol.dto;

import java.util.List;

/**
 * ROOM_UPDATE (сервер -> оба).
 */
public class RoomUpdateData {
    private boolean canStart;
    private String roomCode;
    private List<PlayerInfoData> players;

    public RoomUpdateData() {
    }

    public RoomUpdateData(String roomCode, List<PlayerInfoData> players) {
        this.roomCode = roomCode;
        this.players = players;
        this.canStart = players.size() == 2;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public List<PlayerInfoData> getPlayers() {
        return players;
    }

    public boolean isCanStart() {
        return canStart;
    }
}
