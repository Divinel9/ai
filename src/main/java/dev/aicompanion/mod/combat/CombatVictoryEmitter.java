package dev.aicompanion.mod.combat;

import java.util.Random;

public final class CombatVictoryEmitter {
    static final String VICTORY_NORMAL_CODE = "combat.victory";
    static final String VICTORY_BOSS_CODE = "combat.victory_boss";
    static final long VICTORY_COOLDOWN_TICKS = 200L;
    static final String[] VICTORY_CODES = {
        "combat:dialogue:victory:variant_1",
        "combat:dialogue:victory:variant_2",
        "combat:dialogue:victory:variant_3",
        "combat:dialogue:victory:variant_4",
        "combat:dialogue:victory:variant_5"
    };
    private static final int STREAK_KILL_COUNT = 3;
    private static final float CLUTCH_HEALTH_THRESHOLD = 0.2F;
    private static final long LONG_FIGHT_TICKS = 600L;
    private static final String VICTORY_STREAK_CODE = "combat.victory_streak";
    private static final String VICTORY_CLUTCH_CODE = "combat.victory_clutch";
    private int lastIndex = -1;

    public String emitVictoryCode(Random random) {
        Random safeRandom = random == null ? new Random(0L) : random;
        int next = safeRandom.nextInt(VICTORY_CODES.length);
        if (VICTORY_CODES.length > 1 && next == this.lastIndex) next = (next + 1) % VICTORY_CODES.length;
        this.lastIndex = next;
        return VICTORY_CODES[next];
    }

    public int getVariantCount() {
        return VICTORY_CODES.length;
    }

    public String emitVictoryCelebration(String enemyType, boolean isBoss) {
        return (isBoss ? VICTORY_BOSS_CODE : VICTORY_NORMAL_CODE) + ":" + (enemyType == null ? "unknown" : enemyType);
    }

    public String emitVictory(String enemyType, int killCount, float remainingHealth, long fightDuration, boolean wasBoss) {
        String normalizedEnemy = enemyType == null || enemyType.isBlank() ? "unknown" : enemyType;
        if (wasBoss) {
            return VICTORY_BOSS_CODE + ":" + normalizedEnemy;
        }
        if (killCount >= STREAK_KILL_COUNT) {
            return VICTORY_STREAK_CODE + ":" + killCount;
        }
        if (remainingHealth <= CLUTCH_HEALTH_THRESHOLD || fightDuration >= LONG_FIGHT_TICKS) {
            return VICTORY_CLUTCH_CODE + ":" + normalizedEnemy;
        }
        return VICTORY_NORMAL_CODE + ":" + normalizedEnemy;
    }
}
