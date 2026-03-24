package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;

public final class AutoToolRepairer {
    public static final float REPAIR_DURABILITY_THRESHOLD = 0.1f;

    public Optional<RepairAction> planRepair(CompanionEntity companion) {
        if (companion == null || companion.getInventoryController() == null) {
            return Optional.empty();
        }
        boolean hasPickaxe = companion.getInventoryController().countMatchingTarget("pickaxe") > 0;
        boolean hasAnvil = companion.getInventoryController().countMatchingTarget("anvil") > 0;
        int repairMaterial = companion.getInventoryController().countMatchingTarget("ingot");
        if (!hasPickaxe || !hasAnvil || repairMaterial <= 0) {
            return Optional.empty();
        }
        return Optional.of(new RepairAction("pickaxe", "anvil", repairMaterial));
    }

    public record RepairAction(String toolType, String stationType, int materialCount) {
        public RepairAction {
            toolType = toolType == null ? "" : toolType;
            stationType = stationType == null ? "" : stationType;
            materialCount = Math.max(0, materialCount);
        }
    }
}
