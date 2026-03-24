package dev.aicompanion.mod.task.quality;

public final class CombatEffectivenessScorer {
    public static final float COMBAT_EFFICIENCY_WEIGHT = 0.6f;

    public float scoreCombat(int damageDealt, int damageReceived, int mobsKilled, int ticksElapsed) {
        int safeDamageDealt = Math.max(0, damageDealt);
        int safeDamageReceived = Math.max(0, damageReceived);
        int safeMobsKilled = Math.max(0, mobsKilled);
        int safeTicksElapsed = Math.max(1, ticksElapsed);
        float damageRatio = safeDamageDealt / (float) Math.max(1, safeDamageReceived + 1);
        float killRate = safeMobsKilled / (float) safeTicksElapsed;
        return Math.max(0.0f, damageRatio * COMBAT_EFFICIENCY_WEIGHT + killRate * (1.0f - COMBAT_EFFICIENCY_WEIGHT));
    }
}
