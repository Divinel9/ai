package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityChestOrganizerTest {
    @Test
    void testAssignAndFindCategory() {
        UtilityChestOrganizer organizer = new UtilityChestOrganizer();

        organizer.assignCategory(new BlockPos(2, 64, 3), "ore");
        assertEquals("utility:chest_category:category=ore:pos=2,64,3", organizer.emitCategoryCode("ore"));
    }
}
