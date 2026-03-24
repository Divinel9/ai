package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityRecoveryCompassTracker {
    String emitCode(BlockPos deathPos, boolean loaded) {
        return "utility:recovery_compass:pos=" + GatherStringSupport.pos(deathPos)
            + ":loaded=" + loaded;
    }
}
