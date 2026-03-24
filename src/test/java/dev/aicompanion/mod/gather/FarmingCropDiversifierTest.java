package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class FarmingCropDiversifierTest {
    @Test
    void testTrackDiversity() {
        FarmingCropDiversifier diversifier = new FarmingCropDiversifier();
        double low = diversifier.trackDiversity(Map.of("wheat", 20));
        double mixed = diversifier.trackDiversity(Map.of("wheat", 10, "carrot", 10, "potato", 10));

        assertEquals(0.0D, low);
        assertTrue(mixed > FarmingCropDiversifier.DIVERSITY_TARGET_INDEX);
    }
}
