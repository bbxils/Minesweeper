package minesweeper.gui;

public interface GameActions {
    void onOpenCell(int x, int y);

    void onPlaceFlag(int x, int y, boolean flagged);

    void onSendChat(String text);
}