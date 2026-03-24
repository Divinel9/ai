package dev.aicompanion.mod.action;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.storage.CraftingController;
import dev.aicompanion.mod.storage.PortalController;
import dev.aicompanion.mod.storage.StorageController;
import org.junit.jupiter.api.Test;

final class ActionRegistryPhase7ParamsTest {
    @Test
    void normalizesStorageTargetsForContainerActions() {
        assertEquals("iron_ingot", StorageController.normalizeStoredItemTarget("철 상자에 넣어줘"));
    }

    @Test
    void normalizesCraftTargetsForCraftAction() {
        assertEquals("pickaxe", CraftingController.normalizeCraftTarget("곡괭이 만들어줘"));
    }

    @Test
    void infersPortalFindSubaction() {
        assertEquals("find", PortalController.inferPortalSubaction("포탈 찾아줘"));
    }
}
