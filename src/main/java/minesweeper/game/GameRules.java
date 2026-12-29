package minesweeper.game;

import minesweeper.protocol.dto.AbilityType;

/** Утверждённые правила способностей */
public final class GameRules {
    public static final int STREAK_FOR_CHARGE = 5, MAX_CHARGES = 3, MINE_STUN_SECONDS = 3;

    public static int cost(AbilityType t) {
        return t == AbilityType.STUN ? 2 : 1;
    }

    public static int seconds(AbilityType t) {
        return switch (t) { case FOG, FREEZE -> 5; case BLOCK -> 2; case STUN -> 3; case COUNTER -> 0; };
    }

    /** Сторона квадратной области; 0, если цели нет */
    public static int area(AbilityType t) {
        return switch (t) { case FOG, FREEZE -> 4; case BLOCK -> 8; case STUN, COUNTER -> 0; };
    }
}
