package minesweeper.protocol.dto;

import java.util.List;

/**
 * PLAYER_PROGRESS (сервер -> оба).
 */
public class ProgressUpdateData {
    private List<PlayerProgressData> players;

    public ProgressUpdateData() {
    }

    public ProgressUpdateData(List<PlayerProgressData> players) {
        this.players = players;
    }

    public List<PlayerProgressData> getPlayers() {
        return players;
    }
}
