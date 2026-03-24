package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class UtilityMaintenanceSchedule {
    static final long MAINTENANCE_INTERVAL_TICKS = 72000L;

    String scheduleMaintenace(List<String> systemIds, long currentTick) {
        List<String> safeSystems = systemIds == null ? List.of() : systemIds.stream().map(this::normalize).toList();
        String first = safeSystems.isEmpty() ? "none" : safeSystems.getFirst();
        long nextTick = Math.max(0L, currentTick + Math.max(200L, MAINTENANCE_INTERVAL_TICKS));
        return "utility:maintenance:systems=" + safeSystems.size() + ":first=" + first + ":tick=" + nextTick;
    }

    String scheduleMaintenace(List<String> systemIds, long currentTick, String currentAction, int failureCount, String context) {
        List<String> safeSystems = systemIds == null ? List.of() : systemIds.stream().map(this::normalize).toList();
        String first = safeSystems.isEmpty() ? "none" : safeSystems.getFirst();
        String normalizedAction = normalize(currentAction);
        String normalizedContext = normalize(context);
        long nextTick = maintenanceTick(currentTick, failureCount, normalizedContext);
        return "utility:maintenance:systems=" + safeSystems.size()
            + ":first=" + first
            + ":tick=" + nextTick
            + ":mode=" + maintenanceMode(normalizedAction, normalizedContext)
            + ":pressure=" + Math.max(0, failureCount)
            + ":focus=" + maintenanceFocus(normalizedAction, normalizedContext);
    }

    private long maintenanceTick(long currentTick, int failureCount, String context) {
        long interval = MAINTENANCE_INTERVAL_TICKS;
        if (containsAny(context, "critical", "unsafe", "danger")) {
            interval /= 6L;
        } else if (Math.max(0, failureCount) >= 3 || containsAny(context, "failure", "failed", "error", "invalid")) {
            interval /= 3L;
        } else if (containsAny(context, "fuel", "night", "redstone", "bell", "jukebox")) {
            interval /= 2L;
        }
        return Math.max(0L, currentTick + Math.max(200L, interval));
    }

    private String maintenanceMode(String action, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "emergency";
        }
        if ("fuel_furnace".equals(action) || containsAny(context, "fuel", "smelt", "furnace")) {
            return "supply";
        }
        if ("use_bed".equals(action) || containsAny(context, "night", "sleep", "phantom")) {
            return "night";
        }
        if ("toggle_block".equals(action) || "ring_bell".equals(action) || containsAny(context, "redstone", "bell", "alarm")) {
            return "interaction";
        }
        return "steady";
    }

    private String maintenanceFocus(String action, String context) {
        if ("fuel_furnace".equals(action) || containsAny(context, "fuel", "smelt", "furnace")) {
            return "resources";
        }
        if ("use_bed".equals(action) || containsAny(context, "night", "sleep", "phantom")) {
            return "shelter";
        }
        if ("toggle_block".equals(action) || "ring_bell".equals(action) || containsAny(context, "redstone", "bell", "alarm")) {
            return "devices";
        }
        return "base";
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
        return value == null || value.isBlank() ? "none" : value.toLowerCase(Locale.ROOT);
    }
}
