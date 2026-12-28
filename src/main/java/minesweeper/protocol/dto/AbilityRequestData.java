package minesweeper.protocol.dto;

/** USE_ABILITY (клиент -> сервер) */
public class AbilityRequestData {
    private AbilityType abilityType;
    private AreaData target;

    public AbilityRequestData() {
    }

    public AbilityRequestData(AbilityType abilityType, AreaData target) {
        this.abilityType = abilityType;
        this.target = target;
    }

    public AbilityType getAbilityType() {
        return abilityType;
    }

    public AreaData getTarget() {
        return target;
    }
}
