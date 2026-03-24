package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityLecternManagerTest {
    @Test
    void testPlaceAndRetrieveBook() {
        UtilityLecternManager manager = new UtilityLecternManager();

        assertEquals("utility:lectern:place=1,64,1:book=village_rules", manager.placeBook(new BlockPos(1, 64, 1), "village rules"));
        assertEquals("utility:lectern:retrieve=1,64,1:signal=15", manager.retrieveBook(new BlockPos(1, 64, 1)));
    }
}
