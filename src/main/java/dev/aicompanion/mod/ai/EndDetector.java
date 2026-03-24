package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.world.World;
public final class EndDetector {
    private static final int INTERVAL = 200;
    private boolean inEnd;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = INTERVAL;
        boolean end = companion.getWorld().getRegistryKey() == World.END;
        if (end && !this.inEnd) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("dimension:entered_end");
            this.inEnd = true;
        } else if (!end && this.inEnd) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("dimension:left_end");
            this.inEnd = false;
        }
    }
}
