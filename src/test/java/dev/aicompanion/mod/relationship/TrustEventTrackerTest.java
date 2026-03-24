package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TrustEventTrackerTest {
    @Test
    void accumulatesTrustDelta() {
        TrustEventTracker tracker = new TrustEventTracker();
        tracker.record("gift", 3.0D, 10L);
        tracker.record("praise", 1.0D, 20L);
        assertEquals(4.0D, tracker.totalDelta());
    }
}
