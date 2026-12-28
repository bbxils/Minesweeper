package minesweeper.gui;

public interface LobbyActions {
    void onReadyChanged(boolean ready);

    void onLeaveRoom();
}