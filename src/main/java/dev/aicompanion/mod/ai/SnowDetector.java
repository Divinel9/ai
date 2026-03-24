package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
public final class SnowDetector {
    private static final int INTERVAL = 400;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = INTERVAL;
        if (companion.getWorld().getBlockState(companion.getBlockPos().down()).isOf(Blocks.SNOW_BLOCK)) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("observation:snow_terrain");
        }
    }
}
