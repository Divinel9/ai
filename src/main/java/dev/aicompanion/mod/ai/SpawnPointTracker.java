package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.util.math.BlockPos;

public final class SpawnPointTracker {
    private static final int COOLDOWN_TICKS = 1200;
    private int cooldown;
    private BlockPos rememberedSpawn;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        BlockPos anchor = snap.anchorPos();
        if (anchor != null && !anchor.equals(BlockPos.ORIGIN)) {
            this.rememberedSpawn = anchor;
            double dist = Math.sqrt(companion.getBlockPos().getSquaredDistance(anchor));
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "nav:spawn_point:distance=" + (int) dist);
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
