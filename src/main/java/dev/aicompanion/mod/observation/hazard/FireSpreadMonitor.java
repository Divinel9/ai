package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class FireSpreadMonitor {
    public static final int FIRE_SPREAD_CHECK_INTERVAL = 20;

    public List<BlockPos> predictSpread(ServerWorld world, BlockPos firePos, int ticks) {
        if (world == null || firePos == null) {
            return List.of();
        }
        int spreadSteps = Math.max(1, ticks / FIRE_SPREAD_CHECK_INTERVAL);
        List<BlockPos> spread = new ArrayList<>();
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos target = firePos.offset(direction, spreadSteps);
            if (canSpreadTo(world.getBlockState(firePos), world.getBlockState(target))) {
                spread.add(target.toImmutable());
            }
        }
        return List.copyOf(spread);
    }

    public int countFlammableNeighbors(ServerWorld world, BlockPos firePos) {
        if (world == null || firePos == null) {
            return 0;
        }
        int count = 0;
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (canSpreadTo(world.getBlockState(firePos), world.getBlockState(firePos.offset(direction)))) {
                count++;
            }
        }
        return count;
    }

    public String summarize(ServerWorld world, BlockPos firePos, int ticks) {
        List<BlockPos> predicted = predictSpread(world, firePos, ticks);
        return "observation:fire_spread:targets=" + predicted.size()
            + ":flammable_neighbors=" + countFlammableNeighbors(world, firePos);
    }

    static boolean canSpreadTo(BlockState fireState, BlockState targetState) {
        if (fireState == null || targetState == null || !fireState.isOf(Blocks.FIRE)) {
            return false;
        }
        return targetState.isOf(Blocks.OAK_PLANKS)
            || targetState.isOf(Blocks.SPRUCE_PLANKS)
            || targetState.isOf(Blocks.BIRCH_PLANKS)
            || targetState.isOf(Blocks.JUNGLE_PLANKS)
            || targetState.isOf(Blocks.ACACIA_PLANKS)
            || targetState.isOf(Blocks.DARK_OAK_PLANKS)
            || targetState.isOf(Blocks.MANGROVE_PLANKS)
            || targetState.isOf(Blocks.CHERRY_PLANKS)
            || targetState.isOf(Blocks.OAK_LOG)
            || targetState.isOf(Blocks.SPRUCE_LOG);
    }
}
