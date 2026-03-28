package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Auto-build bridges when gaps are detected in the companion's path.
 * Uses cheapest available material (cobblestone, dirt).
 */
public final class PathfindingBridgeBuilder {
    private static final int MAX_BRIDGE_LENGTH = 8;
    private static final long BUILD_COOLDOWN_TICKS = 5L;

    private long lastBuildTick;
    private int bridgeBlocksPlaced;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastBuildTick < BUILD_COOLDOWN_TICKS) return 0;
            lastBuildTick = gameTime;

            if (detectGapAhead(companion)) {
                return attemptBridge(companion);
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public boolean detectGapAhead(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return false;
            Direction facing = companion.getHorizontalFacing();
            BlockPos ahead = companion.getBlockPos().offset(facing);
            BlockPos below = ahead.down();
            World world = companion.getWorld();
            return world.getBlockState(ahead).isAir() && world.getBlockState(below).isAir();
        } catch (Exception e) {
            return false;
        }
    }

    public int attemptBridge(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return -1;
            if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return -2;

            ItemStack material = findBridgeMaterial(companion);
            if (material == null || material.isEmpty()) return -3;

            Direction facing = companion.getHorizontalFacing();
            BlockPos placePos = companion.getBlockPos().offset(facing).down();
            if (!serverWorld.getBlockState(placePos).isAir()) return 0;

            BlockState placeState = materialToBlock(material);
            if (placeState == null) return -4;

            serverWorld.setBlockState(placePos, placeState);
            material.decrement(1);
            bridgeBlocksPlaced++;
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "bridge:placed:blocks=" + bridgeBlocksPlaced);
            return 1;
        } catch (Exception e) {
            return -99;
        }
    }

    public int getBridgeBlocksPlaced() {
        return bridgeBlocksPlaced;
    }

    public void resetCounter() {
        bridgeBlocksPlaced = 0;
    }

    private ItemStack findBridgeMaterial(CompanionEntity companion) {
        if (companion == null || companion.getCompanionInventory() == null) return null;
        for (int i = 0; i < companion.getCompanionInventory().size(); i++) {
            ItemStack stack = companion.getCompanionInventory().getStack(i);
            if (stack.isEmpty()) continue;
            if (stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.DIRT)
                || stack.isOf(Items.COBBLED_DEEPSLATE) || stack.isOf(Items.NETHERRACK)) {
                return stack;
            }
        }
        return null;
    }

    private BlockState materialToBlock(ItemStack stack) {
        if (stack.isOf(Items.COBBLESTONE)) return Blocks.COBBLESTONE.getDefaultState();
        if (stack.isOf(Items.DIRT)) return Blocks.DIRT.getDefaultState();
        if (stack.isOf(Items.COBBLED_DEEPSLATE)) return Blocks.COBBLED_DEEPSLATE.getDefaultState();
        if (stack.isOf(Items.NETHERRACK)) return Blocks.NETHERRACK.getDefaultState();
        return null;
    }
}
