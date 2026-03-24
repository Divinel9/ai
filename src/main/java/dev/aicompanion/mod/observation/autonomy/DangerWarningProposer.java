package dev.aicompanion.mod.observation.autonomy;

import java.util.Locale;
import java.util.Optional;

public final class DangerWarningProposer {
    public static final int COMPOUND_DANGER_MIN_FACTORS = 2;
    private static final int LOW = 0;
    private static final int MEDIUM = 1;
    private static final int HIGH = 2;
    private static final int CRITICAL = 3;

    public Optional<String> evaluateDanger(boolean isNight, String weather, int hostileCount) {
        int level = getDangerLevel(isNight, weather, hostileCount);
        return level <= LOW ? Optional.empty() : Optional.of("suggestion:danger:level=" + level);
    }

    public int getDangerLevel(boolean isNight, String weather, int hostileCount) {
        int level = LOW;
        if (isNight) {
            level = Math.max(level, MEDIUM);
        }
        if ("thunder".equalsIgnoreCase(weather) || "storm".equalsIgnoreCase(weather)) {
            level = Math.max(level, HIGH);
        }
        if (hostileCount >= 3) {
            level = Math.max(level, HIGH);
        }
        if (hostileCount >= 5) {
            level = CRITICAL;
        }
        return level;
    }

    public Optional<String> evaluateCompoundDanger(boolean isNight, boolean lowLight, int hostileCount) {
        int factors = 0;
        if (isNight) {
            factors++;
        }
        if (lowLight) {
            factors++;
        }
        if (hostileCount >= 3) {
            factors++;
        }
        if (factors < COMPOUND_DANGER_MIN_FACTORS) {
            return Optional.empty();
        }
        String level = factors >= 3 ? "critical" : "high";
        return Optional.of("observation:compound_danger:level=" + level + ":factors=" + factors);
    }
}
