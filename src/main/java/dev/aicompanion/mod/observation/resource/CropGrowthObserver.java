package dev.aicompanion.mod.observation.resource;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class CropGrowthObserver {
    public static final int CROP_OBSERVE_RADIUS = 16;

    public List<CropStatus> observeCrops(ServerWorld world, BlockPos farmCenter, int radius) {
        if (world == null || farmCenter == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<CropStatus> crops = new ArrayList<>();
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                BlockPos pos = farmCenter.add(dx, 0, dz);
                BlockState state = world.getBlockState(pos);
                createStatus(state, pos).ifPresent(crops::add);
            }
        }
        return List.copyOf(crops);
    }

    static java.util.Optional<CropStatus> createStatus(BlockState state, BlockPos pos) {
        if (state == null || pos == null) {
            return java.util.Optional.empty();
        }
        if (state.getBlock() instanceof CropBlock cropBlock) {
            int age = cropBlock.getAge(state);
            return java.util.Optional.of(new CropStatus(pos, cropBlock.getTranslationKey(), age, cropBlock.getMaxAge(), age >= cropBlock.getMaxAge()));
        }
        if (state.getBlock() instanceof NetherWartBlock) {
            int age = state.get(NetherWartBlock.AGE);
            return java.util.Optional.of(new CropStatus(pos, "nether_wart", age, 3, age >= 3));
        }
        return java.util.Optional.empty();
    }

    public record CropStatus(BlockPos pos, String cropType, int age, int maxAge, boolean mature) {
        public CropStatus {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            cropType = cropType == null || cropType.isBlank() ? "unknown_crop" : cropType;
            age = Math.max(0, age);
            maxAge = Math.max(age, maxAge);
        }
    }
}
