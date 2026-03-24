package dev.aicompanion.mod.observation.autonomy;

import net.minecraft.util.math.BlockPos;

public final class ThreatRetreatDecider {
    public static final int BASE_MAX_ENEMIES = 2;
    private static final double LOW_HEALTH_RATIO = 0.35D;
    private static final double LOW_CONFIDENCE = 0.3D;
    private static final double DESPERATE_HEALTH_RATIO = 0.20D;

    public String decide(int enemyCount, double hpRatio, double confidence) {
        if (enemyCount > BASE_MAX_ENEMIES) {
            return "retreat";
        }
        if (hpRatio < LOW_HEALTH_RATIO || confidence < LOW_CONFIDENCE) {
            return enemyCount > 0 ? "retreat" : "engage";
        }
        return "engage";
    }

    public String emitCode(String decision, int enemyCount) {
        String safeDecision = decision == null || decision.isBlank() ? "engage" : decision;
        return "autonomy:threat:decision=" + safeDecision + ":enemies=" + Math.max(0, enemyCount);
    }

    public boolean shouldRetreat(int hostileCount, double health, double maxHealth, boolean hasEscapeRoute) {
        double normalizedHealth = maxHealth <= 0.0D ? 0.0D : Math.max(0.0D, Math.min(1.0D, health / maxHealth));
        if (!hasEscapeRoute) {
            return hostileCount >= BASE_MAX_ENEMIES + 2 && normalizedHealth < 0.5D;
        }
        return hostileCount > BASE_MAX_ENEMIES || normalizedHealth < LOW_HEALTH_RATIO;
    }

    public String getRetreatDirection(BlockPos threatCenter, BlockPos companionPos) {
        if (threatCenter == null || companionPos == null) {
            return "stay";
        }
        int dx = companionPos.getX() - threatCenter.getX();
        int dz = companionPos.getZ() - threatCenter.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? "east" : "west";
        }
        return dz >= 0 ? "south" : "north";
    }

    public String getRetreatUrgency(double healthPercent, int hostiles) {
        if (healthPercent < DESPERATE_HEALTH_RATIO || hostiles >= BASE_MAX_ENEMIES + 3) {
            return "DESPERATE";
        }
        if (healthPercent < LOW_HEALTH_RATIO || hostiles > BASE_MAX_ENEMIES) {
            return "HASTY";
        }
        return "ORDERLY";
    }
}
