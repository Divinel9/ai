package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.item.ItemStack;

public final class ToolBreakPredictor {
    private static final int COOLDOWN_TICKS = 100;
    private static final int BREAK_THRESHOLD = 5;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        ItemStack main = companion.getMainHandStack();
        if (main.isEmpty() || !main.isDamageable()) return;
        int remaining = main.getMaxDamage() - main.getDamage();
        if (remaining <= BREAK_THRESHOLD) {
            String name = main.getItem().toString();
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "warning:tool_break_soon:" + name + ":" + remaining);
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
