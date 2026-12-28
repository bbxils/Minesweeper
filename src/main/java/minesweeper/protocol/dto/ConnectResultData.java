package minesweeper.protocol.dto;

/**
 * CONNECT_RESULT (сервер -> клиент).
 */
public class ConnectResultData {
    private String message;
    private String sessionToken;
    private boolean success = true;
    private String playerId;

    public ConnectResultData() {
    }

    public ConnectResultData(String playerId) {
        this.playerId = playerId;
    }

    public String getPlayerId() {
        return playerId;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public String getMessage() {
        return message;
    }
}
