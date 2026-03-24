package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilitySpawnPointSetter {
    String emitCode(BlockPos bedPos, boolean valid) {
        return "utility:spawn_point:pos=" + GatherStringSupport.pos(bedPos)
            + ":valid=" + valid;
    }
}
