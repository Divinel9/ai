package dev.aicompanion.mod.task.auto;

import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class ItemCleanupScanner {
    public static final int CLEANUP_RADIUS = 16;

    public List<ItemEntity> scanDroppedItems(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        Box box = Box.of(center.toCenterPos(), radius * 2.0D, 4.0D, radius * 2.0D);
        return filterDroppedItems(world.getEntitiesByClass(ItemEntity.class, box, ItemEntity::isAlive));
    }

    List<ItemEntity> filterDroppedItems(List<ItemEntity> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        return items.stream()
            .filter(item -> item != null && item.isAlive() && !item.getStack().isEmpty())
            .toList();
    }
}
