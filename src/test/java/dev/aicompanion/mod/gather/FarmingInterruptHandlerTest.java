package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingInterruptHandlerTest {
    @Test
    void testHandleInterrupt() {
        FarmingInterruptHandler handler = new FarmingInterruptHandler();
        FarmingInterruptHandler.InterruptPlan plan = handler.handleInterrupt("mob", "harvest");

        assertEquals("pause_and_evade", plan.action());
        assertEquals(FarmingInterruptHandler.INTERRUPT_RESUME_DELAY_TICKS, plan.resumeDelayTicks());
        assertEquals("farm:interrupt:type=mob:task=harvest:action=pause_and_evade:resume=40", handler.emitCode(plan));
    }
}
