package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingFieldExpansionPlanner {
    static final int EXPANSION_MAX_SIZE = 256;

    record ExpansionPlan(String direction, int blocks, boolean feasible) {}

    ExpansionPlan planExpansion(BlockPos currentField, int currentSize, ServerWorld world) {
        if (currentField == null || world == null) {
            return new ExpansionPlan("none", 0, false);
        }
        return planExpansion(currentSize, isOpen(world, currentField.east()), isOpen(world, currentField.west()), isOpen(world, currentField.south()), isOpen(world, currentField.north()));
    }

    ExpansionPlan planExpansion(int currentSize, boolean eastOpen, boolean westOpen, boolean southOpen, boolean northOpen) {
        int remaining = Math.max(0, EXPANSION_MAX_SIZE - Math.max(0, currentSize));
        int blocks = Math.min(16, remaining);
        if (blocks <= 0) {
            return new ExpansionPlan("none", 0, false);
        }
        if (eastOpen) {
            return new ExpansionPlan("east", blocks, true);
        }
        if (southOpen) {
            return new ExpansionPlan("south", blocks, true);
        }
        if (westOpen) {
            return new ExpansionPlan("west", blocks, true);
        }
        if (northOpen) {
            return new ExpansionPlan("north", blocks, true);
        }
        return new ExpansionPlan("none", 0, false);
    }

    String emitCode(ExpansionPlan plan) {
        ExpansionPlan normalized = plan == null ? new ExpansionPlan("none", 0, false) : plan;
        return "farm:expand:direction=" + normalize(normalized.direction()) + ":blocks=" + Math.max(0, normalized.blocks()) + ":feasible=" + normalized.feasible();
    }

    private boolean isOpen(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos).isAir() || world.getBlockState(pos).isOf(Blocks.GRASS_BLOCK) || world.getBlockState(pos).isOf(Blocks.DIRT);
    }

    private String normalize(String direction) {
        return direction == null || direction.isBlank() ? "none" : direction.toLowerCase(Locale.ROOT);
    }
}
