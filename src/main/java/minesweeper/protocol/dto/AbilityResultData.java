package minesweeper.protocol.dto;

/** ABILITY_RESULT (сервер -> игроку) */
public class AbilityResultData {
    private boolean success;
    private AbilityType abilityType;
    private int chargesLeft;

    public AbilityResultData() {
    }

    public AbilityResultData(boolean success, AbilityType abilityType, int chargesLeft) {
        this.success = success;
        this.abilityType = abilityType;
        this.chargesLeft = chargesLeft;
    }

    public boolean isSuccess() {
        return success;
    }

    public AbilityType getAbilityType() {
        return abilityType;
    }

    public int getChargesLeft() {
        return chargesLeft;
    }
}
