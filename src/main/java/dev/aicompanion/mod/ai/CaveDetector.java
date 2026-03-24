package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
public final class CaveDetector {
    private static final int CHECK_INTERVAL = 200;
    private static final int CAVE_Y_THRESHOLD = 50;
    private boolean inCave;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = CHECK_INTERVAL;
        boolean underground = companion.getBlockY() < CAVE_Y_THRESHOLD && !companion.getWorld().isSkyVisible(companion.getBlockPos());
        if (underground && !this.inCave) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("observation:entered_cave:y=" + companion.getBlockY());
            companion.getMemorySystem().rememberPointOfInterest("cave", "cave_entrance", companion.getBlockPos(), companion.getWorld().getTime());
            this.inCave = true;
        } else if (!underground && this.inCave) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("observation:exited_cave");
            this.inCave = false;
        }
    }
}
