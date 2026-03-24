package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class GatherResourceManagementContinuationTest {
    @Test
    void calculatesCraftingMaterials() {
        Map<String, Integer> required = new CraftingMaterialCalculator().calculateRequired("diamond_pickaxe", 1);

        assertEquals(3, required.get("diamond"));
        assertEquals(2, required.get("stick"));
    }

    @Test
    void prioritizesMissingToolCrafting() {
        String target = new ToolCraftingPrioritizer().prioritizeToolCrafting(
            List.of(),
            Map.of("cobblestone", 6, "stick", 4)
        );

        assertEquals("stone_pickaxe", target);
    }

    @Test
    void checksFoodReserveAndRanking() {
        FoodReserveManager manager = new FoodReserveManager();
        List<ItemStack> ranked = manager.rankFoodQuality(List.of(
            new ItemStack(Items.BREAD, 2),
            new ItemStack(Items.COOKED_BEEF, 1)
        ));

        assertTrue(manager.checkFoodReserve(List.of(new ItemStack(Items.BREAD, 1))).contains("status=critical"));
        assertEquals("cooked_beef", id(ranked.getFirst()));
    }

    @Test
    void protectsValuablesForImmediateStorage() {
        ValuableItemProtector protector = new ValuableItemProtector();

        assertTrue(protector.isValuable(new ItemStack(Items.DIAMOND, 1)));
        assertTrue(protector.shouldStoreImmediately(new ItemStack(Items.DIAMOND, 1), 3));
    }

    @Test
    void plansTransportAndOptimizesRoute() {
        ResourceTransportPlanner planner = new ResourceTransportPlanner();
        ResourceTransportPlanner.TransportPlan plan = planner.planTransport(
            BlockPos.ORIGIN,
            new BlockPos(10, 64, 10),
            Map.of("oak_planks", 80)
        );
        List<BlockPos> route = planner.optimizeTransportRoute(
            List.of(new BlockPos(12, 64, 12), new BlockPos(2, 64, 2)),
            BlockPos.ORIGIN
        );

        assertEquals(3, plan.trips());
        assertEquals(new BlockPos(2, 64, 2), route.getFirst());
        assertEquals(BlockPos.ORIGIN, route.getLast());
    }

    @Test
    void remembersStorageLocationByCategory() {
        StorageLocationMemory memory = new StorageLocationMemory();
        BlockPos far = new BlockPos(20, 64, 20);
        BlockPos near = new BlockPos(4, 64, 4);

        memory.rememberChest(far, "chest.blocks", 10L);
        memory.rememberChest(near, "chest.blocks", 20L);

        assertEquals(near, memory.findChestByCategory("chest.blocks", BlockPos.ORIGIN).orElseThrow());
    }

    private static String id(ItemStack stack) {
        return net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath();
    }
}
