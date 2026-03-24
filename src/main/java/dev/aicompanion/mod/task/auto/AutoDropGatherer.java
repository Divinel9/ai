package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class AutoDropGatherer {
    public static final int DROP_GATHER_RADIUS = 8;

    public List<ItemEntity> findNearbyDrops(CompanionEntity companion, int radius) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld world)) {
            return List.of();
        }
        BlockPos center = companion.getBlockPos();
        int safeRadius = Math.max(1, radius);
        Box box = new Box(center).expand(safeRadius);
        return world.getEntitiesByClass(ItemEntity.class, box, ItemEntity::isAlive).stream()
            .filter(item -> item.getStack() != null && !item.getStack().isEmpty())
            .sorted(Comparator.comparingDouble(item -> item.getBlockPos().getSquaredDistance(center)))
            .toList();
    }
}
