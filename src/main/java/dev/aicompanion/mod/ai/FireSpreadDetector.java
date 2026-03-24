package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

public final class FireSpreadDetector {
    private static final int COOLDOWN_TICKS = 100;
    private static final int SCAN_RADIUS = 8;
    private int cooldown;
    private int lastFireCount;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        int count = 0;
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterateOutwards(center, SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS)) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.FIRE)) count++;
        }
        if (count > this.lastFireCount && count > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "alert:fire_spread:count=" + count);
            this.cooldown = COOLDOWN_TICKS;
        }
        this.lastFireCount = count;
    }
}
