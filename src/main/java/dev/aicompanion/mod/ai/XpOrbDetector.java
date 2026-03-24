package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.ExperienceOrbEntity;

/**
 * 경험치 오브 감지. 근처에 XP 오브가 있으면 알림.
 */
public final class XpOrbDetector {
    private static final int CHECK_INTERVAL = 100;
    private static final double DETECT_RANGE = 8.0;
    private static final int MIN_XP_COUNT = 3;

    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }
        this.cooldown = CHECK_INTERVAL;

        long xpCount = companion.getWorld().getEntitiesByClass(
            ExperienceOrbEntity.class,
            companion.getBoundingBox().expand(DETECT_RANGE),
            ExperienceOrbEntity::isAlive
        ).size();

        if (xpCount >= MIN_XP_COUNT) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("discovery:xp_orbs:" + xpCount);
        }
    }
}
