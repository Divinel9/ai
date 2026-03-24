package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalStormShelter {
    static final int STORM_SHELTER_SEARCH = 32;

    BlockPos findStormShelter(BlockPos currentPos, ServerWorld world) {
        return (currentPos == null ? BlockPos.ORIGIN : currentPos).toImmutable();
    }

    String emitCode(BlockPos shelterPos) {
        { String __r = emitCode(shelterPos, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(BlockPos shelterPos, String context, int failureCount) {
        BlockPos safeShelterPos = shelterPos == null ? BlockPos.ORIGIN : shelterPos;
        String normalizedContext = normalize(context);
        return "survival:storm_shelter:pos=" + safeShelterPos.getX() + "," + safeShelterPos.getY() + "," + safeShelterPos.getZ()
            + ":radius=" + STORM_SHELTER_SEARCH
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + shelterMode(normalizedContext)
            + ":focus=" + shelterFocus(normalizedContext);
    }

    private String shelterMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "shelter";
    }

    private String shelterFocus(String context) {
        if (containsAny(context, "thunder", "storm", "rain")) {
            return "weather";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        return "shelter";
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
