package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class EnvironmentRiskTracker {
    static final int MEDIUM_THRESHOLD = 5;
    static final int HIGH_THRESHOLD = 15;
    private final Map<String, List<String>> dangerEvents = new HashMap<>();
    private final Map<Long, Float> positionRisk = new HashMap<>();

    public void recordDanger(String environment, String dangerType) {
        if (environment == null || environment.isBlank() || dangerType == null || dangerType.isBlank()) {
            return;
        }
        this.dangerEvents.computeIfAbsent(environment, ignored -> new ArrayList<>()).add(dangerType);
    }

    public String getRiskLevel(String environment) {
        int count = this.dangerEvents.getOrDefault(environment, List.of()).size();
        if (count >= HIGH_THRESHOLD) {
            return "HIGH";
        }
        if (count >= MEDIUM_THRESHOLD) {
            return "MEDIUM";
        }
        return "LOW";
    }

    public Set<String> environments() {
        return Set.copyOf(this.dangerEvents.keySet());
    }

    public void recordRisk(BlockPos pos, float risk) {
        if (pos == null) {
            return;
        }
        this.positionRisk.put(pos.asLong(), Math.max(0.0F, Math.min(1.0F, risk)));
    }

    public float getRisk(BlockPos pos) {
        if (pos == null) {
            return 0.0F;
        }
        return this.positionRisk.getOrDefault(pos.asLong(), 0.0F);
    }
}
