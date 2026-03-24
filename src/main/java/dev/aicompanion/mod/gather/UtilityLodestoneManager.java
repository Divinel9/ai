package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityLodestoneManager {
    String emitCode(String waypoint, BlockPos pos) {
        return "utility:lodestone:waypoint=" + GatherStringSupport.normalize(waypoint, "home")
            + ":pos=" + GatherStringSupport.pos(pos);
    }
}
