package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public final class InventoryEquipmentSelector {
    // TODO: Replace hardcoded WEAPON_DAMAGE/ARMOR_DEFENSE/PICKAXE_TIER with attribute-based lookups.
    // Use item.getAttributeModifiers() to read attack damage, armor values at runtime.
    private static final Map<Item, Integer> WEAPON_DAMAGE = Map.ofEntries(
        Map.entry(Items.NETHERITE_SWORD, 8), Map.entry(Items.DIAMOND_SWORD, 7),
        Map.entry(Items.IRON_SWORD, 6), Map.entry(Items.STONE_SWORD, 5),
        Map.entry(Items.GOLDEN_SWORD, 4), Map.entry(Items.WOODEN_SWORD, 4),
        Map.entry(Items.NETHERITE_AXE, 10), Map.entry(Items.DIAMOND_AXE, 9),
        Map.entry(Items.IRON_AXE, 9), Map.entry(Items.STONE_AXE, 9),
        Map.entry(Items.BOW, 6), Map.entry(Items.CROSSBOW, 7), Map.entry(Items.TRIDENT, 9)
    );
    private static final Map<Item, Integer> ARMOR_DEFENSE = Map.ofEntries(
        Map.entry(Items.NETHERITE_HELMET, 3), Map.entry(Items.DIAMOND_HELMET, 3),
        Map.entry(Items.IRON_HELMET, 2), Map.entry(Items.GOLDEN_HELMET, 2),
        Map.entry(Items.LEATHER_HELMET, 1), Map.entry(Items.CHAINMAIL_HELMET, 2),
        Map.entry(Items.NETHERITE_CHESTPLATE, 8), Map.entry(Items.DIAMOND_CHESTPLATE, 8),
        Map.entry(Items.IRON_CHESTPLATE, 6), Map.entry(Items.GOLDEN_CHESTPLATE, 5),
        Map.entry(Items.LEATHER_CHESTPLATE, 3), Map.entry(Items.CHAINMAIL_CHESTPLATE, 5),
        Map.entry(Items.NETHERITE_LEGGINGS, 6), Map.entry(Items.DIAMOND_LEGGINGS, 6),
        Map.entry(Items.IRON_LEGGINGS, 5), Map.entry(Items.GOLDEN_LEGGINGS, 3),
        Map.entry(Items.LEATHER_LEGGINGS, 2), Map.entry(Items.CHAINMAIL_LEGGINGS, 4),
        Map.entry(Items.NETHERITE_BOOTS, 3), Map.entry(Items.DIAMOND_BOOTS, 3),
        Map.entry(Items.IRON_BOOTS, 2), Map.entry(Items.GOLDEN_BOOTS, 1),
        Map.entry(Items.LEATHER_BOOTS, 1), Map.entry(Items.CHAINMAIL_BOOTS, 1)
    );
    private static final Map<Item, Integer> PICKAXE_TIER = Map.of(
        Items.NETHERITE_PICKAXE, 5, Items.DIAMOND_PICKAXE, 4, Items.IRON_PICKAXE, 3,
        Items.STONE_PICKAXE, 2, Items.GOLDEN_PICKAXE, 1, Items.WOODEN_PICKAXE, 0
    );

    public record EquipmentChoice(Item item, int score, String statusCode) {}

    public EquipmentChoice bestWeapon(List<Item> available) {
        if (available == null || available.isEmpty()) {
            return new EquipmentChoice(null, 0, "equipment:weapon:none");
        }
        try {
            return available.stream()
                .filter(WEAPON_DAMAGE::containsKey)
                .max(Comparator.comparingInt(i -> WEAPON_DAMAGE.getOrDefault(i, 0)))
                .map(i -> new EquipmentChoice(i, WEAPON_DAMAGE.get(i), "equipment:weapon:selected=" + itemName(i)))
                .orElse(new EquipmentChoice(null, 0, "equipment:weapon:none"));
        } catch (Exception e) {
            return new EquipmentChoice(null, 0, "equipment:weapon:error");
        }
    }

    public EquipmentChoice bestPickaxe(List<Item> available) {
        if (available == null || available.isEmpty()) {
            return new EquipmentChoice(null, 0, "equipment:pickaxe:none");
        }
        try {
            return available.stream()
                .filter(PICKAXE_TIER::containsKey)
                .max(Comparator.comparingInt(i -> PICKAXE_TIER.getOrDefault(i, 0)))
                .map(i -> new EquipmentChoice(i, PICKAXE_TIER.get(i), "equipment:pickaxe:selected=" + itemName(i)))
                .orElse(new EquipmentChoice(null, 0, "equipment:pickaxe:none"));
        } catch (Exception e) {
            return new EquipmentChoice(null, 0, "equipment:pickaxe:error");
        }
    }

    public EquipmentChoice bestToolForTask(List<Item> available, String task) {
        if (available == null || task == null) {
            return new EquipmentChoice(null, 0, "equipment:tool:none");
        }
        try {
            String normalized = task.toLowerCase(Locale.ROOT);
            if (normalized.contains("mine") || normalized.contains("dig") || normalized.contains("ore")) {
                return bestPickaxe(available);
            }
            if (normalized.contains("chop") || normalized.contains("wood") || normalized.contains("tree")) {
                return bestOfType(available, "axe");
            }
            if (normalized.contains("farm") || normalized.contains("till") || normalized.contains("harvest")) {
                return bestOfType(available, "hoe");
            }
            if (normalized.contains("clear") || normalized.contains("dirt") || normalized.contains("sand")) {
                return bestOfType(available, "shovel");
            }
            if (normalized.contains("fight") || normalized.contains("combat") || normalized.contains("attack")) {
                return bestWeapon(available);
            }
            return new EquipmentChoice(null, 0, "equipment:tool:unknown_task=" + normalized);
        } catch (Exception e) {
            return new EquipmentChoice(null, 0, "equipment:tool:error");
        }
    }

    public boolean shouldUseShield(List<Item> available, boolean facingRangedEnemy) {
        if (available == null) {
            return false;
        }
        return facingRangedEnemy && available.contains(Items.SHIELD);
    }

    public int totalArmorDefense(List<Item> equipped) {
        if (equipped == null || equipped.isEmpty()) {
            return 0;
        }
        return equipped.stream()
            .mapToInt(i -> ARMOR_DEFENSE.getOrDefault(i, 0))
            .sum();
    }

    private EquipmentChoice bestOfType(List<Item> available, String toolType) {
        Optional<Item> best = available.stream()
            .filter(i -> itemName(i).contains(toolType))
            .max(Comparator.comparingInt(i -> tierFromName(itemName(i))));
        return best.map(i -> new EquipmentChoice(i, tierFromName(itemName(i)),
                "equipment:tool:selected=" + itemName(i)))
            .orElse(new EquipmentChoice(null, 0, "equipment:tool:none_" + toolType));
    }

    private static int tierFromName(String name) {
        if (name.contains("netherite")) return 5;
        if (name.contains("diamond")) return 4;
        if (name.contains("iron")) return 3;
        if (name.contains("stone")) return 2;
        if (name.contains("golden")) return 1;
        return 0;
    }

    private static String itemName(Item item) {
        try {
            return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        } catch (Exception e) {
            return "";
        }
    }
}
