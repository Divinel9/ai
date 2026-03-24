package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalHoglinResponse {
    static final String WARPED_FUNGUS = "warped_fungus";

    String respondToHoglin(BlockPos hoglinPos, boolean hasWarpedFungus) {
        { String __r = respondToHoglin(hoglinPos, hasWarpedFungus, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToHoglin(BlockPos hoglinPos, boolean hasWarpedFungus, String context, int failureCount) {
        BlockPos safeHoglinPos = hoglinPos == null ? BlockPos.ORIGIN : hoglinPos;
        String action = hasWarpedFungus ? "repel" : "pillar_up";
        String normalizedContext = normalize(context);
        return "survival:hoglin:pos=" + safeHoglinPos.getX() + "," + safeHoglinPos.getY() + "," + safeHoglinPos.getZ()
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext, hasWarpedFungus);
    }

    private String threatMode(String context, String action) {
        if ("pillar_up".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "repel";
    }

    private String threatFocus(String context, boolean hasWarpedFungus) {
        if (hasWarpedFungus) {
            return "fungus";
        }
        if (containsAny(context, "nether", "hoglin")) {
            return "nether";
        }
        return "escape";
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
