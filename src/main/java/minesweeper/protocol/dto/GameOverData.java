package minesweeper.protocol.dto;

/**
 * GAME_OVER (сервер -> оба). reason: ALL_CELLS_OPENED или DISCONNECT_TIMEOUT.
 */
public class GameOverData {
    private String winnerId;
    private String loserId;
    private String reason;

    public GameOverData() {
    }

    public GameOverData(String winnerId, String loserId, String reason) {
        this.winnerId = winnerId;
        this.loserId = loserId;
        this.reason = reason;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public String getLoserId() {
        return loserId;
    }

    public String getReason() {
        return reason;
    }
}
