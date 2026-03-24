package dev.aicompanion.mod.combat;

import java.util.Optional;

public final class CombatExperienceBragger {
    static final int CONFIDENCE_THRESHOLD = 10;
    static final int STREAK_NORMAL = 1;
    static final int STREAK_GOOD = 3;
    static final int STREAK_GREAT = 5;
    static final int STREAK_LEGENDARY = 10;
    static final long STREAK_TIMEOUT_TICKS = 200L;
    private static final int TOTAL_KILLS_VETERAN = 25;
    private static final int TOTAL_KILLS_MASTER = 50;
    private static final String BRAG_STREAK_CODE = "combat.brag_streak";
    private static final String BRAG_VETERAN_CODE = "combat.brag_veteran";
    private static final String BRAG_MASTER_CODE = "combat.brag_master";
    private static final String BRAG_SLAYER_CODE = "combat.brag_slayer";
    private static final String BRAG_READY_CODE = "combat.brag_ready";

    private int killStreak;

    public Optional<String> checkConfidence(String targetTypeKey, int defeatedCount) {
        if (targetTypeKey == null || targetTypeKey.isBlank() || defeatedCount < CONFIDENCE_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of("combat:experience:confident:" + targetTypeKey + ":" + defeatedCount);
    }

    public int incrementKillStreak() {
        this.killStreak++;
        return this.killStreak;
    }

    public String getKillStreakExcitement() {
        if (this.killStreak >= STREAK_LEGENDARY) {
            return "combat.streak.legendary";
        }
        if (this.killStreak >= STREAK_GREAT) {
            return "combat.streak.great";
        }
        if (this.killStreak >= STREAK_GOOD) {
            return "combat.streak.good";
        }
        return "combat.streak.normal";
    }

    public int checkStreakExpiry(long lastKillTick, long currentTick) {
        if (currentTick - lastKillTick > STREAK_TIMEOUT_TICKS) {
            this.killStreak = 0;
        }
        return this.killStreak;
    }

    public String emitBrag(int totalKills, int currentStreak, String lastKillType) {
        String normalizedKillType = lastKillType == null || lastKillType.isBlank() ? "unknown" : lastKillType;
        if (currentStreak >= STREAK_GREAT) {
            return BRAG_STREAK_CODE + ":" + currentStreak;
        }
        if (totalKills >= TOTAL_KILLS_MASTER) {
            return BRAG_MASTER_CODE + ":" + normalizedKillType;
        }
        if (totalKills >= TOTAL_KILLS_VETERAN) {
            return BRAG_VETERAN_CODE + ":" + normalizedKillType;
        }
        if (!"unknown".equals(normalizedKillType)) {
            return BRAG_SLAYER_CODE + ":" + normalizedKillType;
        }
        return BRAG_READY_CODE;
    }
}
