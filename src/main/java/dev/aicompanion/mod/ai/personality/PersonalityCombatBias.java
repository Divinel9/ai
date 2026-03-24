package dev.aicompanion.mod.ai.personality;

public final class PersonalityCombatBias {
    public static final int COMMAND_DELAY_TICKS = 0;
    static final int BRAVE_COMBAT_ENTRY_DELAY = 0;
    static final int CAUTIOUS_COMBAT_ENTRY_DELAY = 60;
    static final int DEFAULT_COMBAT_ENTRY_DELAY = 10;
    static final double BRAVE_RETREAT_THRESHOLD = 0.2D;
    static final double DEFAULT_RETREAT_THRESHOLD = 0.3D;
    static final double CAUTIOUS_RETREAT_THRESHOLD = 0.5D;
    static final double LOYAL_COMMAND_DELAY_MULTIPLIER = 0.8D;
    static final double BRAVE_ATTACK = 1.5D;
    static final double BRAVE_DEFENSE = 0.7D;
    static final double CAUTIOUS_ATTACK = 0.7D;
    static final double CAUTIOUS_DEFENSE = 1.5D;
    static final double DEFAULT_WEIGHT = 1.0D;

    public CombatBias getCombatBias(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> new CombatBias(BRAVE_ATTACK, BRAVE_DEFENSE, BRAVE_RETREAT_THRESHOLD);
            case CAUTIOUS -> new CombatBias(CAUTIOUS_ATTACK, CAUTIOUS_DEFENSE, CAUTIOUS_RETREAT_THRESHOLD);
            case CURIOUS, LOYAL -> new CombatBias(DEFAULT_WEIGHT, DEFAULT_WEIGHT, DEFAULT_RETREAT_THRESHOLD);
        };
    }

    public int getEngageDelay(PersonalityType type) {
        return getCombatEntryDelay(type);
    }

    public int getCombatEntryDelay(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> BRAVE_COMBAT_ENTRY_DELAY;
            case CAUTIOUS -> CAUTIOUS_COMBAT_ENTRY_DELAY;
            case CURIOUS, LOYAL -> DEFAULT_COMBAT_ENTRY_DELAY;
        };
    }

    public double getRetreatThreshold(PersonalityType type) {
        return getCombatBias(type).retreatThreshold();
    }

    public String getCombatStyle(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> "aggressive";
            case CAUTIOUS -> "defensive";
            case CURIOUS -> "observant";
            case LOYAL -> "protective";
        };
    }

    public double getCommandDelayMultiplier(PersonalityType type) {
        return type == PersonalityType.LOYAL ? LOYAL_COMMAND_DELAY_MULTIPLIER : 1.0D;
    }

    public int getCommandDelayTicks(PersonalityType type) {
        return COMMAND_DELAY_TICKS;
    }

    public boolean shouldAutoProtectPlayer(PersonalityType type) {
        return type == PersonalityType.LOYAL;
    }

    public String describe(PersonalityType type) {
        CombatBias bias = getCombatBias(type);
        return "personality:combat_bias:attack=" + bias.attackWeight()
            + ":defense=" + bias.defenseWeight()
            + ":retreat=" + bias.retreatThreshold();
    }

    public record CombatBias(double attackWeight, double defenseWeight, double retreatThreshold) {
    }
}
