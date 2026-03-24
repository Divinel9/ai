package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class UtilityItemFramePlacer {
    private final UtilityItemFrameOrganizer utilityItemFrameOrganizer = new UtilityItemFrameOrganizer();

    String emitCode(List<String> items, List<BlockPos> framePositions) {
        return this.utilityItemFrameOrganizer.organizeFrames(items, framePositions);
    }
}
