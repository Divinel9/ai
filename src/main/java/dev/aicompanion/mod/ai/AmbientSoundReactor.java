package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.world.LightType;

public final class AmbientSoundReactor {
    private static final int COOLDOWN_TICKS = 400;
    private static final int CAVE_LIGHT_THRESHOLD = 4;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        if (companion.getWorld().isClient()) return;
        int skyLight = companion.getWorld().getLightLevel(LightType.SKY, companion.getBlockPos());
        String mood;
        if (skyLight <= CAVE_LIGHT_THRESHOLD) {
            mood = "eerie";
        } else {
            CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
            if (snap == null) return;
            mood = snap.nearbyPassiveCount() > 2 ? "peaceful" : "neutral";
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "ambient:mood:" + mood);
        this.cooldown = COOLDOWN_TICKS;
    }
}
