package minesweeper;

import minesweeper.gui.*;

import javax.swing.SwingUtilities;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame[] frame = new MainFrame[1];

            MenuActions menuActions = new MenuActions() {
                @Override
                public void onCreateRoom(String serverAddress, String nickname) {
                    LobbyPanel lobby = frame[0].getLobbyPanel();
                    lobby.setRoomCode("TEST");
                    lobby.setPlayers(List.of(new LobbyPanel.PlayerInfo(nickname, false)));
                    frame[0].showLobby();
                }

                @Override
                public void onJoinRoom(String serverAddress, String nickname, String roomCode) {
                    LobbyPanel lobby = frame[0].getLobbyPanel();
                    lobby.setRoomCode(roomCode);
                    lobby.setPlayers(List.of(
                            new LobbyPanel.PlayerInfo("Соперник", true),
                            new LobbyPanel.PlayerInfo(nickname, false)));
                    frame[0].showLobby();
                }

                @Override
                public void onExit() {
                    System.exit(0);
                }
            };

            LobbyActions lobbyActions = new LobbyActions() {
                @Override
                public void onReadyChanged(boolean ready) {
                    System.out.println("Готовность: " + ready);
                }

                @Override
                public void onLeaveRoom() {
                    frame[0].getLobbyPanel().resetState();
                    frame[0].showMenu();
                }
            };

            GameActions gameActions = new GameActions() {
                @Override
                public void onOpenCell(int x, int y) {
                    System.out.println("OPEN_CELL " + x + "," + y);
                }

                @Override
                public void onPlaceFlag(int x, int y, boolean flagged) {
                    System.out.println("PLACE_FLAG " + x + "," + y + " " + flagged);
                }

                @Override
                public void onSendChat(String text) {
                    System.out.println("CHAT " + text);
                }
            };

            frame[0] = new MainFrame(menuActions, lobbyActions, gameActions);

            frame[0].setVisible(true);
        });
    }
}