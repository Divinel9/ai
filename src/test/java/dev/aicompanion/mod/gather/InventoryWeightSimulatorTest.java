package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class InventoryWeightSimulatorTest {

    @Test
    void testWeightCalculation() {
        InventoryWeightSimulator simulator = new InventoryWeightSimulator();

        float weight = simulator.calculateWeight(List.of(
            new ItemStack(Items.COBBLESTONE, 10),
            new ItemStack(Items.IRON_INGOT, 4),
            new ItemStack(Items.BREAD, 2),
            new ItemStack(Items.IRON_PICKAXE, 1)
        ));

        assertEquals(14.6F, weight, 1.0E-4F);
    }

    @Test
    void testSpeedPenalty() {
        InventoryWeightSimulator simulator = new InventoryWeightSimulator();

        assertEquals(0.0F, simulator.getSpeedPenalty(69.0F, InventoryWeightSimulator.MAX_WEIGHT), 1.0E-6F);
        assertEquals(0.2F, simulator.getSpeedPenalty(90.0F, InventoryWeightSimulator.MAX_WEIGHT), 1.0E-4F);
        assertEquals(InventoryWeightSimulator.MAX_SPEED_PENALTY, simulator.getSpeedPenalty(140.0F, InventoryWeightSimulator.MAX_WEIGHT), 1.0E-6F);
    }
}
