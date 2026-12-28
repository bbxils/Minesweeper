package minesweeper.protocol.dto;

/** RECONNECT (клиент -> сервер) */
public class ReconnectData {
    private String sessionToken;

    public ReconnectData() {
    }

    public ReconnectData(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    public String getSessionToken() {
        return sessionToken;
    }
}
