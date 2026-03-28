package dev.aicompanion.mod.combat.strategy;

import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

public final class WeaponSelector {
    public static final String UNDEAD_WEAPON_PREFERENCE = "axe";
    public static final String SPIDER_WEAPON_PREFERENCE = "sword";
    public static final String RANGED_WEAPON_PREFERENCE = "bow";
    public static final long WEAPON_SWITCH_COOLDOWN_TICKS = 20L;
    public static final double LOW_DURABILITY_THRESHOLD_PCT = 0.1D;
    public static final double BOSS_BOW_PRIORITY = 0.9D;
    public static final double BOSS_SWORD_PRIORITY = 0.8D;
    static final double DURABILITY_LOW_THRESHOLD = LOW_DURABILITY_THRESHOLD_PCT;

    public ItemStack selectBestWeapon(LivingEntity target, List<ItemStack> weapons) {
        if (weapons == null || weapons.isEmpty()) {
            return ItemStack.EMPTY;
        }
        String targetName = target == null ? "" : target.getType().toString().toLowerCase();
        return weapons.stream()
            .filter(stack -> remainingDurability(stack) > DURABILITY_LOW_THRESHOLD)
            .max(Comparator.comparingInt(stack -> scoreItemName(stack.getItem().toString(), targetName)))
            .orElse(weapons.isEmpty() ? ItemStack.EMPTY : weapons.getFirst());
    }

    public ItemStack selectWeaponForEnemy(String enemyType, List<ItemStack> availableWeapons) {
        if (availableWeapons == null || availableWeapons.isEmpty()) {
            return ItemStack.EMPTY;
        }
        String selectedName = selectBestWeaponName(
            enemyType,
            availableWeapons.stream()
                .map(stack -> new WeaponOption(stack == null ? "" : stack.getItem().toString(), remainingDurability(stack)))
                .toList()
        );
        return availableWeapons.stream()
            .filter(stack -> selectedName.equals(stack.getItem().toString()))
            .findFirst()
            .orElse(availableWeapons.isEmpty() ? ItemStack.EMPTY : availableWeapons.getFirst());
    }

    public String selectBestWeaponName(String targetName, List<WeaponOption> weapons) {
        if (weapons == null || weapons.isEmpty()) {
            return "";
        }
        String resolvedTarget = targetName == null ? "" : targetName.toLowerCase();
        return weapons.stream()
            .filter(option -> option != null && option.durabilityRatio() > DURABILITY_LOW_THRESHOLD)
            .max(Comparator.comparingInt(option -> scoreItemName(option.itemName(), resolvedTarget)))
            .orElse(weapons.isEmpty() ? new WeaponOption("", 0) : weapons.getFirst())
            .itemName();
    }

    public boolean canSwitchWeapon(long lastSwitchTick, long currentTick) {
        return currentTick - lastSwitchTick >= WEAPON_SWITCH_COOLDOWN_TICKS;
    }

    public boolean shouldSwitchDueToLowDurability(ItemStack currentWeapon) {
        return remainingDurability(currentWeapon) <= LOW_DURABILITY_THRESHOLD_PCT;
    }

    public String selectBossWeapon(String bossType) {
        String normalized = bossType == null ? "" : bossType.toLowerCase();
        if (normalized.contains("wither")) {
            return "bow";
        }
        if (normalized.contains("dragon")) {
            return "sword";
        }
        if (normalized.contains("warden")) {
            return "none";
        }
        return RANGED_WEAPON_PREFERENCE;
    }

    private int scoreItemName(String itemName, String targetName) {
        String name = itemName == null ? "" : itemName.toLowerCase();
        String target = targetName == null ? "" : targetName.toLowerCase();
        // Skeleton prefers bow (ranged) over axe
        if (target.contains("skeleton")) {
            if (name.contains(RANGED_WEAPON_PREFERENCE)) {
                return 100;
            }
        }
        if (target.contains("zombie") || target.contains("undead")) {
            if (name.contains(UNDEAD_WEAPON_PREFERENCE)) {
                return 100;
            }
            if (name.contains(RANGED_WEAPON_PREFERENCE)) {
                return 60;
            }
        }
        if (target.contains("spider")) {
            if (name.contains(SPIDER_WEAPON_PREFERENCE)) {
                return 100;
            }
        }
        if (target.contains("witch") || target.contains("blaze") || target.contains("phantom")) {
            if (name.contains(RANGED_WEAPON_PREFERENCE)) {
                return 100;
            }
        }
        if (target.contains("creeper")) {
            if (name.contains(RANGED_WEAPON_PREFERENCE)) {
                return 95;
            }
            if (name.contains("sword")) {
                return 40;
            }
        }
        if (target.contains("armored")) {
            return name.contains("axe") ? 90 : 20;
        }
        if (name.contains("sword")) {
            return 80;
        }
        return 10;
    }

    private double remainingDurability(ItemStack stack) {
        if (stack == null || stack.getMaxDamage() <= 0) {
            return 1.0D;
        }
        return 1.0D - (stack.getDamage() / (double) stack.getMaxDamage());
    }

    public record WeaponOption(String itemName, double durabilityRatio) {
    }
}
