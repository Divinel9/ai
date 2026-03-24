package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

public final class CampfireDetector {
    private static final int COOLDOWN_TICKS = 400;
    private static final int SCAN_RADIUS = 8;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterateOutwards(center, SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS)) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.CAMPFIRE)
                || companion.getWorld().getBlockState(pos).isOf(Blocks.SOUL_CAMPFIRE)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "discovery:campfire:distance=" + (int) Math.sqrt(center.getSquaredDistance(pos)));
                this.cooldown = COOLDOWN_TICKS;
                return;
            }
        }
    }
}
