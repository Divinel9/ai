package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class AutoReturnOnFull {
    public static final int INVENTORY_FULL_THRESHOLD = 2;

    public boolean shouldReturn(CompanionEntity companion) {
        return companion != null
            && companion.getInventoryController() != null
            && companion.getInventoryController().estimatedFreeCapacity() <= INVENTORY_FULL_THRESHOLD;
    }

    public Optional<BlockPos> findNearestStorage(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        return companion.getMemorySystem().findNearestPointOfInterest("container", companion.getBlockPos(), 32.0D)
            .map(dev.aicompanion.mod.memory.PointOfInterestMemory::position)
            .or(() -> companion.getMemorySystem().findNearestPointOfInterest("shelter", companion.getBlockPos(), 48.0D)
                .map(dev.aicompanion.mod.memory.PointOfInterestMemory::position));
    }
}
