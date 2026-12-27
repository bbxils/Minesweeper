package minesweeper.protocol.dto;

/**
 * CONNECT_RESULT (сервер -> клиент).
 */
public class ConnectResultData {
    private String playerId;

    public ConnectResultData() {
    }

    public ConnectResultData(String playerId) {
        this.playerId = playerId;
    }

    public String getPlayerId() {
        return playerId;
    }
}
