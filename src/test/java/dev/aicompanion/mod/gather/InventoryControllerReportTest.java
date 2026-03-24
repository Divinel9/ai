package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class InventoryControllerReportTest {

    @Test
    void testInventoryReport() {
        String report = InventoryController.generateInventoryReport(List.of(
            new ItemStack(Items.DIAMOND, 3),
            new ItemStack(Items.BREAD, 2)
        ));

        assertTrue(report.startsWith(InventoryController.REPORT_LOW_FOOD_CODE));
        assertTrue(report.contains("slots_free=34"));
        assertTrue(report.contains("valuables=1"));
        assertTrue(report.contains("food=2"));
    }

    @Test
    void reportsFullInventory() {
        List<ItemStack> fullInventory = java.util.stream.IntStream.range(0, 36)
            .mapToObj(index -> new ItemStack(Items.COBBLESTONE, 1))
            .toList();

        assertEquals(
            InventoryController.REPORT_FULL_CODE + ":slots_free=0:valuables=0:food=0",
            InventoryController.generateInventoryReport(fullInventory)
        );
    }
}
