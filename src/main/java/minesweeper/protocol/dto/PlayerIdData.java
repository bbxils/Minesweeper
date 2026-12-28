package minesweeper.protocol.dto;

/** PLAYER_DISCONNECTED и PLAYER_RECONNECTED */
public class PlayerIdData {
    private String playerId;

    public PlayerIdData() {
    }

    public PlayerIdData(String playerId) {
        this.playerId = playerId;
    }

    public String getPlayerId() {
        return playerId;
    }
}
