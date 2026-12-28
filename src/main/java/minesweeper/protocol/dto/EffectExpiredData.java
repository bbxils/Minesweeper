package minesweeper.protocol.dto;

/** EFFECT_EXPIRED. reason: TIMEOUT или COUNTERED */
public class EffectExpiredData {
    private String effectId;
    private AbilityType abilityType;
    private String reason;

    public EffectExpiredData() {
    }

    public EffectExpiredData(String effectId, AbilityType abilityType, String reason) {
        this.effectId = effectId;
        this.abilityType = abilityType;
        this.reason = reason;
    }

    public String getEffectId() {
        return effectId;
    }

    public AbilityType getAbilityType() {
        return abilityType;
    }

    public String getReason() {
        return reason;
    }
}
