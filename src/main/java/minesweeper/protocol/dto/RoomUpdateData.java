package minesweeper.protocol.dto;

import java.util.List;

/**
 * ROOM_UPDATE (сервер -> оба).
 */
public class RoomUpdateData {
    private String roomCode;
    private List<PlayerInfoData> players;

    public RoomUpdateData() {
    }

    public RoomUpdateData(String roomCode, List<PlayerInfoData> players) {
        this.roomCode = roomCode;
        this.players = players;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public List<PlayerInfoData> getPlayers() {
        return players;
    }
}
