package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public final class CombatPotionController {
    private static final int POTION_COOLDOWN_TICKS = 200;
    private static final int SPLASH_COOLDOWN_TICKS = 100;
    private static final double BOSS_DETECT_RANGE = 24.0D;
    private static final int GROUP_MOB_THRESHOLD = 3;
    private int drinkCooldown;
    private int splashCooldown;

    public PotionPlan plan(
        boolean inCombat,
        boolean inNether,
        boolean hasFireResistance,
        boolean hasStrength,
        boolean hasSpeed,
        double distanceToTarget,
        int nearbyHostiles,
        int fireResistancePotions,
        int strengthPotions,
        int speedPotions,
        int splashPotions
    ) {
        if (!inCombat) {
            return PotionPlan.none("potion:no_combat");
        }
        if (inNether && !hasFireResistance && this.drinkCooldown <= 0 && fireResistancePotions > 0) {
            return new PotionPlan(true, false, "fire_resistance_potion", "combat:potion:fire_resistance");
        }
        if (!hasStrength && this.drinkCooldown <= 0 && strengthPotions > 0 && nearbyHostiles >= 2) {
            return new PotionPlan(true, false, "strength_potion", "combat:potion:strength");
        }
        if (!hasSpeed && this.drinkCooldown <= 0 && speedPotions > 0 && distanceToTarget > 8.0D) {
            return new PotionPlan(true, false, "speed_potion", "combat:potion:speed");
        }
        if (this.splashCooldown <= 0 && splashPotions > 0 && nearbyHostiles >= GROUP_MOB_THRESHOLD) {
            return new PotionPlan(true, true, "splash_potion", "combat:potion:splash");
        }
        return PotionPlan.none("combat:potion:idle");
    }

    public String tick(CompanionEntity companion) {
        try {
            if (this.drinkCooldown > 0) this.drinkCooldown--;
            if (this.splashCooldown > 0) this.splashCooldown--;

            if (companion.getTarget() == null) {
                return "potion:no_combat";
            }

            boolean inNether = companion.getWorld().getDimension().ultrawarm();
            if (inNether && !companion.hasStatusEffect(StatusEffects.FIRE_RESISTANCE) && this.drinkCooldown <= 0) {
                this.drinkCooldown = POTION_COOLDOWN_TICKS;
                return "potion:suggest:fire_resistance";
            }

            if (!companion.hasStatusEffect(StatusEffects.STRENGTH) && this.drinkCooldown <= 0) {
                this.drinkCooldown = POTION_COOLDOWN_TICKS;
                return "potion:suggest:strength";
            }

            if (!companion.hasStatusEffect(StatusEffects.SPEED) && this.drinkCooldown <= 0) {
                double dist = companion.distanceTo(companion.getTarget());
                if (dist > 8.0D) {
                    this.drinkCooldown = POTION_COOLDOWN_TICKS;
                    return "potion:suggest:speed:kiting";
                }
            }

            if (this.splashCooldown <= 0) {
                int nearbyHostiles = countNearbyHostiles(companion);
                if (nearbyHostiles >= GROUP_MOB_THRESHOLD) {
                    this.splashCooldown = SPLASH_COOLDOWN_TICKS;
                    return "potion:suggest:splash:group_" + nearbyHostiles;
                }
            }

            return "potion:idle";
        } catch (Exception e) {
            return "potion:error";
        }
    }

    public String execute(CompanionEntity companion, PotionPlan plan) {
        if (companion == null || plan == null || !plan.shouldUse()) {
            return "combat:potion:idle";
        }
        if (plan.splash()) {
            this.splashCooldown = SPLASH_COOLDOWN_TICKS;
        } else {
            this.drinkCooldown = POTION_COOLDOWN_TICKS;
        }
        ItemStack potion = companion.getInventoryController().extractMatchingStacks(plan.inventoryTarget(), 1).stream().findFirst().orElse(ItemStack.EMPTY);
        if (potion.isEmpty()) {
            return "combat:potion:missing";
        }
        companion.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, potion.copy());
        companion.setCurrentHand(Hand.MAIN_HAND);
        companion.swingHand(Hand.MAIN_HAND);
        applyPotionEffect(companion, plan.inventoryTarget());
        companion.clearActiveItem();
        return plan.summaryCode();
    }

    private int countNearbyHostiles(CompanionEntity companion) {
        return (int) companion.getWorld().getOtherEntities(companion,
            companion.getBoundingBox().expand(8.0D),
            e -> e instanceof net.minecraft.entity.mob.HostileEntity).size();
    }

    private static void applyPotionEffect(CompanionEntity companion, String inventoryTarget) {
        String target = inventoryTarget == null ? "" : inventoryTarget;
        if (target.contains("fire_resistance")) {
            companion.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 90, 0));
            return;
        }
        if (target.contains("strength")) {
            companion.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 90, 0));
            return;
        }
        if (target.contains("speed")) {
            companion.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 90, 0));
            return;
        }
        if (target.contains("splash")) {
            companion.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 20 * 20, 0));
        }
    }

    public boolean hasPotionInventory(CompanionEntity companion) {
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        ItemStack offHand = companion.getStackInHand(Hand.OFF_HAND);
        return mainHand.getItem() == Items.POTION || offHand.getItem() == Items.POTION
            || mainHand.getItem() == Items.SPLASH_POTION || offHand.getItem() == Items.SPLASH_POTION;
    }

    public void resetCooldowns() {
        this.drinkCooldown = 0;
        this.splashCooldown = 0;
    }

    public record PotionPlan(boolean shouldUse, boolean splash, String inventoryTarget, String summaryCode) {
        public static PotionPlan none(String summaryCode) {
            return new PotionPlan(false, false, "", summaryCode);
        }
    }
}
