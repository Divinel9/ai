package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryAssociationTriggerTest {

    @Test
    void testAssociationTrigger() {
        MemoryAssociationTrigger trigger = new MemoryAssociationTrigger();
        List<MemoryEvent> matches = trigger.triggerAssociation(List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "build shelter", 2, 10L, new BlockPos(4, 64, 4)),
            new MemoryEvent(MemoryEventType.HAZARD, "combat danger", 4, 20L, new BlockPos(40, 64, 40))
        ), "build", BlockPos.ORIGIN);

        assertEquals(1, matches.size());
        assertTrue(matches.getFirst().summary().contains("build"));
    }

    @Test
    void testDialogueTopicConversion() {
        MemoryAssociationTrigger trigger = new MemoryAssociationTrigger();
        MemoryEvent combat = new MemoryEvent(MemoryEventType.HAZARD, "combat danger", 4, 20L, BlockPos.ORIGIN);

        assertEquals(MemoryAssociationTrigger.TOPIC_REMEMBER_COMBAT, trigger.convertToDialogueTopic(combat));
    }
}
