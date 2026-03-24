package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.util.math.BlockPos;

final class FarmingFieldManager {
    static final int MAX_MANAGED_FIELDS = 10;
    static final int MAX_FIELDS = 20;
    static final long FIELD_STATUS_CHECK_INTERVAL = 400L;
    static final long FIELD_ABANDONMENT_TICKS = 72000L;

    record ManagedField(FarmingTaskController.FieldBounds bounds, String cropType, long lastHarvestTick, String status) {
        ManagedField(FarmingTaskController.FieldBounds bounds, String cropType, long lastHarvestTick) {
            this(bounds, cropType, lastHarvestTick, "active");
        }
    }

    private final List<ManagedField> fields = new ArrayList<>();

    void registerField(FarmingTaskController.FieldBounds bounds, String cropType) {
        if (bounds == null || bounds.area() <= 0) {
            return;
        }
        ManagedField updated = new ManagedField(bounds, cropType == null ? "" : cropType, 0L, "active");
        this.fields.removeIf(field -> field.bounds().min().equals(bounds.min()) && field.bounds().max().equals(bounds.max()));
        this.fields.add(updated);
        while (this.fields.size() > MAX_FIELDS) {
            this.fields.remove(0);
        }
    }

    void markHarvest(FarmingTaskController.FieldBounds bounds, long gameTick) {
        if (bounds == null) {
            return;
        }
        for (int i = 0; i < this.fields.size(); i++) {
            ManagedField field = this.fields.get(i);
            if (field.bounds().min().equals(bounds.min()) && field.bounds().max().equals(bounds.max())) {
                this.fields.set(i, new ManagedField(field.bounds(), field.cropType(), Math.max(0L, gameTick), field.status()));
                return;
            }
        }
    }

    void updateStatus(FarmingTaskController.FieldBounds bounds, String status) {
        if (bounds == null) {
            return;
        }
        for (int i = 0; i < this.fields.size(); i++) {
            ManagedField field = this.fields.get(i);
            if (field.bounds().min().equals(bounds.min()) && field.bounds().max().equals(bounds.max())) {
                this.fields.set(i, new ManagedField(field.bounds(), field.cropType(), field.lastHarvestTick(), normalizeStatus(status)));
                return;
            }
        }
    }

    Optional<FarmingTaskController.FieldBounds> getNextHarvestField() {
        return this.fields.stream()
            .filter(field -> field.lastHarvestTick() >= 0L)
            .min(Comparator.comparingLong(ManagedField::lastHarvestTick))
            .map(ManagedField::bounds);
    }

    Optional<FarmingTaskController.FieldBounds> findNearestField(BlockPos origin) {
        if (origin == null) {
            return Optional.empty();
        }
        return this.fields.stream()
            .min(Comparator.comparingDouble(field -> field.bounds().min().getSquaredDistance(origin)))
            .map(ManagedField::bounds);
    }

    java.util.Map<String, Integer> cropCounts() {
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (ManagedField field : this.fields) {
            counts.merge(field.cropType(), 1, Integer::sum);
        }
        return java.util.Map.copyOf(counts);
    }

    List<ManagedField> getManagedFields() {
        return List.copyOf(this.fields);
    }

    int pruneFields(Predicate<ManagedField> invalidField) {
        if (invalidField == null || this.fields.isEmpty()) {
            return 0;
        }
        int before = this.fields.size();
        this.fields.removeIf(invalidField);
        return Math.max(0, before - this.fields.size());
    }

    private String normalizeStatus(String status) {
        return status == null || status.isBlank() ? "active" : status.toLowerCase(java.util.Locale.ROOT);
    }
}
