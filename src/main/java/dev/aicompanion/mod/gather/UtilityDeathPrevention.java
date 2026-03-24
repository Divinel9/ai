package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilityDeathPrevention {
    static final double DANGER_HEALTH_RATIO = 0.25D;
    static final int DANGER_HOSTILES = 4;
    static final long ITEM_DESPAWN_TICKS = 6000L;

    boolean shouldPrevent(double healthRatio, int hostileCount, boolean hasShield, boolean hasTotem) {
        return healthRatio <= DANGER_HEALTH_RATIO || hostileCount >= DANGER_HOSTILES || hasTotem;
    }

    String plan(double healthRatio, int hostileCount, boolean hasShield, boolean hasTotem) {
        if (hasTotem && healthRatio <= 0.35D) {
            return "totem";
        }
        if (healthRatio <= DANGER_HEALTH_RATIO || hostileCount >= DANGER_HOSTILES + 2) {
            return "retreat";
        }
        if (hasShield && hostileCount >= 2) {
            return "shield";
        }
        return "heal";
    }

    String emitCode(String mode) {
        String normalizedMode = mode == null || mode.isBlank() ? "heal" : mode.toLowerCase(java.util.Locale.ROOT);
        return "survival:death_prevention:mode=" + normalizedMode;
    }

    String emitCode(String mode, String context, int failureCount) {
        String normalizedMode = mode == null || mode.isBlank() ? "heal" : mode.toLowerCase(Locale.ROOT);
        String normalizedContext = normalize(context);
        return "survival:death_prevention:mode=" + normalizedMode
            + ":pressure=" + Math.max(0, failureCount)
            + ":state=" + preventionMode(normalizedContext)
            + ":focus=" + preventionFocus(normalizedContext);
    }

    String planDeathRecovery(BlockPos deathPos, long deathTick) {
        BlockPos safeDeathPos = deathPos == null ? BlockPos.ORIGIN : deathPos;
        long recoverBy = Math.max(0L, deathTick) + ITEM_DESPAWN_TICKS;
        return "survival:death_recovery:pos=" + safeDeathPos.getX() + "," + safeDeathPos.getY() + "," + safeDeathPos.getZ() + ":recover_by=" + recoverBy;
    }

    private String preventionMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "critical";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "prevent";
    }

    private String preventionFocus(String context) {
        if (containsAny(context, "totem", "shield", "hostile")) {
            return "combat";
        }
        if (containsAny(context, "sleep", "night", "bed", "phantom")) {
            return "sleep";
        }
        return "survival";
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
