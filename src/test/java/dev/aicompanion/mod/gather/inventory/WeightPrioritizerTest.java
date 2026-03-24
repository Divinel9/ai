package dev.aicompanion.mod.gather.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;

final class WeightPrioritizerTest {
    @Test
    void prioritizesHighValuePerStackItem() {
        List<ItemStack> prioritized = WeightPrioritizer.prioritizeByWeight(List.of(
            new ItemStack(Items.COBBLESTONE, 64),
            new ItemStack(Items.DIAMOND, 64)
        ), 2);

        assertEquals(Items.DIAMOND, prioritized.getFirst().getItem());
    }
}
