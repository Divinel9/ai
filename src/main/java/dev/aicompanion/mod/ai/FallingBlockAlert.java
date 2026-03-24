package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.FallingBlockEntity;

import java.util.List;

public final class FallingBlockAlert {
    private static final double SCAN_RANGE = 8.0;
    private static final int COOLDOWN_TICKS = 60;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        List<FallingBlockEntity> falling = companion.getWorld().getEntitiesByClass(
            FallingBlockEntity.class,
            companion.getBoundingBox().expand(SCAN_RANGE),
            e -> true);
        if (!falling.isEmpty()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "alert:falling_block");
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
