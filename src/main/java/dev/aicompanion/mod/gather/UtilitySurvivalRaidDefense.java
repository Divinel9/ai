package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalRaidDefense {
    static final int RAID_MAX_WAVES = 7;
    static final double RAID_RESPONSE_PRIORITY = 0.95D;

    String planRaidDefense(BlockPos villageCenter, int raidWave) {
        BlockPos safeCenter = villageCenter == null ? BlockPos.ORIGIN : villageCenter;
        int safeWave = Math.max(1, Math.min(RAID_MAX_WAVES, raidWave));
        String loadout = safeWave >= 5 ? "potion_bow" : "shield_melee";
        return "survival:raid_defense:wave=" + safeWave + ":loadout=" + loadout
            + ":center=" + safeCenter.getX() + "," + safeCenter.getY() + "," + safeCenter.getZ();
    }

    String planRaidDefense(BlockPos villageCenter, int raidWave, String context, int failureCount) {
        BlockPos safeCenter = villageCenter == null ? BlockPos.ORIGIN : villageCenter;
        int safeWave = Math.max(1, Math.min(RAID_MAX_WAVES, raidWave));
        String loadout = safeWave >= 5 ? "potion_bow" : "shield_melee";
        String normalizedContext = normalize(context);
        return "survival:raid_defense:wave="
            + safeWave
            + ":loadout="
            + loadout
            + ":center="
            + safeCenter.getX()
            + ","
            + safeCenter.getY()
            + ","
            + safeCenter.getZ()
            + ":priority="
            + RAID_RESPONSE_PRIORITY
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + threatMode(normalizedContext, safeWave)
            + ":focus="
            + threatFocus(normalizedContext, loadout);
    }

    private String threatMode(String context, int wave) {
        if (wave >= 5 || containsAny(context, "critical", "unsafe", "danger", "raid")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "defend";
    }

    private String threatFocus(String context, String loadout) {
        if ("potion_bow".equals(loadout)) {
            return "wave";
        }
        if (containsAny(context, "village", "pillager", "ravager", "raid")) {
            return "village";
        }
        return "shield";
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
