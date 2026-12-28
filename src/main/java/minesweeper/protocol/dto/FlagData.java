package minesweeper.protocol.dto;

/**
 * PLACE_FLAG (клиент -> сервер) и FLAG_RESULT (сервер -> игроку).
 */
public class FlagData {
    private int x;
    private int y;
    private boolean flagged;

    public FlagData() {
    }

    public FlagData(int x, int y, boolean flagged) {
        this.x = x;
        this.y = y;
        this.flagged = flagged;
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
