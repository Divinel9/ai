package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.world.LightType;

public final class MobSpawnPredictor {
    private static final int COOLDOWN_TICKS = 400;
    private static final int SPAWN_LIGHT_THRESHOLD = 1;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        int light = companion.getWorld().getLightLevel(LightType.BLOCK, companion.getBlockPos());
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if (light <= SPAWN_LIGHT_THRESHOLD && snap.isNight()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "prediction:mob_spawn_likely");
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
