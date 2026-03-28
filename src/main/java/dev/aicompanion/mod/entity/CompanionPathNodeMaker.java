package dev.aicompanion.mod.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.ai.pathing.LandPathNodeMaker;
import net.minecraft.entity.ai.pathing.PathContext;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.mob.MobEntity;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Custom path node maker that treats doors, fence gates, ladders, vines,
 * and water as traversable instead of blocked. Assigns appropriate costs
 * and penalties for hazards.
 */
public final class CompanionPathNodeMaker extends LandPathNodeMaker {

    @Override
    public PathNodeType getDefaultNodeType(PathContext context, int x, int y, int z) {
        PathNodeType baseType = super.getDefaultNodeType(context, x, y, z);

        BlockState state = context.getBlockState(new net.minecraft.util.math.BlockPos(x, y, z));

        // Doors: treat as walkable (companion can open them)
        if (baseType == PathNodeType.DOOR_WOOD_CLOSED) {
            return PathNodeType.DOOR_OPEN;
        }

        // Fence gates: treat closed fence gates as walkable
        if (state.getBlock() instanceof FenceGateBlock) {
            return PathNodeType.DOOR_OPEN;
        }

        // Trapdoors: treat as walkable when open
        if (state.getBlock() instanceof TrapdoorBlock) {
            try {
                if (state.get(TrapdoorBlock.OPEN)) {
                    return PathNodeType.WALKABLE;
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[CompanionPathNodeMaker] Swallowed exception", ignored); // Property not available, use base type
            }
            // Closed trapdoors — treat as walkable (companion can open)
            return PathNodeType.DOOR_OPEN;
        }

        // Ladders and vines: walkable (handled as climbable during movement)
        if (state.getBlock() instanceof LadderBlock
                || state.isOf(Blocks.VINE)) {
            return PathNodeType.WALKABLE;
        }

        // Water: swimmable, not dangerous
        if (baseType == PathNodeType.WATER) {
            return PathNodeType.WATER;
        }

        return baseType;
    }

    @Override
    public PathNodeType getNodeType(PathContext context, int x, int y, int z, MobEntity mob) {
        PathNodeType baseType = super.getNodeType(context, x, y, z, mob);

        BlockState state = context.getBlockState(new net.minecraft.util.math.BlockPos(x, y, z));

        // Same overrides as getDefaultNodeType for consistency
        if (baseType == PathNodeType.DOOR_WOOD_CLOSED) {
            return PathNodeType.DOOR_OPEN;
        }

        if (state.getBlock() instanceof FenceGateBlock) {
            return PathNodeType.DOOR_OPEN;
        }

        if (state.getBlock() instanceof TrapdoorBlock) {
            return PathNodeType.DOOR_OPEN;
        }

        if (state.getBlock() instanceof LadderBlock
                || state.isOf(Blocks.VINE)) {
            return PathNodeType.WALKABLE;
        }

        return baseType;
    }
}
