package minesweeper.protocol.dto;

/**
 * Один игрок внутри ROOM_UPDATE.
 */
public class PlayerInfoData {
    private String playerId;
    private String nickname;
    private boolean ready;

    public PlayerInfoData() {
    }

    public PlayerInfoData(String playerId, String nickname, boolean ready) {
        this.playerId = playerId;
        this.nickname = nickname;
        this.ready = ready;
    }

    public String getPlayerId() {
        return playerId;
    }

    public String getNickname() {
        return nickname;
    }

    public boolean isReady() {
        return ready;
    }
}
