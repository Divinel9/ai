package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.item.ItemStack;

public final class EquipmentDurabilityWatcher {
    private static final int COOLDOWN_TICKS = 200;
    private static final int LOW_DURABILITY_THRESHOLD = 20;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        ItemStack main = companion.getMainHandStack();
        if (main.isEmpty() || !main.isDamageable()) return;
        int remaining = main.getMaxDamage() - main.getDamage();
        if (remaining <= LOW_DURABILITY_THRESHOLD) {
            String name = main.getItem().toString();
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "equipment:durability_low:" + name + ":" + remaining);
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
