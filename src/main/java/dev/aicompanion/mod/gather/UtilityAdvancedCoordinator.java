package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class UtilityAdvancedCoordinator {
    private final UtilityLightPlacer utilityLightPlacer = new UtilityLightPlacer();
    private final UtilitySignManager utilitySignManager = new UtilitySignManager();
    private final UtilityChestOrganizer utilityChestOrganizer = new UtilityChestOrganizer();
    private final UtilityHopperManager utilityHopperManager = new UtilityHopperManager();
    private final UtilityRespawnAnchorManager utilityRespawnAnchorManager = new UtilityRespawnAnchorManager();

    String lightCode(int lightLevel, int area, boolean waterproof) {
        int placed = this.utilityLightPlacer.torchesToPlace(lightLevel, Math.max(1, (int) Math.ceil(Math.sqrt(Math.max(1, area)))));
        return this.utilityLightPlacer.emitCode(placed, lightLevel, this.utilityLightPlacer.getLightType(true, waterproof));
    }

    String signCode(BlockPos pos, List<String> lines) {
        return this.utilitySignManager.planSignContent(pos, lines);
    }

    String chestCode(Map<String, Integer> items) {
        Map<String, Integer> plan = this.utilityChestOrganizer.organizeInventory(items);
        int moved = plan.values().stream().mapToInt(Integer::intValue).sum();
        return this.utilityChestOrganizer.emitCode(plan.size(), moved);
    }

    String hopperCode(int inputRate, int outputRate) {
        int throughput = this.utilityHopperManager.checkFlow(inputRate, outputRate);
        return this.utilityHopperManager.emitCode(throughput, this.utilityHopperManager.isJammed(inputRate, outputRate));
    }

    String anchorCode(int charge) {
        return this.utilityRespawnAnchorManager.planRecharge(charge);
    }
}
