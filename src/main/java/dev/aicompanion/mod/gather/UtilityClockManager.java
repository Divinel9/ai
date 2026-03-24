package dev.aicompanion.mod.gather;

final class UtilityClockManager {
    static final long DAY_TICKS = 24000L;

    String timeSegment(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, DAY_TICKS);
        if (normalized < 6000L) {
            return "morning";
        }
        if (normalized < 12000L) {
            return "day";
        }
        if (normalized < 18000L) {
            return "evening";
        }
        return "night";
    }

    long getTimeUntilSegment(long timeOfDay, String segment) {
        long normalized = Math.floorMod(timeOfDay, DAY_TICKS);
        long target = switch (segment == null ? "" : segment) {
            case "morning" -> 0L;
            case "day" -> 6000L;
            case "evening" -> 12000L;
            case "night" -> 18000L;
            default -> 0L;
        };
        if (normalized <= target) {
            return target - normalized;
        }
        return DAY_TICKS - normalized + target;
    }

    String emitCode(long timeOfDay) {
        return "utility:clock:time=" + Math.floorMod(timeOfDay, DAY_TICKS)
            + ":segment=" + timeSegment(timeOfDay);
    }

    String emitCode(long timeOfDay, String context, int failureCount) {
        String normalizedContext = context == null || context.isBlank() ? "utility" : context.toLowerCase(java.util.Locale.ROOT);
        return "utility:clock:time=" + Math.floorMod(timeOfDay, DAY_TICKS)
            + ":segment=" + timeSegment(timeOfDay)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + clockMode(normalizedContext)
            + ":focus=" + clockFocus(normalizedContext);
    }

    private String clockMode(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "night_watch";
        }
        if (containsAny(context, "failure", "failed", "error")) {
            return "replan";
        }
        return "schedule";
    }

    private String clockFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "time";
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
}
