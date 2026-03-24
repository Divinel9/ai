package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
public final class SurfaceReturnAdvisor {
    private static final int CHECK_INTERVAL = 400;
    private static final int DEEP_Y = -20;
    private static final long MAX_UNDERGROUND_TICKS = 6000L;
    private long undergroundTicks;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = CHECK_INTERVAL;
        if (companion.getBlockY() < DEEP_Y) {
            this.undergroundTicks += CHECK_INTERVAL;
            if (this.undergroundTicks >= MAX_UNDERGROUND_TICKS) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("suggest:return_surface:underground_ticks=" + this.undergroundTicks);
                this.undergroundTicks = 0;
            }
        } else {
            this.undergroundTicks = 0;
        }
    }
}
