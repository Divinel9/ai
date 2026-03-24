package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.RedstoneWireBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Set;

/**
 * Prevents companion from griefing behavior.
 * Protects player builds, chests, and redstone wiring from destruction.
 */
public final class SafetyAntiGriefSystem {

    private static final Set<Block> REDSTONE_BLOCKS = Set.of(
        Blocks.REDSTONE_WIRE, Blocks.REPEATER, Blocks.COMPARATOR,
        Blocks.REDSTONE_TORCH, Blocks.REDSTONE_BLOCK,
        Blocks.PISTON, Blocks.STICKY_PISTON, Blocks.OBSERVER,
        Blocks.HOPPER, Blocks.DROPPER, Blocks.DISPENSER,
        Blocks.DAYLIGHT_DETECTOR, Blocks.LEVER, Blocks.TRIPWIRE_HOOK
    );

    private static final Set<Block> CONTAINER_BLOCKS = Set.of(
        Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BARREL,
        Blocks.SHULKER_BOX, Blocks.ENDER_CHEST
    );

    private static final Set<Block> STRUCTURAL_BLOCKS = Set.of(
        Blocks.IRON_DOOR, Blocks.OAK_DOOR, Blocks.SPRUCE_DOOR,
        Blocks.BIRCH_DOOR, Blocks.DARK_OAK_DOOR,
        Blocks.IRON_TRAPDOOR, Blocks.GLASS, Blocks.GLASS_PANE,
        Blocks.LADDER, Blocks.TORCH, Blocks.LANTERN
    );

    private final Set<BlockPos> playerPlacedBlocks = new HashSet<>();
    private int griefPreventedCount;

    /**
     * Check if destroying a block would be griefing.
     *
     * @return 0 if safe, 1 if redstone, 2 if container, 3 if player-placed, 4 if structural
     */
    public int validateDestruction(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        try {
            BlockState state = world.getBlockState(pos);
            Block block = state.getBlock();

            if (REDSTONE_BLOCKS.contains(block)) {
                this.griefPreventedCount++;
                AiCompanionMod.LOGGER.debug("SafetyAntiGriefSystem: prevented redstone destruction at {}", pos);
                return 1;
            }
            if (CONTAINER_BLOCKS.contains(block)) {
                this.griefPreventedCount++;
                return 2;
            }
            if (this.playerPlacedBlocks.contains(pos)) {
                this.griefPreventedCount++;
                return 3;
            }
            if (STRUCTURAL_BLOCKS.contains(block)) {
                this.griefPreventedCount++;
                return 4;
            }
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyAntiGriefSystem: validation failed at {}", pos, e);
            return 0;
        }
    }

    /**
     * Check if emptying a container is allowed.
     *
     * @return 0 if allowed, 1 if protected container
     */
    public int validateContainerAccess(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        try {
            Block block = world.getBlockState(pos).getBlock();
            if (CONTAINER_BLOCKS.contains(block)) {
                this.griefPreventedCount++;
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Register a block as player-placed for protection.
     */
    public void markPlayerPlaced(BlockPos pos) {
        if (pos != null) {
            this.playerPlacedBlocks.add(pos);
        }
    }

    /**
     * Remove a block from the player-placed registry.
     */
    public void unmarkPlayerPlaced(BlockPos pos) {
        if (pos != null) {
            this.playerPlacedBlocks.remove(pos);
        }
    }

    /**
     * Check if a block is known to be player-placed.
     */
    public boolean isPlayerPlaced(BlockPos pos) {
        return pos != null && this.playerPlacedBlocks.contains(pos);
    }

    /**
     * Clean up tracked positions that are too far away.
     */
    public void cleanupDistant(BlockPos center, int maxDistance) {
        if (center == null) {
            return;
        }
        int maxDistSq = maxDistance * maxDistance;
        this.playerPlacedBlocks.removeIf(pos ->
            pos.getSquaredDistance(center) > maxDistSq
        );
    }

    public int griefPreventedCount() {
        return this.griefPreventedCount;
    }

    public int trackedPlayerBlocks() {
        return this.playerPlacedBlocks.size();
    }
}
