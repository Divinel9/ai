package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;

public final class CooperativeYieldController {
    public static final int YIELD_QUANTUM_TICKS = 40;

    public boolean shouldYield(CompanionTask current, int ticksRun, int quantum) {
        if (current == null) {
            return false;
        }
        int safeQuantum = quantum > 0 ? quantum : YIELD_QUANTUM_TICKS;
        return ticksRun >= safeQuantum;
    }
}
