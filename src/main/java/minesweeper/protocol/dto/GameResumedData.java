package minesweeper.protocol.dto;

/** GAME_RESUMED */
public class GameResumedData {
    private int remainingReconnectSeconds;

    public GameResumedData() {
    }

    public GameResumedData(int remainingReconnectSeconds) {
        this.remainingReconnectSeconds = remainingReconnectSeconds;
    }

    public int getRemainingReconnectSeconds() {
        return remainingReconnectSeconds;
    }
}
