package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import org.junit.jupiter.api.Test;

final class FarmCropRotationTest {
    @Test
    void suggestsRotationAfterThreeConsecutiveSameCrop() {
        Deque<String> history = new ArrayDeque<>();
        history.add("wheat");
        history.add("wheat");
        history.add("wheat");

        assertTrue(FarmingTaskController.shouldSuggestCropRotationForTest(history, 3));
    }

    @Test
    void ignoresOlderEntriesWhenRecentRotationWindowMatches() {
        Deque<String> history = new ArrayDeque<>();
        history.add("carrot");
        history.add("wheat");
        history.add("wheat");
        history.add("wheat");

        assertTrue(FarmingTaskController.shouldSuggestCropRotationForTest(history, 3));
    }

    @Test
    void doesNotSuggestRotationForMixedRecentCrops() {
        Deque<String> history = new ArrayDeque<>();
        history.add("wheat");
        history.add("carrot");
        history.add("wheat");

        assertFalse(FarmingTaskController.shouldSuggestCropRotationForTest(history, 3));
    }
}
