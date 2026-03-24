package dev.aicompanion.mod.combat;

import java.util.Optional;

public final class CombatProgressReporter {
    static final int REPORT_COOLDOWN_TICKS = 60;
    static final double HALF_THRESHOLD = 0.45D;
    static final double ALMOST_THRESHOLD = 0.201D;
    static final String KILL_REPORT_CODE = "combat.kill_report";
    static final int KILL_REPORT_INTERVAL = 3;
    private static final float LOW_ALLY_HEALTH_THRESHOLD = 0.3F;
    private static final String PROGRESS_FINISHING_CODE = "combat.progress_finishing";
    private static final String PROGRESS_HOLD_CODE = "combat.progress_hold";
    private static final String PROGRESS_DANGER_CODE = "combat.progress_danger";
    private long lastReportTick = -REPORT_COOLDOWN_TICKS;

    public Optional<String> checkProgress(float targetHealthPct, long currentTick) {
        if (currentTick - this.lastReportTick < REPORT_COOLDOWN_TICKS) {
            return Optional.empty();
        }
        if (targetHealthPct <= ALMOST_THRESHOLD) {
            this.lastReportTick = currentTick;
            return Optional.of("combat:progress:almost_defeated");
        }
        if (targetHealthPct <= HALF_THRESHOLD) {
            this.lastReportTick = currentTick;
            return Optional.of("combat:progress:half_defeated");
        }
        return Optional.empty();
    }

    public void resetCooldown() {
        this.lastReportTick = -REPORT_COOLDOWN_TICKS;
    }

    public String reportKillCount(int totalKills, int remainingEnemies) {
        return KILL_REPORT_CODE + ":kills=" + totalKills + ":remaining=" + remainingEnemies;
    }

    public String report(int totalEnemies, int killed, float companionHealth, float playerHealth, long elapsed) {
        int normalizedTotal = Math.max(1, totalEnemies);
        int normalizedKilled = Math.max(0, killed);
        double progress = normalizedKilled / (double) normalizedTotal;
        if (companionHealth <= LOW_ALLY_HEALTH_THRESHOLD || playerHealth <= LOW_ALLY_HEALTH_THRESHOLD) {
            return PROGRESS_DANGER_CODE + ":elapsed=" + elapsed;
        }
        if (progress >= 0.75D) {
            return PROGRESS_FINISHING_CODE + ":progress=" + Math.round(progress * 100.0D);
        }
        return PROGRESS_HOLD_CODE + ":progress=" + Math.round(progress * 100.0D);
    }
}
