package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FoodDiversityTrackerTest {

    @Test
    void testDiversityTracking() {
        FoodDiversityTracker tracker = new FoodDiversityTracker();

        String low = tracker.trackFoodDiversity(List.of("bread", "bread", "bread", "bread", "apple", "bread"));
        String ok = tracker.trackFoodDiversity(List.of("bread", "apple", "carrot", "potato", "bread", "apple"));

        assertTrue(low.contains("status=low"));
        assertTrue(ok.contains("status=ok"));
    }
}
