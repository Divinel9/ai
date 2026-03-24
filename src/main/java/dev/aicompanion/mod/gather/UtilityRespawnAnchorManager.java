package dev.aicompanion.mod.gather;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilityRespawnAnchorManager {
    static final int RESPAWN_ANCHOR_MAX_CHARGE = 4;

    int checkChargeLevel(BlockPos anchorPos, ServerWorld world) {
        if (world == null || anchorPos == null) {
            return 0;
        }
        if (!world.getBlockState(anchorPos).isOf(Blocks.RESPAWN_ANCHOR)) {
            return 0;
        }
        return Math.min(RESPAWN_ANCHOR_MAX_CHARGE, world.getBlockState(anchorPos).get(net.minecraft.block.RespawnAnchorBlock.CHARGES));
    }

    String planRecharge(int currentCharge) {
        int normalized = Math.max(0, Math.min(RESPAWN_ANCHOR_MAX_CHARGE, currentCharge));
        return "utility:respawn_anchor:charge=" + normalized
            + ":need=" + Math.max(0, RESPAWN_ANCHOR_MAX_CHARGE - normalized);
    }

    String planRecharge(int currentCharge, String context, int failureCount) {
        int normalized = Math.max(0, Math.min(RESPAWN_ANCHOR_MAX_CHARGE, currentCharge));
        String normalizedContext = normalize(context);
        return "utility:respawn_anchor:charge=" + normalized
            + ":need=" + Math.max(0, RESPAWN_ANCHOR_MAX_CHARGE - normalized)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + anchorMode(normalizedContext)
            + ":focus=" + anchorFocus(normalizedContext);
    }

    private String anchorMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "secure";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "restock";
        }
        return "charge";
    }

    private String anchorFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "respawn";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "anchor";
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
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
