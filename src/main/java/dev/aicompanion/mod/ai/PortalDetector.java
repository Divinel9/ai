package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
public final class PortalDetector {
    private static final int INTERVAL = 400;
    private static final int RANGE = 8;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = INTERVAL;
        BlockPos pos = companion.getBlockPos();
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dz = -RANGE; dz <= RANGE; dz++) {
                for (int dy = -2; dy <= 2; dy++) {
                    if (companion.getWorld().getBlockState(pos.add(dx, dy, dz)).isOf(Blocks.NETHER_PORTAL)) {
                        companion.getBehaviorSettings().setLastWorkCycleSummary("discovery:nether_portal");
                        companion.getMemorySystem().rememberPointOfInterest("portal", "nether_portal", pos.add(dx, dy, dz), companion.getWorld().getTime());
                        return;
                    }
                }
            }
        }
    }
}
