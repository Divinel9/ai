package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
public final class SunsetAppreciator {
    private static final long SUNSET_START = 11500L;
    private static final long SUNSET_END = 12500L;
    private static final int COOLDOWN = 24000;
    private boolean appreciated;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        long tod = companion.getWorld().getTimeOfDay() % 24000L;
        if (tod >= SUNSET_START && tod <= SUNSET_END && !this.appreciated && companion.getWorld().isSkyVisible(companion.getBlockPos())) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("observation:sunset_beautiful");
            this.appreciated = true;
            this.cooldown = COOLDOWN;
        } else if (tod > SUNSET_END) {
            this.appreciated = false;
        }
    }
}
