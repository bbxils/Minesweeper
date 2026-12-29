package minesweeper.protocol.dto;

import java.util.List;

/**
 * CELL_RESULT (сервер -> игроку).
 */
public class CellResultData {
    private int charges;
    private int streak;
    private long stunRemainingMs;
    private boolean success = true;
    private List<OpenedCellData> cells;
    private int openedSafeCount;
    private int safeCellCount;

    public CellResultData() {
    }

    public CellResultData(List<OpenedCellData> cells, int openedSafeCount, int safeCellCount) {
        this.cells = cells;
        this.openedSafeCount = openedSafeCount;
        this.safeCellCount = safeCellCount;
    }

    public List<OpenedCellData> getCells() {
        return cells;
    }

    public int getOpenedSafeCount() {
        return openedSafeCount;
    }

    public int getSafeCellCount() {
        return safeCellCount;
    }

    public boolean isSuccess() {
        return success;
    }

    public long getStunRemainingMs() {
        return stunRemainingMs;
    }

    public int getStreak() {
        return streak;
    }

    public int getCharges() {
        return charges;
    }
}
