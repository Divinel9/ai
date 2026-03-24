package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalPenningAutomationTest {
    @Test
    void testAutomatePenning() {
        AnimalPenningAutomation automation = new AnimalPenningAutomation();

        AnimalPenningAutomation.PenningPlan plan = automation.automatePenning("cow", new BlockPos(5, 64, 6), 9);

        assertEquals("animal:penning:type=cow:pen=5,64,6:target=9:batches=3", automation.emitCode(plan));
    }
}
