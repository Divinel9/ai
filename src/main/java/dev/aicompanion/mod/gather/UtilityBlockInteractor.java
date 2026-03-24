package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilityBlockInteractor {
    static final int DOOR_AUTO_CLOSE_TICKS = 60;
    static final int LEVER_TOGGLE_COOLDOWN = 20;

    boolean canInteract(String blockType, boolean hasRequiredTool) {
        String interaction = getInteractionType(blockType);
        return hasRequiredTool || "open".equals(interaction) || "activate".equals(interaction);
    }

    String getInteractionType(String blockType) {
        String normalized = normalize(blockType);
        if (normalized.contains("door") || normalized.contains("chest") || normalized.contains("trapdoor")) {
            return "open";
        }
        if (normalized.contains("lever") || normalized.contains("button") || normalized.contains("jukebox")) {
            return "activate";
        }
        if (normalized.contains("crop") || normalized.contains("wheat") || normalized.contains("potato")) {
            return "harvest";
        }
        return "break";
    }

    String getRequiredTool(String blockType) {
        String normalized = normalize(blockType);
        if (normalized.contains("ore") || normalized.contains("stone")) {
            return "pickaxe";
        }
        if (normalized.contains("wood") || normalized.contains("log")) {
            return "axe";
        }
        return "hand";
    }

    String interact(String blockType, String action) {
        return "utility:interact:result="
            + normalize(blockType)
            + "_"
            + normalize(action)
            + ":cooldown="
            + ("activate".equals(normalize(action)) ? LEVER_TOGGLE_COOLDOWN : DOOR_AUTO_CLOSE_TICKS);
    }

    String emitCode(String block, String action) {
        return "utility:interact:block=" + normalize(block) + ":action=" + normalize(action);
    }

    String emitCode(String blockType, BlockPos pos, String action) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        return "utility:interact:block=" + normalize(blockType) + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ() + ":action=" + normalize(action);
    }

    String emitCode(String blockType, BlockPos pos, String action, String context, int failureCount) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        String normalizedBlock = normalize(blockType);
        String normalizedContext = normalize(context);
        String normalizedAction = normalize(action);
        return "utility:interact:block=" + normalizedBlock
            + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":action=" + normalizedAction
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + interactionMode(normalizedBlock, normalizedAction, normalizedContext)
            + ":focus=" + interactionFocus(normalizedBlock, normalizedContext);
    }

    private String interactionMode(String blockType, String action, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "guarded";
        }
        if (containsAny(context, "failure", "failed", "error", "invalid")) {
            return "retry";
        }
        if ("activate".equals(action) || containsAny(blockType, "lever", "button", "jukebox", "bell")) {
            return "activate";
        }
        return "interact";
    }

    private String interactionFocus(String blockType, String context) {
        if (containsAny(context, "redstone", "toggle") || containsAny(blockType, "lever", "button")) {
            return "interaction";
        }
        if (containsAny(context, "bell", "raid", "alarm") || containsAny(blockType, "bell")) {
            return "alarm";
        }
        if (containsAny(context, "jukebox", "disc", "music") || containsAny(blockType, "jukebox")) {
            return "media";
        }
        return "utility";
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
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
