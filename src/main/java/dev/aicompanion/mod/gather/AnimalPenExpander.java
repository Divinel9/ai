package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class AnimalPenExpander {
    static final int BLOCKS_PER_ANIMAL = 4;
    static final int EXPANSION_BLOCKS_PER_ANIMAL = 6;
    private static final String[] DIRECTIONS = {"north", "east", "south", "west"};

    record ExpansionPlan(String direction, int blocks) {}

    ExpansionPlan planExpansion(int animalCount, int currentArea) {
        int requiredArea = Math.max(AnimalTaskController.MIN_KEEP * BLOCKS_PER_ANIMAL, animalCount * BLOCKS_PER_ANIMAL);
        int shortfall = Math.max(0, requiredArea - Math.max(0, currentArea));
        if (shortfall == 0) {
            return new ExpansionPlan("none", 0);
        }
        return new ExpansionPlan(DIRECTIONS[Math.floorMod(animalCount, DIRECTIONS.length)], shortfall);
    }

    ExpansionPlan planGrazingExpansion(BlockPos currentPen, int additionalAnimals, net.minecraft.server.world.ServerWorld world) {
        int blocks = Math.max(0, additionalAnimals) * EXPANSION_BLOCKS_PER_ANIMAL;
        if (blocks == 0) {
            return new ExpansionPlan("none", 0);
        }
        String direction = currentPen == null ? "north" : DIRECTIONS[Math.floorMod(currentPen.getX() + currentPen.getZ(), DIRECTIONS.length)];
        return new ExpansionPlan(direction, blocks);
    }

    String emitCode(ExpansionPlan plan) {
        if (plan == null) {
            return "animal:pen_expand:direction=none:blocks=0";
        }
        return "animal:pen_expand:direction=" + plan.direction() + ":blocks=" + Math.max(0, plan.blocks());
    }
}
