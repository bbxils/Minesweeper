package minesweeper.protocol.dto;

/**
 * OPEN_CELL (клиент -> сервер). x - столбец, y - строка, с нуля.
 */
public class CellCoordsData {
    private int x;
    private int y;

    public CellCoordsData() {
    }

    public CellCoordsData(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
}
