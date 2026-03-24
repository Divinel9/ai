package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingCropValueRankerTest {
    @Test
    void testRankCropsByValue() {
        FarmingCropValueRanker ranker = new FarmingCropValueRanker();

        assertEquals(List.of("carrot", "potato", "wheat", "beetroot"), ranker.rankCropsByValue(List.of("beetroot", "wheat", "carrot", "potato")));
    }
}
