package minesweeper.gui;

public interface TargetListener {
    /** x, y - левый верхний угол выбранной области. */
    void onAreaSelected(int x, int y);

    void onTargetingCancelled();
}