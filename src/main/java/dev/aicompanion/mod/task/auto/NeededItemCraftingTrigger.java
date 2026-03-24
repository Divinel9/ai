package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import java.util.Optional;

public final class NeededItemCraftingTrigger {
    public static final int CRAFTING_CHECK_INTERVAL = 600;
    private static final int REQUIRED_ITEM_MIN = 4;

    public Optional<String> checkNeededCrafting(CompanionEntity companion, List<String> priorityItems) {
        if (companion == null || companion.getInventoryController() == null || priorityItems == null || priorityItems.isEmpty()) {
            return Optional.empty();
        }
        for (String item : priorityItems) {
            if (item == null || item.isBlank()) {
                continue;
            }
            if (companion.getInventoryController().countMatchingTarget(item) < REQUIRED_ITEM_MIN) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }
}
