package dev.aicompanion.mod.combat.strategy;

import java.util.List;
import net.minecraft.entity.LivingEntity;

public final class MultiTargetCombat {
    static final int MULTI_KITE_THRESHOLD = 4;
    static final int MULTI_RETREAT_THRESHOLD = 6;
    static final String STRATEGY_RETREAT = "retreat";
    static final String STRATEGY_FUNNEL = "funnel";
    static final String STRATEGY_FOCUS_FIRE = "focus_fire";
    static final String STRATEGY_FOCUS_RANGED = "focus_ranged";
    static final String STRATEGY_SINGLE_TARGET = "single_target";
    private static final String STRATEGY_AOE = "aoe";

    public String evaluateMultiThreat(List<LivingEntity> enemies) {
        int count = enemies == null ? 0 : enemies.size();
        if (count >= MULTI_RETREAT_THRESHOLD) {
            return STRATEGY_RETREAT;
        }
        if (hasMixedThreats(enemies)) {
            return STRATEGY_FOCUS_RANGED;
        }
        if (count >= MULTI_KITE_THRESHOLD) {
            return STRATEGY_FUNNEL;
        }
        if (count >= 2) {
            return STRATEGY_FOCUS_FIRE;
        }
        return STRATEGY_SINGLE_TARGET;
    }

    private boolean hasMixedThreats(List<LivingEntity> enemies) {
        if (enemies == null || enemies.isEmpty()) {
            return false;
        }
        boolean hasRanged = false;
        boolean hasMelee = false;
        for (LivingEntity enemy : enemies) {
            String type = enemy == null || enemy.getType() == null ? "" : enemy.getType().toString().toLowerCase();
            boolean ranged = type.contains("skeleton") || type.contains("witch") || type.contains("pillager") || type.contains("blaze");
            hasRanged |= ranged;
            hasMelee |= !ranged;
            if (hasRanged && hasMelee) {
                return true;
            }
        }
        return false;
    }

    public String selectMultiStrategy(int enemyCount, boolean hasAoeWeapon, boolean canRetreat) {
        int normalizedCount = Math.max(0, enemyCount);
        if (normalizedCount <= 2) {
            return STRATEGY_FOCUS_FIRE;
        }
        if (normalizedCount <= 5) {
            return hasAoeWeapon ? STRATEGY_AOE : STRATEGY_FUNNEL;
        }
        return canRetreat ? STRATEGY_RETREAT : STRATEGY_AOE;
    }
}
