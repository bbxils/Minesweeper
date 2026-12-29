package minesweeper.server;
import java.security.SecureRandom;
import java.util.*;
import minesweeper.game.GameBoard;
import minesweeper.protocol.*;
import minesweeper.protocol.dto.*;

/** Правила матча. Вызывается только из synchronized-методов Room. */
class GameSession {
    static class PlayerState {
        final boolean[][] opened = new boolean[GameBoard.SIZE][GameBoard.SIZE];
        final boolean[][] flags = new boolean[GameBoard.SIZE][GameBoard.SIZE];
        int openedCount;
        long stunnedUntil = System.nanoTime();
        long frozenStunMs;
    }

    private final GameBoard board;

    GameSession() {
        this(new GameBoard(new SecureRandom()));
    }

    GameSession(GameBoard board) {
        this.board = board;
    }

    private void check(int x, int y) {
        if (!GameBoard.inside(x, y)) throw new ProtocolException(ErrorCode.OUT_OF_BOUNDS, "Вне поля");
    }

    static long stunRemainingMs(PlayerState p) {
        return Math.max(0, (p.stunnedUntil - System.nanoTime()) / 1_000_000);
    }

    /** Все уже открытые клетки игрока, для восстановления после переподключения */
    List<OpenedCellData> openedCells(PlayerState p) {
        List<OpenedCellData> result = new ArrayList<>();
        for (int y = 0; y < GameBoard.SIZE; y++)
            for (int x = 0; x < GameBoard.SIZE; x++)
                if (p.opened[y][x])
                    result.add(new OpenedCellData(x, y, CellOutcome.SAFE, board.adjacentMines(x, y)));
        return result;
    }


    static void pause(PlayerState p) {
        p.frozenStunMs = stunRemainingMs(p);
    }

    static void resume(PlayerState p) {
        p.stunnedUntil = System.nanoTime() + p.frozenStunMs * 1_000_000;
    }
    List<OpenedCellData> open(PlayerState p, int x, int y) {
        check(x, y);
        if (System.nanoTime() - p.stunnedUntil < 0)
            throw new ProtocolException(ErrorCode.PLAYER_STUNNED, "Вы оглушены");
        if (p.opened[y][x] || p.flags[y][x])
            throw new ProtocolException(ErrorCode.INVALID_ACTION, "Клетка открыта или с флажком");
        List<OpenedCellData> result = new ArrayList<>();
        if (board.isMine(x, y)) {
            p.stunnedUntil = System.nanoTime() + 3_000_000_000L;
            result.add(new OpenedCellData(x, y, CellOutcome.MINE, null));
            return result;
        }
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{x, y});
        p.opened[y][x] = true;

        while (!queue.isEmpty()) {
            int[] c = queue.remove();
            int around = board.adjacentMines(c[0], c[1]);
            p.openedCount++;
            result.add(new OpenedCellData(c[0], c[1], CellOutcome.SAFE, around));
            if (around != 0) continue;
            for (int[] n : GameBoard.neighbours(c[0], c[1]))
                if (!p.opened[n[1]][n[0]] && !p.flags[n[1]][n[0]]) {
                    p.opened[n[1]][n[0]] = true;
                    queue.add(n);
                }
        }

        return result;
    }
    void flag(PlayerState p, FlagData f) {
        check(f.getX(), f.getY());
        if (p.opened[f.getY()][f.getX()])
            throw new ProtocolException(ErrorCode.INVALID_ACTION, "Клетка уже открыта");
        p.flags[f.getY()][f.getX()] = f.isFlagged();
    }
}
