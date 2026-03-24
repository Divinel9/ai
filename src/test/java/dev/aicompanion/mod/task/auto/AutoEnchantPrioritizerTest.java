package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoEnchantPrioritizerTest {
    @Test
    void testPickaxeEnchantPrioritized() {
        InventoryController inventory = Mockito.mock(InventoryController.class);
        Mockito.when(inventory.countMatchingTarget("pickaxe")).thenReturn(1);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getInventoryController()).thenReturn(inventory);

        AutoEnchantPrioritizer.EnchantPlan plan = new AutoEnchantPrioritizer().prioritizeEnchant(companion, 20).orElseThrow();

        assertEquals("pickaxe", plan.itemType());
        assertEquals("efficiency", plan.enchantment());
    }
}
