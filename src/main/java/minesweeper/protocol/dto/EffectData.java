package minesweeper.protocol.dto;

/** ABILITY_EFFECT */
public class EffectData {
    private String effectId;
    private AbilityType abilityType;
    private String sourcePlayerId;
    private String targetPlayerId;
    private int durationSeconds;
    private AreaData target;

    public EffectData() {
    }

    public EffectData(String effectId, AbilityType abilityType, String sourcePlayerId, String targetPlayerId, int durationSeconds, AreaData target) {
        this.effectId = effectId;
        this.abilityType = abilityType;
        this.sourcePlayerId = sourcePlayerId;
        this.targetPlayerId = targetPlayerId;
        this.durationSeconds = durationSeconds;
        this.target = target;
    }

    public String getEffectId() {
        return effectId;
    }

    public AbilityType getAbilityType() {
        return abilityType;
    }

    public String getSourcePlayerId() {
        return sourcePlayerId;
    }

    public String getTargetPlayerId() {
        return targetPlayerId;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public AreaData getTarget() {
        return target;
    }
}
