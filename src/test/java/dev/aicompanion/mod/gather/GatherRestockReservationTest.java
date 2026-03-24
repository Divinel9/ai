package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class GatherRestockReservationTest {
    @Test
    void testRestockPlanning() {
        AutoRestockController controller = new AutoRestockController();

        AutoRestockController.RestockPlan plan = controller.planRestock(
            "bread",
            40,
            List.of(new BlockPos(2, 64, 2), new BlockPos(12, 64, 12))
        );

        assertEquals(new BlockPos(2, 64, 2), plan.chestPos());
        assertTrue(plan.statusCode().contains("trips=2"));
    }

    @Test
    void testNearestChestFind() {
        AutoRestockController controller = new AutoRestockController();

        BlockPos nearest = controller.findNearestChestWithItem(
            "cobblestone",
            BlockPos.ORIGIN,
            List.of(new BlockPos(10, 64, 0), new BlockPos(2, 64, 0))
        );

        assertEquals(new BlockPos(2, 64, 0), nearest);
    }

    @Test
    void testResourceReservation() {
        ResourceReservationManager manager = new ResourceReservationManager();

        manager.reserve("build.house", Map.of("oak_planks", 32, "glass", 8));

        assertEquals(32, manager.totalReserved().get("oak_planks"));
    }

    @Test
    void testReservationRelease() {
        ResourceReservationManager manager = new ResourceReservationManager();

        manager.reserve("build.house", Map.of("oak_planks", 32));
        manager.release("build.house");

        assertTrue(manager.totalReserved().isEmpty());
    }

    @Test
    void testJunkIdentification() {
        JunkItemIdentifier identifier = new JunkItemIdentifier();

        Map<String, Integer> junk = identifier.identifyJunk(
            List.of(new ItemStack(Items.ROTTEN_FLESH, 4), new ItemStack(Items.DIAMOND, 1)),
            Map.of()
        );

        assertEquals(4, junk.get("rotten_flesh"));
        assertEquals(JunkItemIdentifier.DISPOSAL_CHEST, identifier.getDisposalAction("rotten_flesh", true));
    }

    @Test
    void testUsageRecording() {
        ResourceUsageTracker tracker = new ResourceUsageTracker();
        for (int i = 0; i < 10; i++) {
            tracker.recordUsage("oak_planks", 4, ResourceUsageTracker.USAGE_PURPOSE_BUILD);
        }

        assertTrue(tracker.predictUsage("oak_planks", 200L) > 0);
    }
}
