package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class ExperienceOrbDetector {
    public static final int XP_SCAN_RADIUS = 16;
    public static final int XP_MIN_COUNT = 3;

    public Optional<String> detect(int count, BlockPos nearest) {
        if (count < XP_MIN_COUNT || nearest == null) {
            return Optional.empty();
        }
        BlockPos safePos = nearest.toImmutable();
        return Optional.of("observation:xp_orbs:count=" + count
            + ":nearest=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ());
    }

    public String detectOrbs(int orbCount, BlockPos nearestOrb, int totalXpValue) {
        if (nearestOrb == null) {
            return "observation:xp_orbs:count=0:value=0:priority=low";
        }
        return "observation:xp_orbs:count=" + Math.max(0, orbCount)
            + ":value=" + Math.max(0, totalXpValue)
            + ":priority=" + getCollectionPriority(totalXpValue, 0);
    }

    public boolean shouldCollect(int totalXpValue, double distanceToOrbs) {
        return totalXpValue > 0 && distanceToOrbs <= XP_SCAN_RADIUS && totalXpValue / Math.max(1.0D, distanceToOrbs) >= 1.0D;
    }

    public String getCollectionPriority(int xpValue, int currentLevel) {
        int weighted = xpValue + Math.max(0, currentLevel / 5);
        if (weighted >= 30) {
            return "high";
        }
        if (weighted >= 10) {
            return "medium";
        }
        return "low";
    }
}
