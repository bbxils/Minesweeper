package minesweeper.protocol.dto;

/**
 * READY (клиент -> сервер).
 */
public class ReadyData {
    private boolean ready;

    public ReadyData() {
    }

    public ReadyData(boolean ready) {
        this.ready = ready;
    }

    public boolean isReady() {
        return ready;
    }
}
