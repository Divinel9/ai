package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class NavigationEfficiencyLearner {
    public static final float NAV_ACCURACY_TARGET = 0.8f;
    private final List<Float> accuracies = new ArrayList<>();

    public void recordNavigation(BlockPos from, BlockPos to, int actualTicks, int estimatedTicks) {
        if (from == null || to == null) {
            return;
        }
        int safeActualTicks = Math.max(1, actualTicks);
        int safeEstimatedTicks = Math.max(1, estimatedTicks);
        float accuracy = Math.min(1.0f, safeEstimatedTicks / (float) safeActualTicks);
        this.accuracies.add(Math.max(0.0f, accuracy));
    }

    public float getNavigationAccuracy() {
        if (this.accuracies.isEmpty()) {
            return 0.0f;
        }
        float total = 0.0f;
        for (Float accuracy : this.accuracies) {
            total += accuracy == null ? 0.0f : accuracy;
        }
        return total / this.accuracies.size();
    }
}
