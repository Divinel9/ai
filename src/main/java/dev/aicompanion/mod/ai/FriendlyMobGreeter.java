package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.WolfEntity;
public final class FriendlyMobGreeter {
    private static final int CHECK_INTERVAL = 400;
    private static final double RANGE = 8.0;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = CHECK_INTERVAL;
        boolean hasCat = !companion.getWorld().getEntitiesByClass(CatEntity.class, companion.getBoundingBox().expand(RANGE), CatEntity::isAlive).isEmpty();
        boolean hasWolf = !companion.getWorld().getEntitiesByClass(WolfEntity.class, companion.getBoundingBox().expand(RANGE), WolfEntity::isAlive).isEmpty();
        if (hasCat) companion.getBehaviorSettings().setLastWorkCycleSummary("observation:friendly_mob:cat");
        else if (hasWolf) companion.getBehaviorSettings().setLastWorkCycleSummary("observation:friendly_mob:wolf");
    }
}
