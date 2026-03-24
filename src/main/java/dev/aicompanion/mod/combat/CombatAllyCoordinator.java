package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.util.math.Box;

public final class CombatAllyCoordinator {
    private static final double ALLY_SCAN_RANGE = 16.0D;
    private static final float LOW_ALLY_HEALTH_THRESHOLD = 0.3F;
    private static final int TICK_INTERVAL = 10;
    private int tickCounter;

    public AllyPlan plan(int totalAllies, boolean lowHealthAlly, boolean sharedTarget) {
        if (totalAllies <= 0) {
            return new AllyPlan(false, "ally:none_nearby");
        }
        if (lowHealthAlly) {
            return new AllyPlan(true, "combat:ally:protect_low_health");
        }
        if (sharedTarget) {
            return new AllyPlan(true, "combat:ally:focus_fire");
        }
        return new AllyPlan(false, "combat:ally:standby");
    }

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "ally:skip";
            }
            Box scanBox = companion.getBoundingBox().expand(ALLY_SCAN_RANGE);
            List<WolfEntity> wolves = companion.getWorld().getEntitiesByClass(
                WolfEntity.class, scanBox, w -> w.isAlive() && w.isTamed());
            List<IronGolemEntity> golems = companion.getWorld().getEntitiesByClass(
                IronGolemEntity.class, scanBox, IronGolemEntity::isAlive);

            int totalAllies = wolves.size() + golems.size();
            if (totalAllies == 0) {
                return "ally:none_nearby";
            }

            LivingEntity companionTarget = companion.getTarget();
            boolean lowHealthAlly = false;

            for (WolfEntity wolf : wolves) {
                float healthPct = wolf.getHealth() / wolf.getMaxHealth();
                if (healthPct < LOW_ALLY_HEALTH_THRESHOLD) {
                    lowHealthAlly = true;
                }
                if (companionTarget != null && wolf.getTarget() == companionTarget) {
                    continue;
                }
            }

            for (IronGolemEntity golem : golems) {
                float healthPct = golem.getHealth() / golem.getMaxHealth();
                if (healthPct < LOW_ALLY_HEALTH_THRESHOLD) {
                    lowHealthAlly = true;
                }
            }

            if (lowHealthAlly) {
                return "ally:warning:low_health:count=" + totalAllies;
            }

            if (companionTarget != null) {
                return "ally:coordinating:target_shared:allies=" + totalAllies;
            }

            return "ally:standing_by:allies=" + totalAllies;
        } catch (Exception e) {
            return "ally:error";
        }
    }

    public int countAllies(CompanionEntity companion) {
        try {
            Box scanBox = companion.getBoundingBox().expand(ALLY_SCAN_RANGE);
            int wolves = companion.getWorld().getEntitiesByClass(
                WolfEntity.class, scanBox, w -> w.isAlive() && w.isTamed()).size();
            int golems = companion.getWorld().getEntitiesByClass(
                IronGolemEntity.class, scanBox, IronGolemEntity::isAlive).size();
            return wolves + golems;
        } catch (Exception e) {
            return 0;
        }
    }

    public record AllyPlan(boolean shouldCoordinate, String summaryCode) {
    }
}
