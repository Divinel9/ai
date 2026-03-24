package dev.aicompanion.mod.combat.strategy;

public final class CombatDisengageDecision {
    static final double BASE_DISENGAGE_HEALTH = 0.3D;
    static final double ENEMY_PRESSURE_STEP = 0.05D;
    static final double CONFIDENCE_RELIEF_STEP = 0.1D;
    static final double BOSS_DISENGAGE_SELF_HP = 0.2D;
    static final double BOSS_DISENGAGE_BOSS_HP = 0.5D;
    private static final double PLAYER_SUPPORT_RELIEF = 0.08D;
    private static final double ENEMY_HEALTH_ADVANTAGE = 0.2D;
    private static final double SOLO_PRESSURE_THRESHOLD = 0.28D;
    private static final double OVERWHELMED_THRESHOLD = 0.42D;
    private static final int CROWDING_PRESSURE_COUNT = 3;
    private static final int OVERWHELMED_COUNT = 5;

    public boolean shouldDisengage(double health, int enemyCount, double confidence) {
        double dynamicThreshold = BASE_DISENGAGE_HEALTH
            + (enemyCount * ENEMY_PRESSURE_STEP)
            - (confidence * CONFIDENCE_RELIEF_STEP);
        return health <= dynamicThreshold;
    }

    public boolean shouldDisengage(float companionHealth, float enemyHealth, int enemyCount, boolean playerNearby) {
        double companion = clamp01(companionHealth);
        double enemy = clamp01(enemyHealth);
        int clampedEnemyCount = Math.max(0, enemyCount);
        double threshold = SOLO_PRESSURE_THRESHOLD
            + Math.max(0, clampedEnemyCount - 1) * ENEMY_PRESSURE_STEP
            + Math.max(0.0D, enemy - companion - ENEMY_HEALTH_ADVANTAGE);
        if (playerNearby) {
            threshold -= PLAYER_SUPPORT_RELIEF;
        }
        if (clampedEnemyCount >= OVERWHELMED_COUNT) {
            threshold = Math.max(threshold, OVERWHELMED_THRESHOLD);
        }
        if (!playerNearby && clampedEnemyCount >= CROWDING_PRESSURE_COUNT && companion <= threshold) {
            return true;
        }
        return companion <= clamp01(threshold);
    }

    public boolean shouldDisengageBoss(double health, double bossHealthRatio) {
        return health <= BOSS_DISENGAGE_SELF_HP && bossHealthRatio >= BOSS_DISENGAGE_BOSS_HP;
    }

    private double clamp01(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
