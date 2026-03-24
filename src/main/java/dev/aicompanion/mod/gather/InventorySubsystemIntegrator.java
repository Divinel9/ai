package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.inventory.DuplicateToolCleaner;
import dev.aicompanion.mod.gather.inventory.LoadoutManager;
import dev.aicompanion.mod.gather.inventory.WeightPrioritizer;
import java.util.List;

final class InventorySubsystemIntegrator extends AbstractSubsystemIntegrator {
    private static final int CYCLE_COUNT = 10;

    private final DuplicateToolCleaner duplicateToolCleaner = new DuplicateToolCleaner();
    private final LoadoutManager loadoutManager = new LoadoutManager();
    private final WeightPrioritizer weightPrioritizer = new WeightPrioritizer();
    private final InventoryWeightSimulator inventoryWeightSimulator = new InventoryWeightSimulator();

    private final List<IntegrationSlot> slots = List.of(
        slot(0, this.duplicateToolCleaner, CYCLE_COUNT),
        slot(1, this.loadoutManager, CYCLE_COUNT),
        slot(2, this.weightPrioritizer, CYCLE_COUNT),
        slot(3, this.inventoryWeightSimulator, CYCLE_COUNT)
    );

    void tick(CompanionEntity companion, long currentTick) {
        tickSlots(this.slots, companion, currentTick, CYCLE_COUNT);
    }
}
