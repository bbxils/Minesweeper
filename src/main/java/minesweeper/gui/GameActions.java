package minesweeper.gui;
import minesweeper.protocol.dto.AbilityType;
import minesweeper.protocol.dto.AreaData;

public interface GameActions {
    void onOpenCell(int x, int y);

    void onPlaceFlag(int x, int y, boolean flagged);

    void onSendChat(String text);

    /** target равен null для способностей без области. */
    void onUseAbility(AbilityType type, AreaData target);
}