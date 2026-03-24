package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;
public final class NearbyPlayerCounter {
    private static final int CHECK_INTERVAL = 200;
    private static final double RANGE = 32.0;
    private int lastCount;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = CHECK_INTERVAL;
        int count = companion.getWorld().getEntitiesByClass(ServerPlayerEntity.class, companion.getBoundingBox().expand(RANGE), p -> p.isAlive()).size();
        if (count != this.lastCount && count > 1) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("observation:nearby_players:" + count);
        }
        this.lastCount = count;
    }
}
