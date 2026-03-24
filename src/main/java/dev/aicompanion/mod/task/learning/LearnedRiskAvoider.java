package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class LearnedRiskAvoider {
    public boolean shouldAvoid(BlockPos pos, String taskType, EnvironmentRiskTracker tracker) {
        return tracker != null && tracker.getRisk(pos) >= 0.7D;
    }

    private final Map<String, int[]> riskStats = new HashMap<>();

    public void recordRisk(String situation, boolean wasDamaged) {
        if (situation == null || situation.isBlank()) {
            return;
        }
        int[] stats = this.riskStats.computeIfAbsent(situation, ignored -> new int[2]);
        stats[0]++;
        if (wasDamaged) {
            stats[1]++;
        }
    }

    public double getRiskLevel(String situation) {
        int[] stats = this.riskStats.get(situation);
        if (stats == null || stats[0] <= 0) {
            return 0.0D;
        }
        return stats[1] / (double) stats[0];
    }

    public boolean shouldAvoid(String situation) {
        return getRiskLevel(situation) >= 0.7D;
    }
}
