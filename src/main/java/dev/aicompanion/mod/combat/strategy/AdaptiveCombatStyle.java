package dev.aicompanion.mod.combat.strategy;

public final class AdaptiveCombatStyle {
    public static final int DIFFICULTY_ADJUST_WINDOW = 10;
    public static final double AGGRESSIVE_WIN_RATIO = 0.7D;
    public static final double DEFENSIVE_LOSS_RATIO = 0.5D;
    public static final double BASE_ENGAGE_DISTANCE = 3.0D;
    public static final double CAUTION_DISTANCE_BONUS = 5.0D;
    public static final int DEFAULT_AGGRESSION_LEVEL = 5;
    public static final int MIN_AGGRESSION = 0;
    public static final int MAX_AGGRESSION = 10;
    public static final double ENGAGE_HEALTH_MIN_AGGRESSIVE = 0.2D;
    public static final double ENGAGE_HEALTH_MIN_PASSIVE = 0.6D;
    private static final float CLOSE_RANGE = 3.5F;
    private static final float MID_RANGE = 8.0F;
    private static final String STYLE_KITE = "kite";
    private static final String STYLE_ZIGZAG = "zigzag_approach";
    private static final String STYLE_PRESSURE = "pressure";
    private static final String STYLE_SHIELD_ADVANCE = "shield_advance";
    private static final String STYLE_RANGED_HARASS = "ranged_harass";
    private static final String STYLE_BALANCED = "balanced";

    static final double AGGRESSIVE_WIN_RATE = AGGRESSIVE_WIN_RATIO;
    static final double DEFENSIVE_WIN_RATE = 0.3D;

    private int aggressionLevel = DEFAULT_AGGRESSION_LEVEL;
    private String lastDifficultyMode = "balanced";

    public String adjustStyle(String mobType, double winRate) {
        if (winRate <= DEFENSIVE_WIN_RATE) {
            return "defensive";
        }
        if (winRate >= AGGRESSIVE_WIN_RATE) {
            return "aggressive";
        }
        return "balanced";
    }

    public String adjustDifficulty(int recentWins, int recentLosses) {
        int total = Math.max(1, recentWins + recentLosses);
        double winRatio = recentWins / (double) total;
        double lossRatio = recentLosses / (double) total;
        if (winRatio >= AGGRESSIVE_WIN_RATIO) {
            this.lastDifficultyMode = "aggressive";
        } else if (lossRatio >= DEFENSIVE_LOSS_RATIO) {
            this.lastDifficultyMode = "defensive";
        } else {
            this.lastDifficultyMode = "balanced";
        }
        return this.lastDifficultyMode;
    }

    public double getAdaptiveEngageDistance(String enemyType, double cautionLevel) {
        String normalized = enemyType == null ? "" : enemyType.toLowerCase();
        double base = BASE_ENGAGE_DISTANCE;
        if (normalized.contains("creeper") || normalized.contains("wither")) {
            base += 2.0D;
        }
        return base + (Math.max(0.0D, cautionLevel) * CAUTION_DISTANCE_BONUS);
    }

    public void setAggressionLevel(int level) {
        this.aggressionLevel = Math.max(MIN_AGGRESSION, Math.min(MAX_AGGRESSION, level));
    }

    public int getAggressionLevel() {
        return this.aggressionLevel;
    }

    public boolean shouldEngage(int aggressionLevel, int enemyCount, double healthPct) {
        double minimumHealth = aggressionLevel >= 7 ? ENGAGE_HEALTH_MIN_AGGRESSIVE : ENGAGE_HEALTH_MIN_PASSIVE;
        if (healthPct < minimumHealth) {
            return false;
        }
        int enemyLimit = aggressionLevel >= 7 ? 5 : 2;
        return enemyCount <= enemyLimit;
    }

    public String selectStyle(String enemyType, float distance, boolean hasShield, boolean hasBow) {
        String normalizedEnemy = enemyType == null ? "" : enemyType.toLowerCase();
        if (normalizedEnemy.contains("creeper")) {
            return STYLE_KITE;
        }
        if (normalizedEnemy.contains("skeleton") || normalizedEnemy.contains("stray") || normalizedEnemy.contains("pillager")) {
            return hasShield ? STYLE_SHIELD_ADVANCE : STYLE_ZIGZAG;
        }
        if (normalizedEnemy.contains("phantom") && hasBow) {
            return STYLE_RANGED_HARASS;
        }
        if (distance > MID_RANGE && hasBow) {
            return STYLE_RANGED_HARASS;
        }
        if (distance <= CLOSE_RANGE) {
            return STYLE_PRESSURE;
        }
        return hasShield ? STYLE_SHIELD_ADVANCE : STYLE_BALANCED;
    }
}
