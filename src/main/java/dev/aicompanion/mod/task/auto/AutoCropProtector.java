package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class AutoCropProtector {
    public static final int CROP_PROTECT_RADIUS = 16;

    public List<BlockPos> findThreatenedCrops(ServerWorld world, BlockPos farmCenter, int radius) {
        if (world == null || farmCenter == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<HostileEntity> hostiles = world.getEntitiesByClass(
            HostileEntity.class,
            new Box(farmCenter).expand(safeRadius),
            HostileEntity::isAlive
        );
        List<BlockPos> threatened = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos cropPos = farmCenter.add(x, 1, z);
                BlockState state = world.getBlockState(cropPos);
                String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
                if (!isCrop(blockId)) {
                    continue;
                }
                boolean nearHostile = hostiles.stream().anyMatch(hostile -> hostile.getBlockPos().isWithinDistance(cropPos, 3.5D));
                boolean unsupported = !world.getBlockState(cropPos.down()).isSolidBlock(world, cropPos.down());
                if (nearHostile || unsupported) {
                    threatened.add(cropPos.toImmutable());
                }
            }
        }
        return List.copyOf(threatened);
    }

    private static boolean isCrop(String blockId) {
        return blockId.contains("wheat") || blockId.contains("carrots") || blockId.contains("potatoes") || blockId.contains("beetroots");
    }
}
