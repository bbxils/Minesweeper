package minesweeper.gui;

import minesweeper.protocol.dto.AbilityType;
import minesweeper.protocol.dto.AreaData;

public class VisualEffect {
    final String id;
    final AbilityType type;
    final boolean onMe;
    final AreaData area;   // null у оглушения
    long remainingMs;

    VisualEffect(String id, AbilityType type, boolean onMe, AreaData area, int seconds) {
        this.id = id;
        this.type = type;
        this.onMe = onMe;
        this.area = area;
        this.remainingMs = seconds * 1000L;
    }
}