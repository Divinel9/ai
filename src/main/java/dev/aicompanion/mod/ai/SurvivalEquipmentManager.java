package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;

public final class SurvivalEquipmentManager {
    private static final int LOW_DURABILITY_THRESHOLD = 20;
    private static final int CRITICAL_DURABILITY_THRESHOLD = 5;
    private static final int TICK_INTERVAL = 40;
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "equipment:skip";
            }

            String durabilityWarning = checkDurability(companion);
            if (durabilityWarning != null) {
                return durabilityWarning;
            }

            return "equipment:ok";
        } catch (Exception e) {
            return "equipment:error";
        }
    }

    private String checkDurability(CompanionEntity companion) {
        EquipmentSlot[] armorSlots = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        for (EquipmentSlot slot : armorSlots) {
            ItemStack armor = companion.getEquippedStack(slot);
            if (!armor.isEmpty() && armor.isDamageable()) {
                int remaining = armor.getMaxDamage() - armor.getDamage();
                if (remaining <= CRITICAL_DURABILITY_THRESHOLD) {
                    return "equipment:critical:" + slot.getName() + ":remaining=" + remaining;
                }
                if (remaining <= LOW_DURABILITY_THRESHOLD) {
                    return "equipment:warn:" + slot.getName() + ":remaining=" + remaining;
                }
            }
        }

        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (!mainHand.isEmpty() && mainHand.isDamageable()) {
            int remaining = mainHand.getMaxDamage() - mainHand.getDamage();
            if (remaining <= CRITICAL_DURABILITY_THRESHOLD) {
                return "equipment:critical:weapon:remaining=" + remaining;
            }
            if (remaining <= LOW_DURABILITY_THRESHOLD) {
                return "equipment:warn:weapon:remaining=" + remaining;
            }
        }

        return null;
    }

    public boolean hasWeapon(CompanionEntity companion) {
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        return mainHand.getItem() instanceof SwordItem || mainHand.getItem() instanceof AxeItem;
    }

    public boolean hasArmor(CompanionEntity companion) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!companion.getEquippedStack(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public int getArmorDurabilityPercent(CompanionEntity companion) {
        int totalMax = 0;
        int totalRemaining = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = companion.getEquippedStack(slot);
            if (!stack.isEmpty() && stack.isDamageable()) {
                totalMax += stack.getMaxDamage();
                totalRemaining += stack.getMaxDamage() - stack.getDamage();
            }
        }
        return totalMax > 0 ? (int) ((double) totalRemaining / totalMax * 100.0D) : 0;
    }
}
