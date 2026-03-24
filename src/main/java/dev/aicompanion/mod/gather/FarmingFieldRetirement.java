package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class FarmingFieldRetirement {
    static final double RETIREMENT_EFFICIENCY_THRESHOLD = 0.3D;

    private final Map<String, Double> efficiencyByField = new HashMap<>();

    void recordEfficiency(FarmingTaskController.FieldBounds field, double efficiency) {
        if (field == null) {
            return;
        }
        this.efficiencyByField.put(fieldKey(field), Math.max(0.0D, efficiency));
    }

    boolean shouldRetire(FarmingTaskController.FieldBounds field) {
        if (field == null || field.area() <= 0) {
            return false;
        }
        return this.efficiencyByField.getOrDefault(fieldKey(field), 1.0D) < RETIREMENT_EFFICIENCY_THRESHOLD;
    }

    String emitCode(FarmingTaskController.FieldBounds field) {
        FarmingTaskController.FieldBounds normalized = field == null
            ? new FarmingTaskController.FieldBounds(net.minecraft.util.math.BlockPos.ORIGIN, net.minecraft.util.math.BlockPos.ORIGIN, 0)
            : field;
        return "farm:retire:field="
            + normalized.min().getX() + "," + normalized.min().getZ()
            + "-" + normalized.max().getX() + "," + normalized.max().getZ();
    }

    private String fieldKey(FarmingTaskController.FieldBounds field) {
        return field.min().getX() + "," + field.min().getY() + "," + field.min().getZ()
            + "->"
            + field.max().getX() + "," + field.max().getY() + "," + field.max().getZ();
    }
}
