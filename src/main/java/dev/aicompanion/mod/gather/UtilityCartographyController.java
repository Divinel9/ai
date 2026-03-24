package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityCartographyController {
    private final UtilityCartographyManager utilityCartographyManager = new UtilityCartographyManager();

    String emitCode(BlockPos center, int zoom) {
        return this.utilityCartographyManager.emitCode(this.utilityCartographyManager.planMapCreation(center, zoom));
    }
}
