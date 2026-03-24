package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PlayerActivityTrackerV2Test {
    @Test
    void testActivityRelationshipBonus() {
        assertEquals(2.0D, new PlayerActivityTracker().getActivityRelationshipBonus("combat"), 1.0E-9D);
    }
}
