package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;

abstract class AbstractSubsystemIntegrator {
    private static final long STAGGER_INTERVAL_TICKS = 20L;

    private final SubsystemInvocationSupport invocationSupport = new SubsystemInvocationSupport();

    protected void tickSlots(List<IntegrationSlot> slots, CompanionEntity companion, long currentTick, int cycleCount) {
        if (companion == null || slots == null || slots.isEmpty() || cycleCount <= 0) {
            return;
        }
        int cycleIndex = (int) Math.floorMod(currentTick / STAGGER_INTERVAL_TICKS, (long) cycleCount);
        for (IntegrationSlot slot : slots) {
            if (slot != null && slot.cycleIndex() == cycleIndex) {
                this.invocationSupport.safeInvoke(slot.target(), companion, currentTick);
            }
        }
    }

    protected IntegrationSlot slot(int index, Object target, int cycleCount) {
        return new IntegrationSlot(Math.floorMod(index, cycleCount), target);
    }

    protected record IntegrationSlot(int cycleIndex, Object target) {
    }
}
