package dev.aicompanion.mod.ai.personality;

public final class PersonalityRiskThreshold {
    static final int DEFAULT_DANGER_BLOCK_DISTANCE = 6;
    static final int BRAVE_DANGER_DISTANCE_OFFSET = -2;
    static final double BRAVE_DANGER_THRESHOLD = 0.7D;
    static final double CAUTIOUS_DANGER_THRESHOLD = 0.3D;
    static final double CAUTIOUS_MISTAKE_RATE = 0.01D;
    static final double BRAVE_MISTAKE_RATE = 0.03D;
    static final int BRAVE_MAX_ENGAGE = 3;
    static final int CAUTIOUS_MAX_ENGAGE = 1;
    static final int CURIOUS_MAX_ENGAGE = 2;
    static final int LOYAL_WITH_PLAYER = 2;
    static final int LOYAL_ALONE = 1;

    public int getMaxEngageCount(PersonalityType type, boolean withPlayer) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> BRAVE_MAX_ENGAGE;
            case CAUTIOUS -> CAUTIOUS_MAX_ENGAGE;
            case CURIOUS -> CURIOUS_MAX_ENGAGE;
            case LOYAL -> withPlayer ? LOYAL_WITH_PLAYER : LOYAL_ALONE;
        };
    }

    public boolean shouldEngage(PersonalityType type, int enemyCount, boolean withPlayer) {
        return enemyCount <= getMaxEngageCount(type, withPlayer);
    }

    public int getDangerBlockDistance(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> DEFAULT_DANGER_BLOCK_DISTANCE + BRAVE_DANGER_DISTANCE_OFFSET;
            case CAUTIOUS, CURIOUS, LOYAL -> DEFAULT_DANGER_BLOCK_DISTANCE;
        };
    }

    public double getDangerThreshold(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case BRAVE -> BRAVE_DANGER_THRESHOLD;
            case CAUTIOUS -> CAUTIOUS_DANGER_THRESHOLD;
            case CURIOUS, LOYAL -> 0.5D;
        };
    }

    public double getMistakeRate(PersonalityType type) {
        return switch (type == null ? PersonalityType.CURIOUS : type) {
            case CAUTIOUS -> CAUTIOUS_MISTAKE_RATE;
            case BRAVE -> BRAVE_MISTAKE_RATE;
            case CURIOUS, LOYAL -> 0.02D;
        };
    }

    public String describeRisk(PersonalityType type) {
        return "personality:risk:threshold=" + getDangerThreshold(type)
            + ":distance=" + getDangerBlockDistance(type)
            + ":mistake=" + getMistakeRate(type);
    }
}
