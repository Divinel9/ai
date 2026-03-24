package dev.aicompanion.mod.task.auto;

import java.util.Comparator;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class AutoLivestockDefender {
    public static final int LIVESTOCK_DEFEND_RADIUS = 24;

    public Optional<LivingEntity> findThreateningMob(ServerWorld world, BlockPos penCenter, int radius) {
        if (world == null || penCenter == null) {
            return Optional.empty();
        }
        int safeRadius = Math.max(1, radius);
        return world.getEntitiesByClass(HostileEntity.class, new Box(penCenter).expand(safeRadius), HostileEntity::isAlive).stream()
            .min(Comparator.comparingDouble(hostile -> hostile.getBlockPos().getSquaredDistance(penCenter)))
            .map(entity -> (LivingEntity) entity);
    }
}
