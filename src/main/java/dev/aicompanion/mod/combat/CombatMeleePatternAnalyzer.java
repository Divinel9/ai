package dev.aicompanion.mod.combat;

public final class CombatMeleePatternAnalyzer {
    public PatternProfile analyze(long lastSwingGapTicks, int repeatedSwings, boolean shieldBreakerSeen) {
        String pattern = shieldBreakerSeen ? "shield_breaker" : repeatedSwings >= 3 ? "spam" : lastSwingGapTicks <= 8L ? "rush" : "measured";
        double cadence = lastSwingGapTicks <= 0L ? 0.0D : 20.0D / Math.max(1L, lastSwingGapTicks);
        boolean punishWindow = !shieldBreakerSeen && lastSwingGapTicks > 10L;
        return new PatternProfile(pattern, cadence, punishWindow);
    }

    public record PatternProfile(String pattern, double cadence, boolean punishWindow) {
    }
}
