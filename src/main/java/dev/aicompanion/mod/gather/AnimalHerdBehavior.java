package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class AnimalHerdBehavior {
    static final int HERD_COHESION_RADIUS = 8;

    List<BlockPos> simulateHerdMovement(List<BlockPos> animalPositions, BlockPos leader) {
        List<BlockPos> result = new ArrayList<>();
        if (animalPositions == null || animalPositions.isEmpty()) {
            return result;
        }
        BlockPos anchor = leader == null ? animalPositions.getFirst() : leader;
        for (BlockPos pos : animalPositions) {
            if (pos == null) {
                continue;
            }
            int x = clampTowards(pos.getX(), anchor.getX(), HERD_COHESION_RADIUS);
            int y = clampTowards(pos.getY(), anchor.getY(), HERD_COHESION_RADIUS);
            int z = clampTowards(pos.getZ(), anchor.getZ(), HERD_COHESION_RADIUS);
            result.add(new BlockPos(x, y, z));
        }
        return result;
    }

    String emitCode(int members, BlockPos leader) {
        BlockPos anchor = leader == null ? BlockPos.ORIGIN : leader;
        return "animal:herd:members=" + Math.max(0, members)
            + ":leader=" + anchor.getX() + "," + anchor.getY() + "," + anchor.getZ();
    }

    private int clampTowards(int current, int target, int radius) {
        int delta = current - target;
        if (Math.abs(delta) <= radius) {
            return current;
        }
        return target + (delta > 0 ? radius : -radius);
    }
}
