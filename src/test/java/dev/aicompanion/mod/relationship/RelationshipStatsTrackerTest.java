package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RelationshipStatsTrackerTest {
    @Test
    void testStatTracking() {
        RelationshipStatsTracker tracker = new RelationshipStatsTracker();
        tracker.trackStat(RelationshipStatsTracker.STAT_TOTAL_COMBATS, 1.0D);
        assertTrue(tracker.getStat(RelationshipStatsTracker.STAT_TOTAL_COMBATS) > 0.0D);
    }

    @Test
    void testStatsSummary() {
        RelationshipStatsTracker tracker = new RelationshipStatsTracker();
        tracker.trackStat(RelationshipStatsTracker.STAT_TOTAL_GIFTS, 2.0D);
        assertTrue(tracker.generateStatsSummary().contains("stat.gifts"));
    }
}
