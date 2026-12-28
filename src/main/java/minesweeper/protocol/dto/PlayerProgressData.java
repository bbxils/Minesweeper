package minesweeper.protocol.dto;

/**
 * Прогресс одного игрока внутри PLAYER_PROGRESS.
 */
public class PlayerProgressData {
    private String playerId;
    private int openedSafeCount;
    private double progressPercent;

    public PlayerProgressData() {
    }

    public PlayerProgressData(String playerId, int openedSafeCount, double progressPercent) {
        this.playerId = playerId;
        this.openedSafeCount = openedSafeCount;
        this.progressPercent = progressPercent;
    }

    public String getPlayerId() {
        return playerId;
    }

    public int getOpenedSafeCount() {
        return openedSafeCount;
    }

    public double getProgressPercent() {
        return progressPercent;
    }
}
