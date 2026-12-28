package minesweeper.protocol.dto;

/**
 * ROOM_CREATED (сервер -> клиент) и JOIN_ROOM (клиент -> сервер).
 */
public class RoomCodeData {
    private String roomCode;

    public RoomCodeData() {
    }

    public RoomCodeData(String roomCode) {
        this.roomCode = roomCode;
    }

    public String getRoomCode() {
        return roomCode;
    }
}
