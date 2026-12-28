package minesweeper.protocol.dto;

/**
 * CONNECT (клиент -> сервер).
 */
public class ConnectData {
    private String nickname;

    public ConnectData() {
    }

    public ConnectData(String nickname) {
        this.nickname = nickname;
    }

    public String getNickname() {
        return nickname;
    }
}
