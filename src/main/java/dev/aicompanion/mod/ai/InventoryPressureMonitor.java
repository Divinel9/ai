package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

/**
 * 인벤토리 포화 감시. 빈 슬롯이 적으면 경고.
 */
public final class InventoryPressureMonitor {
    private static final int CHECK_INTERVAL = 200;
    private static final int LOW_SLOTS_THRESHOLD = 4;
    private static final int CRITICAL_SLOTS_THRESHOLD = 1;

    private int cooldown;
    private boolean warned;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }
        this.cooldown = CHECK_INTERVAL;

        int freeSlots = companion.getInventoryController().estimatedFreeCapacity();

        if (freeSlots <= CRITICAL_SLOTS_THRESHOLD && !this.warned) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:critical:free=" + freeSlots);
            this.warned = true;
        } else if (freeSlots <= LOW_SLOTS_THRESHOLD && !this.warned) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("inventory:low:free=" + freeSlots);
            this.warned = true;
        } else if (freeSlots > LOW_SLOTS_THRESHOLD) {
            this.warned = false;
        }
    }
}
