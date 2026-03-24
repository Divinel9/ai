package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;

public final class InventoryValueEstimator {
    static final int DIAMOND_VALUE = 1000;
    static final int NETHERITE_VALUE = 2000;
    static final int GOLD_VALUE = 300;
    static final int IRON_VALUE = 100;
    static final int STONE_VALUE = 5;
    static final int WOOD_VALUE = 2;
    static final int ENCHANTMENT_BONUS_PER_LEVEL = 200;

    private static final Map<Item, Integer> BASE_VALUES = Map.ofEntries(
        Map.entry(Items.NETHERITE_INGOT, NETHERITE_VALUE),
        Map.entry(Items.NETHERITE_SCRAP, NETHERITE_VALUE / 2),
        Map.entry(Items.DIAMOND, DIAMOND_VALUE),
        Map.entry(Items.EMERALD, 800),
        Map.entry(Items.GOLD_INGOT, GOLD_VALUE),
        Map.entry(Items.IRON_INGOT, IRON_VALUE),
        Map.entry(Items.LAPIS_LAZULI, 50),
        Map.entry(Items.REDSTONE, 30),
        Map.entry(Items.COAL, 10),
        Map.entry(Items.COBBLESTONE, STONE_VALUE),
        Map.entry(Items.OAK_PLANKS, WOOD_VALUE),
        Map.entry(Items.ELYTRA, 5000),
        Map.entry(Items.TOTEM_OF_UNDYING, 4000),
        Map.entry(Items.ENCHANTED_GOLDEN_APPLE, 3000),
        Map.entry(Items.GOLDEN_APPLE, 500),
        Map.entry(Items.GOLDEN_CARROT, 80),
        Map.entry(Items.COOKED_BEEF, 20),
        Map.entry(Items.BREAD, 15)
    );

    private static final Map<String, Integer> TIER_VALUES = Map.of(
        "netherite", NETHERITE_VALUE,
        "diamond", DIAMOND_VALUE,
        "golden", GOLD_VALUE,
        "iron", IRON_VALUE,
        "stone", STONE_VALUE * 3,
        "wooden", WOOD_VALUE * 2
    );

    public record ValueReport(int totalValue, int itemCount, String mostValuable, String statusCode) {}

    public int estimateValue(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        try {
            int base = baseValue(stack.getItem());
            int enchantBonus = enchantmentBonus(stack);
            int durabilityFactor = durabilityFactor(stack);
            return Math.max(1, (base + enchantBonus) * durabilityFactor / 100) * stack.getCount();
        } catch (Exception e) {
            return 0;
        }
    }

    public int estimateValue(Item item) {
        if (item == null) {
            return 0;
        }
        return baseValue(item);
    }

    public ValueReport evaluateInventory(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return new ValueReport(0, 0, "", "inventory:value:empty");
        }
        try {
            int totalValue = 0;
            int itemCount = 0;
            String mostValuable = "";
            int highestSingle = 0;
            for (Map.Entry<Item, Integer> entry : inventory.entrySet()) {
                int val = baseValue(entry.getKey()) * Math.max(0, entry.getValue());
                totalValue += val;
                itemCount += Math.max(0, entry.getValue());
                if (val > highestSingle) {
                    highestSingle = val;
                    mostValuable = itemName(entry.getKey());
                }
            }
            return new ValueReport(totalValue, itemCount, mostValuable,
                "inventory:value:total=" + totalValue + ":items=" + itemCount + ":top=" + mostValuable);
        } catch (Exception e) {
            return new ValueReport(0, 0, "", "inventory:value:error");
        }
    }

    public List<Item> sortByValue(Map<Item, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        return inventory.keySet().stream()
            .sorted(Comparator.comparingInt((Item i) -> -baseValue(i)))
            .toList();
    }

    public int foodValueBySaturation(Item item) {
        if (item == null) {
            return 0;
        }
        if (item == Items.GOLDEN_CARROT) return 95;
        if (item == Items.COOKED_BEEF) return 90;
        if (item == Items.COOKED_PORKCHOP) return 88;
        if (item == Items.COOKED_CHICKEN) return 75;
        if (item == Items.BREAD) return 60;
        if (item == Items.BAKED_POTATO) return 55;
        if (item == Items.CARROT) return 35;
        if (item == Items.APPLE) return 30;
        if (item == Items.ROTTEN_FLESH) return 5;
        return 0;
    }

    int baseValue(Item item) {
        Integer known = BASE_VALUES.get(item);
        if (known != null) {
            return known;
        }
        String name = itemName(item);
        for (Map.Entry<String, Integer> tier : TIER_VALUES.entrySet()) {
            if (name.contains(tier.getKey())) {
                return tier.getValue();
            }
        }
        return 1;
    }

    private int enchantmentBonus(ItemStack stack) {
        try {
            ItemEnchantmentsComponent enchants = stack.get(DataComponentTypes.ENCHANTMENTS);
            if (enchants == null || enchants.isEmpty()) {
                return 0;
            }
            return enchants.getSize() * ENCHANTMENT_BONUS_PER_LEVEL;
        } catch (Exception e) {
            return 0;
        }
    }

    private int durabilityFactor(ItemStack stack) {
        if (stack.getMaxDamage() <= 0) {
            return 100;
        }
        int remaining = stack.getMaxDamage() - stack.getDamage();
        return Math.max(10, remaining * 100 / stack.getMaxDamage());
    }

    private static String itemName(Item item) {
        try {
            return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
        } catch (Exception e) {
            return "";
        }
    }
}
