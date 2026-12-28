package minesweeper.protocol.dto;

/**
 * Одна открытая клетка внутри CELL_RESULT. adjacentMines равен null для мины.
 */
public class OpenedCellData {
    private int x;
    private int y;
    private CellOutcome result;
    private Integer adjacentMines;

    public OpenedCellData() {
    }

    public OpenedCellData(int x, int y, CellOutcome result, Integer adjacentMines) {
        this.x = x;
        this.y = y;
        this.result = result;
        this.adjacentMines = adjacentMines;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public CellOutcome getResult() {
        return result;
    }

    public Integer getAdjacentMines() {
        return adjacentMines;
    }
}
