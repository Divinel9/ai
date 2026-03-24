package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class UtilityPoiAutoRegister {
    private final Map<String, BlockPos> registeredPois = new LinkedHashMap<>();

    boolean shouldRegister(String poiType, BlockPos pos, int existingCount) {
        String key = key(poiType, pos);
        return existingCount <= 0 || !registeredPois.containsKey(key);
    }

    void register(String type, BlockPos pos, String description) {
        registeredPois.put(key(type + "_" + description, pos), pos == null ? BlockPos.ORIGIN : pos);
    }

    int getRegisteredPois() {
        return registeredPois.size();
    }

    String emitCode(String type, int total) {
        return "utility:poi:type=" + normalize(type) + ":total=" + Math.max(0, total);
    }

    String emitCode(String blockType, BlockPos pos) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        return "utility:poi:type=" + normalize(blockType) + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ();
    }

    String emitCode(String blockType, BlockPos pos, String context, int failureCount) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        String type = normalize(blockType);
        String normalizedContext = normalize(context);
        return "utility:poi:type=" + type
            + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":focus=" + poiFocus(type, normalizedContext)
            + ":mode=" + poiMode(normalizedContext);
    }

    private String poiFocus(String type, String context) {
        if (containsAny(type, "furnace") || containsAny(context, "fuel", "furnace", "smelt")) {
            return "fuel";
        }
        if (containsAny(type, "bed") || containsAny(context, "night", "sleep", "phantom")) {
            return "sleep";
        }
        if (containsAny(type, "bell", "jukebox", "lever") || containsAny(context, "redstone", "bell", "jukebox", "toggle")) {
            return "interaction";
        }
        return "general";
    }

    private String poiMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "guarded";
        }
        if (containsAny(context, "failure", "failed", "error", "missing", "no_target")) {
            return "recovery";
        }
        return "register";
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

    private String key(String type, BlockPos pos) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        return normalize(type) + "_" + target.getX() + "_" + target.getY() + "_" + target.getZ();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(Locale.ROOT);
    }
}
