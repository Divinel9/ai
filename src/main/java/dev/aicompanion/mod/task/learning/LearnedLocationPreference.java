package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class LearnedLocationPreference {
    private final Map<String, BlockPos> preferences = new HashMap<>();

    public void record(String taskType, BlockPos pos) {
        if (taskType != null && !taskType.isBlank() && pos != null) {
            this.preferences.put(taskType, pos.toImmutable());
        }
    }

    public Optional<BlockPos> getPreferredLocation(String taskType) {
        return Optional.ofNullable(this.preferences.get(taskType)).map(BlockPos::toImmutable);
    }
}
