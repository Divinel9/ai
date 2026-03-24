package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.world.LightType;

public final class LightLevelChecker {
    private static final int COOLDOWN_TICKS = 200;
    private static final int DARK_THRESHOLD = 7;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        int light = companion.getWorld().getLightLevel(LightType.BLOCK, companion.getBlockPos());
        if (light < DARK_THRESHOLD) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "observation:dark:light=" + light);
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
