package dev.aicompanion.mod.combat.strategy;

import net.minecraft.item.ItemStack;

public final class CombatItemUsage {
    static final double POTION_USE_THRESHOLD = 0.4D;
    static final double FOOD_USE_THRESHOLD = 0.6D;
    public static final double HEALING_POTION_THRESHOLD = 0.35D;
    public static final int STRENGTH_POTION_ENEMY_THRESHOLD = 3;
    public static final double STRENGTH_POTION_HEALTH_MIN = 0.5D;
    public static final double COMBAT_EAT_HEALTH_THRESHOLD = 0.5D;
    public static final int COMBAT_EAT_FOOD_THRESHOLD = 6;
    public static final double BOSS_HEALTH_POTION_THRESHOLD = 0.4D;
    public static final int MIN_ARROWS_FOR_WITHER = 64;
    public static final int MIN_POTIONS_FOR_BOSS = 4;
    public static final double BOSS_HEAL_SAFE_THRESHOLD = 0.6D;
    public static final double PEARL_EMERGENCY_DISTANCE = 20.0D;
    public static final int WITHER_EFFECT_CURE_DELAY_TICKS = 40;
    private static final float EMERGENCY_POTION_THRESHOLD = 0.35F;
    private static final float BUFF_POTION_THRESHOLD = 0.7F;

    public boolean shouldUseItem(ItemStack item, double healthPercent) {
        if (item == null) {
            return false;
        }
        return shouldUseNamedItem(item.getItem().toString(), healthPercent);
    }

    public boolean shouldUseHealingPotion(double healthPct) {
        return healthPct <= HEALING_POTION_THRESHOLD;
    }

    public boolean shouldUseStrengthPotion(int enemyCount, double healthPct) {
        return enemyCount >= STRENGTH_POTION_ENEMY_THRESHOLD && healthPct >= STRENGTH_POTION_HEALTH_MIN;
    }

    public boolean shouldEatFood(double healthPct, int foodLevel, boolean isInCombat) {
        if (!isInCombat) {
            return foodLevel <= COMBAT_EAT_FOOD_THRESHOLD;
        }
        return healthPct <= COMBAT_EAT_HEALTH_THRESHOLD && foodLevel <= COMBAT_EAT_FOOD_THRESHOLD;
    }

    public boolean shouldUseNamedItem(String itemName, double healthPercent) {
        String name = itemName == null ? "" : itemName.toLowerCase();
        if (name.contains("potion")) {
            return shouldUseHealingPotion(healthPercent) || healthPercent <= POTION_USE_THRESHOLD;
        }
        if (name.contains("food") || name.contains("bread") || name.contains("beef")) {
            return shouldEatFood(healthPercent, COMBAT_EAT_FOOD_THRESHOLD, true) || healthPercent <= FOOD_USE_THRESHOLD;
        }
        if (name.contains("strength")) {
            return shouldUseStrengthPotion(STRENGTH_POTION_ENEMY_THRESHOLD, healthPercent);
        }
        return false;
    }

    public String useBossPotion(String bossType, double currentHealth) {
        String normalized = bossType == null ? "" : bossType.toLowerCase();
        if (normalized.contains("wither") && currentHealth <= BOSS_HEALTH_POTION_THRESHOLD) {
            return "combat.boss_potion.milk";
        }
        if (normalized.contains("dragon") && currentHealth <= BOSS_HEALTH_POTION_THRESHOLD) {
            return "combat.boss_potion.slow_falling";
        }
        if (currentHealth <= BOSS_HEALTH_POTION_THRESHOLD) {
            return "combat.boss_potion.healing";
        }
        return "combat.boss_potion.none";
    }

    public ItemBudget calculateItemBudget(String bossType, int availablePotions, int availableArrows) {
        String normalized = bossType == null ? "" : bossType.toLowerCase();
        int reservedPotions = Math.min(Math.max(MIN_POTIONS_FOR_BOSS, availablePotions / 2), availablePotions);
        int reservedArrows = normalized.contains("wither")
            ? Math.min(Math.max(MIN_ARROWS_FOR_WITHER, availableArrows), availableArrows)
            : Math.min(Math.max(16, availableArrows / 2), availableArrows);
        return new ItemBudget(reservedPotions, reservedArrows);
    }

    public boolean shouldHealDuringBoss(double health, double maxHealth, boolean bossIsAttacking) {
        double ratio = maxHealth <= 0.0D ? 0.0D : health / maxHealth;
        return !bossIsAttacking && ratio <= BOSS_HEAL_SAFE_THRESHOLD;
    }

    public boolean useEnderPearlForBoss(double distToSafe, boolean isLowHealth) {
        return isLowHealth && distToSafe >= PEARL_EMERGENCY_DISTANCE;
    }

    public String handleBossStatusEffects(String effectType) {
        String normalized = effectType == null ? "" : effectType.toLowerCase();
        if (normalized.contains("wither")) {
            return "combat.boss_status.use_milk:delay=" + WITHER_EFFECT_CURE_DELAY_TICKS;
        }
        if (normalized.contains("breath")) {
            return "combat.boss_status.evade_breath";
        }
        return "combat.boss_status.none";
    }

    public boolean shouldUsePotion(float health, boolean hasHealPotion, boolean hasStrengthPotion) {
        if (hasHealPotion && health <= EMERGENCY_POTION_THRESHOLD) {
            return true;
        }
        return hasStrengthPotion && health >= BUFF_POTION_THRESHOLD;
    }

    public boolean shouldUseShield(String incomingAttackType) {
        String normalized = incomingAttackType == null ? "" : incomingAttackType.toLowerCase();
        return normalized.contains("arrow")
            || normalized.contains("projectile")
            || normalized.contains("axe")
            || normalized.contains("melee")
            || normalized.contains("sonic");
    }

    public boolean shouldSwitchWeapon(String enemyType, boolean currentIsSword, boolean hasBow) {
        String normalized = enemyType == null ? "" : enemyType.toLowerCase();
        if ((normalized.contains("creeper") || normalized.contains("phantom") || normalized.contains("ghast")) && hasBow) {
            return currentIsSword;
        }
        if ((normalized.contains("skeleton") || normalized.contains("pillager")) && !currentIsSword) {
            return false;
        }
        return !currentIsSword && !hasBow;
    }

    public record ItemBudget(int potionsToReserve, int arrowsToReserve) {
    }
}
