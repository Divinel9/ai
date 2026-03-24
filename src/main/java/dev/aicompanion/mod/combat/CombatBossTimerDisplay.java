package dev.aicompanion.mod.combat;

public final class CombatBossTimerDisplay {
    public BossTimer render(long startTick, long currentTick, int phase) {
        long elapsed = Math.max(0L, currentTick - startTick);
        String code = "combat:boss_timer:phase=" + phase + ":elapsed=" + elapsed;
        return new BossTimer(elapsed, phase, code);
    }

    public record BossTimer(long elapsedTicks, int phase, String statusCode) {
    }
}
