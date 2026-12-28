package minesweeper.protocol.dto;

/** Цель способности. Смысл x, y (угол или центр) ещё не утверждён */
public class AreaData {
    private int x;
    private int y;
    private int width;
    private int height;

    public AreaData() {
    }

    public AreaData(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}
