package minesweeper.protocol.dto;

/** FLAG_RESULT (сервер -> игроку) */
public class FlagResultData {
    private boolean success;
    private int x;
    private int y;
    private boolean flagged;

    public FlagResultData() {
    }

    public FlagResultData(boolean success, int x, int y, boolean flagged) {
        this.success = success;
        this.x = x;
        this.y = y;
        this.flagged = flagged;
    }

    public boolean isSuccess() {
        return success;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public boolean isFlagged() {
        return flagged;
    }
}
