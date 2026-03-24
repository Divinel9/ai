package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilityXpManager {
    static final int XP_FARM_DETECTION_RADIUS = 32;
    static final int REPAIR_XP_COST_ESTIMATE = 2;

    boolean shouldEnchant(int currentLevel, int targetLevel) {
        return Math.max(0, currentLevel) >= Math.max(0, targetLevel);
    }

    int getXpForLevel(int level) {
        int safeLevel = Math.max(0, level);
        return safeLevel * safeLevel + (6 * safeLevel);
    }

    String getBestXpSource(boolean hasMobFarm, boolean hasFurnace) {
        if (hasMobFarm) {
            return "mob_farm";
        }
        if (hasFurnace) {
            return "furnace";
        }
        return "mining";
    }

    int reserveLevel(int currentLevel) {
        return Math.max(0, currentLevel - REPAIR_XP_COST_ESTIMATE);
    }

    boolean detectXpFarm(BlockPos center, int radius, ServerWorld world) {
        if (world == null) {
            return false;
        }
        BlockPos origin = center == null ? world.getSpawnPos() : center;
        int scanRadius = Math.max(0, Math.min(XP_FARM_DETECTION_RADIUS, radius));
        for (BlockPos pos : BlockPos.iterate(origin.add(-scanRadius, -2, -scanRadius), origin.add(scanRadius, 4, scanRadius))) {
            if (world.getBlockState(pos).isOf(Blocks.SPAWNER)) {
                return true;
            }
        }
        return false;
    }

    String emitCode(int level, int needed, String action) {
        return "utility:xp:level=" + Math.max(0, level)
            + ":needed=" + Math.max(0, needed)
            + ":for=" + (action == null || action.isBlank() ? "utility" : action.toLowerCase(java.util.Locale.ROOT));
    }

    String emitCode(int level, int needed, String action, String context, int failureCount) {
        String normalizedContext = context == null || context.isBlank() ? "utility" : context.toLowerCase(Locale.ROOT);
        return "utility:xp:level=" + Math.max(0, level)
            + ":needed=" + Math.max(0, needed)
            + ":for=" + (action == null || action.isBlank() ? "utility" : action.toLowerCase(Locale.ROOT))
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + xpMode(normalizedContext)
            + ":focus=" + xpFocus(normalizedContext);
    }

    String emitFarmCode(boolean detected) {
        return "utility:xp_farm:detected=" + detected + ":radius=" + XP_FARM_DETECTION_RADIUS;
    }

    private String xpMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "reserve";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "rebuild";
        }
        if (containsAny(context, "repair", "enchant")) {
            return "prepare";
        }
        return "steady";
    }

    private String xpFocus(String context) {
        if (containsAny(context, "repair")) {
            return "maintenance";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "supply";
        }
        return "xp";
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
