package dev.aicompanion.mod.combat.strategy;

import java.util.Comparator;
import java.util.List;
import net.minecraft.item.ItemStack;

public final class CombatInventoryManager {
    public static final double ARMOR_SCORE_WEIGHT_DEFENSE = 1.0D;
    public static final double ARMOR_SCORE_WEIGHT_DURABILITY = 0.3D;
    public static final double PROTECTION_ENCHANT_BONUS = 2.0D;
    public static final double FIRE_PROTECTION_BONUS = 1.5D;
    private static final int SLOT_SWORD = 0;
    private static final int SLOT_BOW = 1;
    private static final int SLOT_SHIELD = 2;
    private static final int SLOT_POTION = 3;
    private static final int MIN_RANGED_ARROWS = 4;
    private int bestWeaponSlot = SLOT_SWORD;

    public List<ItemStack> prioritizeInventory(List<ItemStack> items) {
        if (items == null) {
            return List.of();
        }
        return items.stream()
            .sorted(Comparator.comparingInt((ItemStack stack) -> valueScore(stack)).reversed())
            .toList();
    }

    public List<ItemStack> equipBestArmor(List<ItemStack> inventory) {
        if (inventory == null) {
            return List.of();
        }
        return inventory.stream()
            .filter(this::isArmor)
            .sorted(Comparator.comparingDouble(this::calculateArmorScore).reversed())
            .limit(4)
            .toList();
    }

    public List<String> prioritizeInventoryNames(List<String> itemNames) {
        if (itemNames == null) {
            return List.of();
        }
        return itemNames.stream()
            .sorted(Comparator.comparingInt((String itemName) -> valueScore(itemName)).reversed())
            .toList();
    }

    public double calculateArmorScore(ItemStack armorPiece) {
        if (armorPiece == null) {
            return 0.0D;
        }
        String name = armorPiece.getItem().toString().toLowerCase();
        double defense = armorDefense(name);
        double durability = remainingDurability(armorPiece);
        double enchantmentBonus = enchantmentBonus(name);
        return defense * ARMOR_SCORE_WEIGHT_DEFENSE
            + durability * ARMOR_SCORE_WEIGHT_DURABILITY
            + enchantmentBonus;
    }

    public List<String> prioritizeInventory(boolean hasSword, boolean hasBow, boolean hasShield, boolean hasPotion, int arrowCount) {
        List<String> prioritized = new java.util.ArrayList<>();
        if (hasBow && arrowCount >= MIN_RANGED_ARROWS) {
            prioritized.add("bow");
            this.bestWeaponSlot = SLOT_BOW;
        }
        if (hasSword) {
            prioritized.add("sword");
            if (this.bestWeaponSlot != SLOT_BOW) {
                this.bestWeaponSlot = SLOT_SWORD;
            }
        }
        if (hasShield) {
            prioritized.add("shield");
        }
        if (hasPotion) {
            prioritized.add("potion");
        }
        if (prioritized.isEmpty()) {
            this.bestWeaponSlot = SLOT_SWORD;
        }
        return List.copyOf(prioritized);
    }

    public int getBestWeaponSlot() {
        return this.bestWeaponSlot;
    }

    private int valueScore(ItemStack stack) {
        String name = stack == null ? "" : stack.getItem().toString().toLowerCase();
        return valueScore(name);
    }

    private int valueScore(String itemName) {
        String name = itemName == null ? "" : itemName.toLowerCase();
        if (name.contains("diamond")) return 100;
        if (name.contains("sword") || name.contains("bow")) return 80;
        if (name.contains("dirt")) return 1;
        return 10;
    }

    private boolean isArmor(ItemStack stack) {
        String name = stack == null ? "" : stack.getItem().toString().toLowerCase();
        return name.contains("helmet")
            || name.contains("chestplate")
            || name.contains("leggings")
            || name.contains("boots");
    }

    private double armorDefense(String name) {
        if (name.contains("netherite")) return 10.0D;
        if (name.contains("diamond")) return 8.0D;
        if (name.contains("iron")) return 6.0D;
        if (name.contains("gold")) return 4.0D;
        if (name.contains("chainmail")) return 3.0D;
        if (name.contains("leather")) return 2.0D;
        return 1.0D;
    }

    private double enchantmentBonus(String name) {
        double bonus = 0.0D;
        if (name.contains("protection")) {
            bonus += PROTECTION_ENCHANT_BONUS;
        }
        if (name.contains("fire_protection") || name.contains("fireprotection")) {
            bonus += FIRE_PROTECTION_BONUS;
        }
        return bonus;
    }

    private double remainingDurability(ItemStack stack) {
        if (stack == null || stack.getMaxDamage() <= 0) {
            return 1.0D;
        }
        return 1.0D - (stack.getDamage() / (double) stack.getMaxDamage());
    }
}
