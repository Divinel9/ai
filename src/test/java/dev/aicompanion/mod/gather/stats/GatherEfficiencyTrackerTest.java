package dev.aicompanion.mod.gather.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class GatherEfficiencyTrackerTest {
    @Test
    void recordsFivePeriodsOfEfficiencyHistory() {
        GatherEfficiencyTracker tracker = new GatherEfficiencyTracker();

        for (int i = 0; i < 5; i++) {
            tracker.recordEfficiency((long) i * GatherEfficiencyTracker.EFFICIENCY_PERIOD_TICKS, i + 1);
        }

        List<GatherEfficiencyTracker.EfficiencyPoint> history = tracker.getEfficiencyHistory(5);
        assertEquals(5, history.size());
        assertEquals(5, tracker.latestEfficiency());
    }
}
