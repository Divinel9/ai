package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DangerFleeOrFightDeciderTest {
    @Test
    void testLowHealthFlees() {
        assertEquals(DangerFleeOrFightDecider.DecisionType.FLEE, new DangerFleeOrFightDecider().decide(null, 90, 0.2f));
    }
}
