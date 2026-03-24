package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RelationshipMilestoneTrackerTest {
    @Test
    void testMilestoneDetection() {
        assertTrue(new RelationshipMilestoneTracker().checkMilestone(55.0D).contains("friend"));
    }

    @Test
    void testRewardUnlock() {
        assertEquals("reward.combat_assist", new RelationshipMilestoneTracker().getUnlockedReward(55.0D));
    }
}
