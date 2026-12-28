package minesweeper.protocol.dto;

/**
 * GAME_START (сервер -> оба).
 */
public class GameStartData {
    private int rows;
    private int columns;
    private int mineCount;
    private int safeCellCount;

    public GameStartData() {
    }

    public GameStartData(int rows, int columns, int mineCount, int safeCellCount) {
        this.rows = rows;
        this.columns = columns;
        this.mineCount = mineCount;
        this.safeCellCount = safeCellCount;
    }

    public int getRows() {
        return rows;
    }

    public int getColumns() {
        return columns;
    }

    public int getMineCount() {
        return mineCount;
    }

    public int getSafeCellCount() {
        return safeCellCount;
    }
}
