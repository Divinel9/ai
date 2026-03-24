package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityItemFrameOrganizerTest {
    @Test
    void testOrganizeFrames() {
        UtilityItemFrameOrganizer organizer = new UtilityItemFrameOrganizer();
        assertEquals("utility:item_frame:frames=2:first=clock:glow=1", organizer.organizeFrames(List.of("clock", "map"), List.of(BlockPos.ORIGIN, new BlockPos(1, 64, 0))));
    }
}
