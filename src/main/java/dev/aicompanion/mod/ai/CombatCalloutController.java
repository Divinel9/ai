package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.behavior.CompanionDirective;

/**
 * 전투 상황 자동 status code 발행.
 * CompanionBrain에서 매 틱 호출. 전투 중일 때만 동작.
 */
public final class CombatCalloutController {
    private static final int CALLOUT_COOLDOWN = 200;
    private static final float HALF_HEALTH = 10.0F;
    private static final float LOW_HEALTH = 6.0F;

    private int cooldown;
    private boolean combatStartAnnounced;
    private boolean halfHealthWarned;
    private boolean lowHealthWarned;

    public void tick(CompanionEntity companion) {
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        boolean inCombat = directive == CompanionDirective.COMBAT_SUPPORT;

        if (!inCombat) {
            if (this.combatStartAnnounced) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("combat:callout:victory");
                reset();
            }
            return;
        }

        if (!this.combatStartAnnounced) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:callout:engage");
            this.combatStartAnnounced = true;
            this.cooldown = CALLOUT_COOLDOWN;
            return;
        }

        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        float health = companion.getHealth();
        if (health <= LOW_HEALTH && !this.lowHealthWarned) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:callout:low_health:" + (int) health);
            this.lowHealthWarned = true;
            this.cooldown = CALLOUT_COOLDOWN;
        } else if (health <= HALF_HEALTH && !this.halfHealthWarned) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:callout:half_health:" + (int) health);
            this.halfHealthWarned = true;
            this.cooldown = CALLOUT_COOLDOWN;
        }
    }

    public void reset() {
        this.combatStartAnnounced = false;
        this.halfHealthWarned = false;
        this.lowHealthWarned = false;
        this.cooldown = 0;
    }
}
