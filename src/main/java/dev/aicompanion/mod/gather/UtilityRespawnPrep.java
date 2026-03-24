package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilityRespawnPrep {
    static final int BED_CHECK_RADIUS = 3;

    boolean ready(boolean hasBed, boolean hasSpareFood, boolean hasSpareTools) {
        return hasBed && hasSpareFood && hasSpareTools;
    }

    int missingCount(boolean hasBed, boolean hasSpareFood, boolean hasSpareTools) {
        int missing = 0;
        if (!hasBed) {
            missing++;
        }
        if (!hasSpareFood) {
            missing++;
        }
        if (!hasSpareTools) {
            missing++;
        }
        return missing;
    }

    String emitCode(boolean ready, int missingCount) {
        return "survival:respawn:ready=" + ready + ":missing=" + Math.max(0, missingCount);
    }

    String emitCode(boolean ready, int missingCount, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:respawn:ready=" + ready
            + ":missing=" + Math.max(0, missingCount)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + respawnMode(normalizedContext, ready)
            + ":focus=" + respawnFocus(normalizedContext, missingCount);
    }

    String manageBedSpawn(BlockPos bedPos, ServerWorld world) {
        BlockPos safeBedPos = bedPos == null ? BlockPos.ORIGIN : bedPos;
        boolean valid = bedPos != null;
        return "survival:bed_spawn:valid=" + valid + ":radius=" + BED_CHECK_RADIUS + ":pos=" + safeBedPos.getX() + "," + safeBedPos.getY() + "," + safeBedPos.getZ();
    }

    private String respawnMode(String context, boolean ready) {
        if (!ready || containsAny(context, "missing", "failure", "failed", "error")) {
            return "prepare";
        }
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "secure";
        }
        return "ready";
    }

    private String respawnFocus(String context, int missingCount) {
        if (missingCount > 1 || containsAny(context, "bed", "sleep", "night")) {
            return "spawn";
        }
        if (containsAny(context, "food", "hunger")) {
            return "food";
        }
        return "gear";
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
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
