package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.WitherEntity;
public final class BossBarDetector {
    private static final int INTERVAL = 100;
    private static final double RANGE = 64.0;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = INTERVAL;
        boolean dragon = !companion.getWorld().getEntitiesByClass(EnderDragonEntity.class, companion.getBoundingBox().expand(RANGE), e -> e.isAlive()).isEmpty();
        boolean wither = !companion.getWorld().getEntitiesByClass(WitherEntity.class, companion.getBoundingBox().expand(RANGE), e -> e.isAlive()).isEmpty();
        if (dragon) companion.getBehaviorSettings().setLastWorkCycleSummary("alert:boss:ender_dragon");
        else if (wither) companion.getBehaviorSettings().setLastWorkCycleSummary("alert:boss:wither");
    }
}
