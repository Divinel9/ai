package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityBoatController {
    private final UtilityBoatNavigation utilityBoatNavigation = new UtilityBoatNavigation();

    String emitCode(BlockPos start, BlockPos end) {
        return this.utilityBoatNavigation.planBoatRoute(start, end, null);
    }
}
