package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class AnimalDefenseFormation {
    static final int DEFENSE_FORMATION_RADIUS = 5;

    List<BlockPos> formDefensivePosition(List<BlockPos> animalPositions, BlockPos threatPos) {
        List<BlockPos> result = new ArrayList<>();
        if (animalPositions == null || animalPositions.isEmpty()) {
            return result;
        }
        BlockPos threat = threatPos == null ? BlockPos.ORIGIN : threatPos;
        for (BlockPos pos : animalPositions) {
            if (pos == null) {
                continue;
            }
            int dx = Integer.compare(pos.getX(), threat.getX()) * DEFENSE_FORMATION_RADIUS;
            int dz = Integer.compare(pos.getZ(), threat.getZ()) * DEFENSE_FORMATION_RADIUS;
            result.add(new BlockPos(threat.getX() + dx, pos.getY(), threat.getZ() + dz));
        }
        return result;
    }

    String emitCode(int count, BlockPos threatPos) {
        BlockPos threat = threatPos == null ? BlockPos.ORIGIN : threatPos;
        return "animal:defense:count=" + Math.max(0, count)
            + ":threat=" + threat.getX() + "," + threat.getY() + "," + threat.getZ();
    }
}
