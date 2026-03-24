package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RelationshipDecayPreventerTest {
    @Test
    void recommendsReconnectAfterLongIdle() {
        RelationshipDecayPreventer preventer = new RelationshipDecayPreventer();
        RelationshipDecayPreventer.PreventerPlan plan = preventer.plan(new RelationshipState(), 30000L, false);
        assertTrue(plan.decayRisk());
        assertEquals("reconnect", plan.action());
    }
}
