package minesweeper.protocol.dto;

/** GAME_PAUSED */
public class GamePausedData {
    private String reason;
    private int reconnectTimeoutSeconds;

    public GamePausedData() {
    }

    public GamePausedData(String reason, int reconnectTimeoutSeconds) {
        this.reason = reason;
        this.reconnectTimeoutSeconds = reconnectTimeoutSeconds;
    }

    public String getReason() {
        return reason;
    }

    public int getReconnectTimeoutSeconds() {
        return reconnectTimeoutSeconds;
    }
}
