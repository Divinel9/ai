package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class OwnerDeathReactor {
    private static final int COOLDOWN_TICKS = 200;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && owner.isDead()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "player:death:nearby");
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
