package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalSupplyChain {
    static final int SUPPLY_CHAIN_CHECK_INTERVAL = 6000;

    String automateSupplyChain(BlockPos farmPos, BlockPos storagePos, BlockPos basePos) {
        { String __r = automateSupplyChain(farmPos, storagePos, basePos, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String automateSupplyChain(BlockPos farmPos, BlockPos storagePos, BlockPos basePos, String context, int failureCount) {
        BlockPos safeFarm = normalize(farmPos == null ? BlockPos.ORIGIN : farmPos);
        BlockPos safeStorage = normalize(storagePos == null ? safeFarm : storagePos);
        BlockPos safeBase = normalize(basePos == null ? safeStorage : basePos);
        String normalizedContext = normalizeContext(context);
        return "survival:supply_chain:farm=" + safeFarm.getX() + "," + safeFarm.getY() + "," + safeFarm.getZ()
            + ":storage=" + safeStorage.getX() + "," + safeStorage.getY() + "," + safeStorage.getZ()
            + ":base=" + safeBase.getX() + "," + safeBase.getY() + "," + safeBase.getZ()
            + ":interval=" + SUPPLY_CHAIN_CHECK_INTERVAL
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + chainMode(normalizedContext)
            + ":focus=" + chainFocus(normalizedContext);
    }

    private static BlockPos normalize(BlockPos pos) {
        return pos.getY() == 0 ? new BlockPos(pos.getX(), 64, pos.getZ()) : pos;
    }

    private String chainMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "route";
    }

    private String chainFocus(String context) {
        if (containsAny(context, "food", "farm", "harvest")) {
            return "food";
        }
        if (containsAny(context, "bed", "sleep", "base")) {
            return "base";
        }
        return "supply";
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

    private String normalizeContext(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
