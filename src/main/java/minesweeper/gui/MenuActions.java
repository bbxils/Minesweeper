package minesweeper.gui;

public interface MenuActions {
    void onCreateRoom(String serverAddress, String nickname);

    void onJoinRoom(String serverAddress, String nickname, String roomCode);

    void onExit();
}