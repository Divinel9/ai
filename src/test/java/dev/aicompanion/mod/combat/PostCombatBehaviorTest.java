package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.PostCombatBehavior;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PostCombatBehaviorTest {
    @Test
    void testRecoveryWait() {
        assertTrue(new PostCombatBehavior().shouldWaitForRecovery(0.4D));
    }

    @Test
    void testLootCollection() {
        PostCombatBehavior.LootCollectionPlan plan = new PostCombatBehavior().collectLoot(new BlockPos(0, 64, 0), 4);
        assertEquals(8, plan.radius());
        assertEquals(40, plan.delayTicks());
    }

    @Test
    void testLootPrioritization() {
        List<ItemStack> prioritized = new PostCombatBehavior().prioritizeLoot(List.of(
            new ItemStack(Items.ROTTEN_FLESH),
            new ItemStack(Items.DIAMOND),
            new ItemStack(Items.IRON_SWORD)
        ));

        assertTrue(prioritized.getFirst().getItem().toString().contains("diamond"));
    }

    @Test
    void testLootCollectionRadius() {
        assertEquals(10.0D, new PostCombatBehavior().getLootCollectionRadius(true), 1.0E-6D);
        assertEquals(5.0D, new PostCombatBehavior().getLootCollectionRadius(false), 1.0E-6D);
    }
}
