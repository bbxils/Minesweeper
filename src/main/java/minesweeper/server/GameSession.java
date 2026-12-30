package minesweeper.server;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ScheduledFuture;
import minesweeper.game.GameBoard;
import minesweeper.game.GameRules;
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
        int streak, charges;
        final boolean[][] minesHit = new boolean[GameBoard.SIZE][GameBoard.SIZE];
        final List<Effect> effects = new ArrayList<>(); // в порядке применения
    }
    static class Effect {
        final String id = UUID.randomUUID().toString();
        final AbilityType type;
        final String sourceId;
        final AreaData area;
        ScheduledFuture<?> task;
        private long endsAt, frozen = -1;

        Effect(AbilityType type, String sourceId, AreaData area) {
            this.type = type;
            this.sourceId = sourceId;
            this.area = area;
            endsAt = System.nanoTime() + GameRules.seconds(type) * 1_000_000_000L;
        }
        long remainingNanos() { return frozen >= 0 ? frozen : Math.max(0, endsAt - System.nanoTime()); }
        void pause() { frozen = remainingNanos(); task.cancel(false); }
        void resume() { endsAt = System.nanoTime() + frozen; frozen = -1; }
        private boolean covers(int x, int y) {
            return area != null && x >= area.getX() && x < area.getX() + area.getWidth()
                    && y >= area.getY() && y < area.getY() + area.getHeight();
        }
    }

    private static boolean blocked(PlayerState p, int x, int y, boolean forFlag) {
        return p.effects.stream().anyMatch(e -> e.remainingNanos() > 0 && e.covers(x, y)
                && !(forFlag && e.type == AbilityType.FREEZE));
    }

    private static void requireNoStunEffect(PlayerState p) {
        if (p.effects.stream().anyMatch(e -> e.type == AbilityType.STUN && e.remainingNanos() > 0))
            throw new ProtocolException(ErrorCode.PLAYER_STUNNED, "Вы оглушены");
    }

    /** Для COUNTER возвращает снятый эффект, для остальных новый. */
    Effect use(PlayerState caster, PlayerState victim, String casterId, AbilityType type, AreaData target) {
        requireNoStunEffect(caster);
        if (caster.charges < GameRules.cost(type))
            throw new ProtocolException(ErrorCode.NO_CHARGES, "Не хватает зарядов");
        if (type == AbilityType.COUNTER) {
            for (int i = caster.effects.size() - 1; i >= 0; i--) {
                Effect e = caster.effects.get(i);
                if (e.type != AbilityType.STUN && e.remainingNanos() > 0) {
                    caster.charges -= GameRules.cost(type);
                    return caster.effects.remove(i);
                }
            }
            throw new ProtocolException(ErrorCode.INVALID_ACTION, "Нечего снимать");
        }
        int size = GameRules.area(type);
        AreaData area = null;
        if (size > 0) {
            if (target == null) throw new ProtocolException(ErrorCode.INVALID_REQUEST, "Нужна цель");
            int x = target.getX(), y = target.getY();
            if (x < 0 || y < 0 || x > GameBoard.SIZE - size || y > GameBoard.SIZE - size)
                throw new ProtocolException(ErrorCode.OUT_OF_BOUNDS, "Область выходит за поле");
            area = new AreaData(x, y, size, size);
        }
        caster.charges -= GameRules.cost(type);
        victim.effects.removeIf(e -> { // такой же эффект заменяется
            if (e.type != type) return false;
            e.task.cancel(false);
            return true;
        });
        Effect effect = new Effect(type, casterId, area);
        victim.effects.add(effect);
        return effect;
    }

    private final GameBoard board;
    GameSession() { this(new GameBoard(new SecureRandom())); }
    GameSession(GameBoard board) { this.board = board; }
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
                else if (p.minesHit[y][x])
                    result.add(new OpenedCellData(x, y, CellOutcome.MINE, null));
        return result;
    }
    static void pause(PlayerState p) { p.frozenStunMs = stunRemainingMs(p); }
    static void resume(PlayerState p) { p.stunnedUntil = System.nanoTime() + p.frozenStunMs * 1_000_000; }
    List<OpenedCellData> open(PlayerState p, int x, int y) {
        check(x, y);
        requireNoStunEffect(p);
        if (System.nanoTime() - p.stunnedUntil < 0)
            throw new ProtocolException(ErrorCode.PLAYER_STUNNED, "Вы оглушены");
        if (p.opened[y][x] || p.flags[y][x])
            throw new ProtocolException(ErrorCode.INVALID_ACTION, "Клетка открыта или с флажком");
        if (blocked(p, x, y, false))
            throw new ProtocolException(ErrorCode.CELL_BLOCKED, "Клетка под действием способности");
        List<OpenedCellData> result = new ArrayList<>();
        if (board.isMine(x, y)) {
            p.stunnedUntil = System.nanoTime() + GameRules.MINE_STUN_SECONDS * 1_000_000_000L;
            p.streak = 0;
            p.minesHit[y][x] = true;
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
                if (!p.opened[n[1]][n[0]] && !p.flags[n[1]][n[0]]
                        && !blocked(p, n[0], n[1], false)) {
                    p.opened[n[1]][n[0]] = true;
                    queue.add(n);
                }
        }
        if (++p.streak == GameRules.STREAK_FOR_CHARGE) {
            p.streak = 0;
            p.charges = Math.min(p.charges + 1, GameRules.MAX_CHARGES);
        }
        return result;
    }
    void flag(PlayerState p, FlagData f) {
        check(f.getX(), f.getY());
        requireNoStunEffect(p);
        if (blocked(p, f.getX(), f.getY(), true))
            throw new ProtocolException(ErrorCode.CELL_BLOCKED, "Клетка под действием способности");
        if (p.opened[f.getY()][f.getX()])
            throw new ProtocolException(ErrorCode.INVALID_ACTION, "Клетка уже открыта");
        p.flags[f.getY()][f.getX()] = f.isFlagged();
    }
}
