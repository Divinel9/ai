package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingSeedManager {
    static final int SEED_LOW_THRESHOLD = 10;
    static final int SEED_CRITICAL_THRESHOLD = 3;

    enum SeedLevel { STABLE, LOW, CRITICAL }

    SeedLevel assess(int remaining) {
        if (remaining <= SEED_CRITICAL_THRESHOLD) {
            return SeedLevel.CRITICAL;
        }
        if (remaining <= SEED_LOW_THRESHOLD) {
            return SeedLevel.LOW;
        }
        return SeedLevel.STABLE;
    }

    String emitCode(String cropType, int remaining) {
        return "farm:seed_low:type=" + (cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT))
            + ":remaining=" + Math.max(0, remaining);
    }
}
