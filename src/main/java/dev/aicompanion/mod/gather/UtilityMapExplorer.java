package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityMapExplorer {
    private final UtilityMapManager utilityMapManager = new UtilityMapManager();

    String emitCode(int mapId, BlockPos explorationPos) {
        this.utilityMapManager.trackExploration(explorationPos, mapId);
        return this.utilityMapManager.emitExplorationCode(mapId);
    }
}
