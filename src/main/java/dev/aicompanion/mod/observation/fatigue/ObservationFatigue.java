package dev.aicompanion.mod.observation.fatigue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class ObservationFatigue {
    public static final double FATIGUE_INCREMENT = 0.05D;
    public static final double FATIGUE_DECAY_RATE = 0.01D;
    public static final double MAX_FATIGUE = 0.8D;
    private static final double TICK_BUDGET_MS = 3.0D;
    private static final double FATIGUE_RECOVERY_RATE = 0.1D;
    private static final int MIN_ACTIVE_GROUPS = 3;
    private static final double TPS_LOW_THRESHOLD = 15.0D;
    private static final double TPS_CRITICAL_THRESHOLD = 10.0D;
    private static final double THROTTLE_FACTOR = 0.5D;
    private final Map<BlockPos, Double> fatigueByArea = new HashMap<>();
    private BlockPos lastArea;

    public double getFatigueLevel(int visitCount) {
        return Math.min(MAX_FATIGUE_LEVEL, Math.max(0, visitCount) * FATIGUE_RATE);
    }

    public double getDetectionChance(double fatigue) {
        return Math.max(0.0D, 1.0D - Math.max(0.0D, fatigue));
    }

    public float getFatigueScore(BlockPos area) {
        return area == null ? (float) 0.0D : this.fatigueByArea.getOrDefault(area.toImmutable(), 0.0D).floatValue();
    }

    public float visit(BlockPos area) {
        if (area == null) {
            return (float) 0.0D;
        }
        BlockPos key = area.toImmutable();
        if (this.lastArea != null && !this.lastArea.equals(key)) {
            this.fatigueByArea.put(key, 0.0D);
        }
        double updated = Math.min(MAX_FATIGUE, getFatigueScore(key) + FATIGUE_INCREMENT);
        this.fatigueByArea.put(key, updated);
        this.lastArea = key;
        return (float) updated;
    }

    public void decay(BlockPos area) {
        if (area == null) {
            return;
        }
        BlockPos key = area.toImmutable();
        this.fatigueByArea.put(key, Math.max(0.0D, getFatigueScore(key) - FATIGUE_DECAY_RATE));
    }

    public void resetIfMoved(BlockPos newArea) {
        if (newArea == null) {
            return;
        }
        BlockPos key = newArea.toImmutable();
        if (this.lastArea != null && !this.lastArea.equals(key)) {
            this.fatigueByArea.put(key, 0.0D);
        }
        this.lastArea = key;
    }

    private static final double FATIGUE_RATE = 0.1D;
    private static final double MAX_FATIGUE_LEVEL = 0.8D;

    public boolean shouldSkipLowPriorityGroup(double tickCostMs, int activeGroups) {
        return tickCostMs > TICK_BUDGET_MS && activeGroups > MIN_ACTIVE_GROUPS;
    }

    public double recover(double currentFatigue) {
        return Math.max(0.0D, currentFatigue - FATIGUE_RECOVERY_RATE);
    }

    public double throttleFactor(double serverTps) {
        double safeTps = Math.max(0.0D, serverTps);
        if (safeTps <= TPS_CRITICAL_THRESHOLD) {
            return THROTTLE_FACTOR * THROTTLE_FACTOR;
        }
        if (safeTps <= TPS_LOW_THRESHOLD) {
            return THROTTLE_FACTOR;
        }
        return 1.0D;
    }

    public int adjustedScanInterval(int baseInterval, double serverTps) {
        int safeBaseInterval = Math.max(1, baseInterval);
        double factor = throttleFactor(serverTps);
        return factor >= 1.0D ? safeBaseInterval : Math.max(safeBaseInterval, (int) Math.round(safeBaseInterval / factor));
    }

    public boolean shouldThrottle(double serverTps, double tickCostMs, int activeGroups) {
        return throttleFactor(serverTps) < 1.0D || shouldSkipLowPriorityGroup(tickCostMs, activeGroups);
    }
}
