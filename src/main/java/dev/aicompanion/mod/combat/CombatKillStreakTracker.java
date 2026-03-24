package dev.aicompanion.mod.combat;

public final class CombatKillStreakTracker {
    private static final long STREAK_TIMEOUT_TICKS = 200L;

    private int streak;
    private long lastKillTick = Long.MIN_VALUE;

    public StreakState recordKill(long gameTick) {
        if (this.lastKillTick == Long.MIN_VALUE || gameTick - this.lastKillTick > STREAK_TIMEOUT_TICKS) {
            this.streak = 1;
        } else {
            this.streak++;
        }
        this.lastKillTick = gameTick;
        String rewardBand = this.streak >= 5 ? "legendary" : this.streak >= 3 ? "surge" : "steady";
        return new StreakState(this.streak, rewardBand);
    }

    public record StreakState(int streak, String rewardBand) {
    }
}
