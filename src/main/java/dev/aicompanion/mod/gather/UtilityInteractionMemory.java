package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class UtilityInteractionMemory {
    static final int MEMORY_LIMIT = 32;
    private final Map<BlockPos, String> rememberedStates = new LinkedHashMap<>();

    void remember(String type, BlockPos pos, String state) {
        if (pos == null) {
            return;
        }
        if (this.rememberedStates.size() >= MEMORY_LIMIT && !this.rememberedStates.containsKey(pos)) {
            BlockPos oldest = this.rememberedStates.keySet().iterator().next();
            this.rememberedStates.remove(oldest);
        }
        this.rememberedStates.put(pos.toImmutable(), normalize(type) + ":" + normalize(state));
    }

    String recall(BlockPos pos) {
        if (pos == null) {
            return "unknown:unknown";
        }
        return this.rememberedStates.getOrDefault(pos, "unknown:unknown");
    }

    String emitCode(String type, BlockPos pos, String state) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        return "utility:interaction:type=" + normalize(type) + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ() + ":state=" + normalize(state);
    }

    String emitCode(String type, BlockPos pos, String state, String context, int failureCount) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        String normalizedContext = normalize(context);
        return "utility:interaction:type=" + normalize(type)
            + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":state=" + normalize(state)
            + ":pressure=" + Math.max(0, failureCount)
            + ":focus=" + interactionFocus(normalizedContext)
            + ":memory=" + memoryMode(normalizedContext);
    }

    private String interactionFocus(String context) {
        if (containsAny(context, "redstone", "lever", "button", "toggle")) {
            return "interaction";
        }
        if (containsAny(context, "bell", "raid", "alarm")) {
            return "alarm";
        }
        if (containsAny(context, "jukebox", "disc", "music")) {
            return "media";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "supply";
        }
        return "general";
    }

    private String memoryMode(String context) {
        if (containsAny(context, "failure", "failed", "error", "invalid")) {
            return "recheck";
        }
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "guarded";
        }
        return "record";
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
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
