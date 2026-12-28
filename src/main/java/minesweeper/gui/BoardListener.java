package minesweeper.gui;

public interface BoardListener {
    void onOpenRequested(int x, int y);

    void onFlagRequested(int x, int y, boolean flagged);
}