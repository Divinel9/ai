package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class FarmingFieldPrioritizer {
    static final int PRIORITY_URGENT = 0;

    private final Map<String, Integer> urgencyByFieldId = new HashMap<>();
    private final Map<String, Double> valueByFieldId = new HashMap<>();

    List<FarmingTaskController.FieldBounds> prioritize(List<FarmingTaskController.FieldBounds> fields, BlockPos companionPos) {
        if (fields == null || fields.isEmpty()) {
            return List.of();
        }
        return fields.stream()
            .sorted(
                Comparator.comparingDouble((FarmingTaskController.FieldBounds field) -> priorityScore(field, companionPos))
                    .reversed()
            )
            .toList();
    }

    private double priorityScore(FarmingTaskController.FieldBounds field, BlockPos companionPos) {
        if (field == null) {
            return Double.NEGATIVE_INFINITY;
        }
        BlockPos center = new BlockPos(
            (field.min().getX() + field.max().getX()) / 2,
            field.min().getY(),
            (field.min().getZ() + field.max().getZ()) / 2
        );
        double distancePenalty = companionPos == null ? 0.0D : center.getSquaredDistance(companionPos) / 64.0D;
        return field.area() * 2.0D - distancePenalty;
    }

    void registerFieldPriority(String fieldId, int urgency, double value) {
        if (fieldId == null || fieldId.isBlank()) {
            return;
        }
        String normalized = fieldId.toLowerCase(java.util.Locale.ROOT);
        urgencyByFieldId.put(normalized, Math.max(PRIORITY_URGENT, urgency));
        valueByFieldId.put(normalized, Math.max(0.0D, value));
    }

    List<String> rankFields(List<String> fieldIds) {
        if (fieldIds == null || fieldIds.isEmpty()) {
            return List.of();
        }
        return fieldIds.stream()
            .filter(java.util.Objects::nonNull)
            .map(fieldId -> fieldId.toLowerCase(java.util.Locale.ROOT))
            .sorted(
                Comparator.<String>comparingInt(fieldId -> urgencyByFieldId.getOrDefault(fieldId, 1))
                    .thenComparing(Comparator.<String>comparingDouble(fieldId -> valueByFieldId.getOrDefault(fieldId, 0.0D)).reversed())
                    .thenComparing(Comparator.naturalOrder())
            )
            .toList();
    }
}
