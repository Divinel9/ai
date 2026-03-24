package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class FarmingSecuritySystem {
    static final int FENCE_CHECK_INTERVAL = 200;
    static final double MOB_SCAN_RADIUS = 24.0D;
    static final int MIN_LIGHT_LEVEL = 8;
    static final double SECURITY_GOOD_THRESHOLD = 0.8D;
    static final int ALERT_SAFE_MAX = 0;
    static final int ALERT_CAUTION_MAX = 2;

    private final FarmingFenceChecker fenceChecker = new FarmingFenceChecker();
    private final FarmingLightManager lightManager = new FarmingLightManager();

    int getSecurityScore(FarmingTaskController.FieldBounds field, int missingSides, int darkSpots, boolean monitored) {
        int areaPenalty = field == null ? 0 : Math.min(20, Math.max(0, field.area() / 4));
        int score = 100;
        score -= Math.min(40, Math.max(0, missingSides) * 10);
        score -= Math.min(30, Math.max(0, darkSpots) * 4);
        score -= monitored ? 0 : 10;
        score -= areaPenalty;
        return Math.max(0, Math.min(100, score));
    }

    int checkSecurity(boolean hasFence, boolean hasLighting, boolean hasScarecrow, int nearbyHostiles) {
        int score = 100;
        score -= hasFence ? 0 : 30;
        score -= hasLighting ? 0 : 20;
        score -= hasScarecrow ? 0 : 10;
        score -= Math.min(40, Math.max(0, nearbyHostiles) * 10);
        return Math.max(0, Math.min(100, score));
    }

    String getAlertLevel(int hostiles, boolean isNight) {
        int normalizedHostiles = Math.max(0, hostiles);
        if (normalizedHostiles > ALERT_CAUTION_MAX || (isNight && normalizedHostiles > ALERT_SAFE_MAX)) {
            return "danger";
        }
        if (normalizedHostiles > ALERT_SAFE_MAX || isNight) {
            return "caution";
        }
        return "safe";
    }

    String getSecurityUpgrade(int currentScore) {
        int normalizedScore = Math.max(0, Math.min(100, currentScore));
        if (normalizedScore < 40) {
            return "farm:security_upgrade:build_fence";
        }
        if (normalizedScore < 70) {
            return "farm:security_upgrade:add_lighting";
        }
        return "farm:security_upgrade:add_monitoring";
    }

    String emitCode(int securityScore) {
        return "farm:security:score=" + Math.max(0, Math.min(100, securityScore));
    }

    String emitCode(int score, String alert) {
        return "farm:security:score=" + Math.max(0, Math.min(100, score)) + ":alert=" + (alert == null || alert.isBlank() ? "safe" : alert);
    }

    double checkSecurity(FarmingTaskController.FieldBounds field, java.util.Set<BlockPos> fences, int hostileCount, net.minecraft.server.world.ServerWorld world) {
        if (field == null || world == null) {
            return 0.0D;
        }
        int missingSides = this.fenceChecker.countMissingSides(field, fences == null ? java.util.Set.of() : fences);
        FarmingLightManager.LightingReport report = this.lightManager.inspect(field, world);
        int score = getSecurityScore(field, missingSides, report.darkSpots(), hostileCount <= ALERT_SAFE_MAX);
        return Math.max(0.0D, Math.min(1.0D, score / 100.0D));
    }

    boolean isSecure(FarmingTaskController.FieldBounds field, java.util.Set<BlockPos> fences, int hostileCount, net.minecraft.server.world.ServerWorld world) {
        return checkSecurity(field, fences, hostileCount, world) >= SECURITY_GOOD_THRESHOLD;
    }
}
