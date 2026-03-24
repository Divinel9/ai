package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityNightSurvival {
    static final long NIGHT_ROUTINE_TRIGGER_TICK = 12500L;
    static final long DAY_TICKS = 24000L;

    String assessNightReadiness(boolean hasShelter, boolean hasBed, int torchCount, int foodLevel, double health) {
        if (!hasShelter || torchCount < 4 || health < 8.0D || foodLevel < 8) {
            return "warning";
        }
        if (hasBed) {
            return "ready";
        }
        return "cautious";
    }

    String getNightPlan(boolean hasShelter, boolean hasBed) {
        if (!hasShelter) {
            return "seek_shelter";
        }
        if (hasBed) {
            return "sleep";
        }
        return "guard";
    }

    long getTimeUntilDawn(long currentTick) {
        long normalized = Math.floorMod(currentTick, DAY_TICKS);
        long dawnTick = 0L;
        if (normalized <= dawnTick) {
            return dawnTick - normalized;
        }
        return DAY_TICKS - normalized;
    }

    int getRiskLevel(boolean hasShelter, int nearbyHostiles) {
        int base = hasShelter ? 20 : 60;
        return Math.min(100, base + Math.max(0, nearbyHostiles) * 10);
    }

    String emitCode(String plan, int risk) {
        return "survival:night:plan=" + normalize(plan) + ":risk=" + Math.max(0, risk);
    }

    String emitCode(String plan, int risk, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:night:plan=" + normalize(plan)
            + ":risk=" + Math.max(0, risk)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + nightMode(normalizedContext)
            + ":focus=" + nightFocus(normalizedContext);
    }

    String strategy(boolean hasBed, int hostileCount, boolean hasIndoorWork) {
        if (hostileCount >= 4) {
            return "barricade";
        }
        if (hasBed) {
            return "sleep";
        }
        if (hasIndoorWork) {
            return "indoor_work";
        }
        return "patrol";
    }

    String emitCode(String strategy) {
        return "survival:night:strategy=" + normalize(strategy);
    }

    String emitCode(String strategy, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:night:strategy=" + normalize(strategy)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + nightMode(normalizedContext)
            + ":focus=" + nightFocus(normalizedContext);
    }

    String executeNightRoutine(long worldTime, BlockPos homePos) {
        long normalized = Math.floorMod(worldTime, DAY_TICKS);
        String mode = normalized >= NIGHT_ROUTINE_TRIGGER_TICK ? "sleep" : "secure";
        BlockPos safeHomePos = homePos == null ? BlockPos.ORIGIN : homePos;
        return "survival:night_routine:mode=" + mode
            + ":home=" + safeHomePos.getX() + "," + safeHomePos.getY() + "," + safeHomePos.getZ();
    }

    String executeNightRoutine(long worldTime, BlockPos homePos, String context, int failureCount) {
        long normalized = Math.floorMod(worldTime, DAY_TICKS);
        String mode = normalized >= NIGHT_ROUTINE_TRIGGER_TICK ? "sleep" : "secure";
        BlockPos safeHomePos = homePos == null ? BlockPos.ORIGIN : homePos;
        String normalizedContext = normalize(context);
        return "survival:night_routine:mode=" + mode
            + ":home=" + safeHomePos.getX() + "," + safeHomePos.getY() + "," + safeHomePos.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":focus=" + nightFocus(normalizedContext)
            + ":state=" + nightMode(normalizedContext);
    }

    private String nightMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "night";
    }

    private String nightFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed", "phantom")) {
            return "sleep";
        }
        return "survival";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "patrol" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
