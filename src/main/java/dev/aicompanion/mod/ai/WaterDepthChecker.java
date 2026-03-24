package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

public final class WaterDepthChecker {
    private static final int COOLDOWN_TICKS = 60;
    private static final int DANGER_DEPTH = 3;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        if (!companion.isSubmergedInWater()) return;
        int depth = 0;
        BlockPos pos = companion.getBlockPos();
        while (companion.getWorld().getBlockState(pos).isOf(Blocks.WATER) && depth < 20) {
            pos = pos.down();
            depth++;
        }
        if (depth >= DANGER_DEPTH) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "alert:drowning:depth=" + depth);
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
