package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class RelationshipMilestoneTest {
    @Test
    void detectsFirstDialogueMilestone() {
        RelationshipMilestone milestone = new RelationshipMilestone();
        assertEquals("relationship:milestone:first_dialogue", milestone.evaluate(new RelationshipState(), 1L).countMilestone());
    }
}
