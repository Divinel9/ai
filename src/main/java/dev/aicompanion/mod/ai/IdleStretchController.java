package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Random;
public final class IdleStretchController {
    private static final int MIN_INTERVAL = 600;
    private static final int MAX_INTERVAL = 1800;
    private static final Random RANDOM = new Random();
    private int cooldown = MIN_INTERVAL + RANDOM.nextInt(MAX_INTERVAL - MIN_INTERVAL);
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = MIN_INTERVAL + RANDOM.nextInt(MAX_INTERVAL - MIN_INTERVAL);
        companion.getBehaviorSettings().setLastWorkCycleSummary("idle:stretch");
    }
}
