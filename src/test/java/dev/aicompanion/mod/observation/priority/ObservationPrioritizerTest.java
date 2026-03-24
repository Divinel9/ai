package dev.aicompanion.mod.observation.priority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ObservationPrioritizerTest {
    private final ObservationPrioritizer prioritizer = new ObservationPrioritizer();

    @Test
    void enemyComesBeforePlayerAndResource() {
        assertEquals(List.of("enemy", "player", "resource"), prioritizer.prioritize(List.of("resource", "enemy", "player")));
    }

    @Test
    void emptyListStaysEmpty() {
        assertTrue(prioritizer.prioritize(List.of()).isEmpty());
    }

    @Test
    void enemyPriorityIsHighest() {
        assertEquals(4, prioritizer.getPriority("enemy"));
    }

    @Test
    void combatPresetBoostsThreatSignals() {
        prioritizer.applyPreset(ObservationPrioritizer.ObservationPreset.COMBAT);
        assertEquals(List.of("threat", "resource"), prioritizer.prioritize(List.of("resource", "threat")));
    }

    @Test
    void distanceFilteringReducesObservationPayload() {
        assertTrue(prioritizer.shouldBroadcast(32.0D));
        assertEquals("reduced", prioritizer.detailLevel(48.0D));
        assertEquals(List.of("enemy", "player"), prioritizer.filterForDistance(List.of("resource", "enemy", "player"), 48.0D));
        assertTrue(prioritizer.filterForDistance(List.of("enemy"), 160.0D).isEmpty());
        assertEquals(List.of("enemy"), prioritizer.prioritize(java.util.Arrays.asList(null, "enemy")));
        assertEquals(List.of("enemy"), prioritizer.lastPrioritizedSnapshot());
    }
}
