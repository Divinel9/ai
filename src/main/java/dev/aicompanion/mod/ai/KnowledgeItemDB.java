package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

// TODO: Replace hardcoded ITEMS map with registry-based lookup using Registries.ITEM iteration.
// Food values can be obtained from Item.getFoodComponent(), durability from Item.getMaxDamage(),
// attack damage from item attributes. Rarity/category can use item tags (e.g., #minecraft:tools, #minecraft:food).
public final class KnowledgeItemDB {
    private static final Map<String, ItemInfo> ITEMS = new HashMap<>();

    static {
        add("wooden_sword", new ItemInfo("wooden_sword", 59, 4, 0, "common", "weapon"));
        add("stone_sword", new ItemInfo("stone_sword", 131, 5, 0, "common", "weapon"));
        add("iron_sword", new ItemInfo("iron_sword", 250, 6, 0, "common", "weapon"));
        add("diamond_sword", new ItemInfo("diamond_sword", 1561, 7, 0, "rare", "weapon"));
        add("netherite_sword", new ItemInfo("netherite_sword", 2031, 8, 0, "epic", "weapon"));
        add("wooden_pickaxe", new ItemInfo("wooden_pickaxe", 59, 2, 0, "common", "tool"));
        add("stone_pickaxe", new ItemInfo("stone_pickaxe", 131, 3, 0, "common", "tool"));
        add("iron_pickaxe", new ItemInfo("iron_pickaxe", 250, 4, 0, "common", "tool"));
        add("diamond_pickaxe", new ItemInfo("diamond_pickaxe", 1561, 5, 0, "rare", "tool"));
        add("netherite_pickaxe", new ItemInfo("netherite_pickaxe", 2031, 6, 0, "epic", "tool"));
        add("bow", new ItemInfo("bow", 384, 0, 0, "common", "weapon"));
        add("crossbow", new ItemInfo("crossbow", 465, 0, 0, "common", "weapon"));
        add("trident", new ItemInfo("trident", 250, 9, 0, "rare", "weapon"));
        add("shield", new ItemInfo("shield", 336, 0, 0, "common", "armor"));
        add("elytra", new ItemInfo("elytra", 432, 0, 0, "epic", "equipment"));
        add("totem_of_undying", new ItemInfo("totem_of_undying", 0, 0, 0, "epic", "equipment"));
        add("apple", new ItemInfo("apple", 0, 0, 4, "common", "food"));
        add("golden_apple", new ItemInfo("golden_apple", 0, 0, 4, "rare", "food"));
        add("enchanted_golden_apple", new ItemInfo("enchanted_golden_apple", 0, 0, 4, "epic", "food"));
        add("cooked_beef", new ItemInfo("cooked_beef", 0, 0, 8, "common", "food"));
        add("cooked_porkchop", new ItemInfo("cooked_porkchop", 0, 0, 8, "common", "food"));
        add("bread", new ItemInfo("bread", 0, 0, 5, "common", "food"));
        add("golden_carrot", new ItemInfo("golden_carrot", 0, 0, 6, "common", "food"));
        add("cooked_chicken", new ItemInfo("cooked_chicken", 0, 0, 6, "common", "food"));
        add("baked_potato", new ItemInfo("baked_potato", 0, 0, 5, "common", "food"));
        add("suspicious_stew", new ItemInfo("suspicious_stew", 0, 0, 6, "common", "food"));
        add("diamond", new ItemInfo("diamond", 0, 0, 0, "rare", "material"));
        add("emerald", new ItemInfo("emerald", 0, 0, 0, "rare", "material"));
        add("netherite_ingot", new ItemInfo("netherite_ingot", 0, 0, 0, "epic", "material"));
        add("ender_pearl", new ItemInfo("ender_pearl", 0, 0, 0, "uncommon", "material"));
        add("blaze_rod", new ItemInfo("blaze_rod", 0, 0, 0, "uncommon", "material"));
        add("nether_star", new ItemInfo("nether_star", 0, 0, 0, "epic", "material"));
    }

    public Optional<ItemInfo> lookup(String itemName) {
        try {
            return Optional.ofNullable(ITEMS.get(itemName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeItemDB.lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<ItemInfo> getByCategory(String category) {
        try {
            String lower = category.toLowerCase(Locale.ROOT);
            List<ItemInfo> results = new ArrayList<>();
            for (ItemInfo item : ITEMS.values()) {
                if (item.category().equals(lower)) {
                    results.add(item);
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeItemDB.getByCategory failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<ItemInfo> getByRarity(String rarity) {
        try {
            String lower = rarity.toLowerCase(Locale.ROOT);
            List<ItemInfo> results = new ArrayList<>();
            for (ItemInfo item : ITEMS.values()) {
                if (item.rarity().equals(lower)) {
                    results.add(item);
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeItemDB.getByRarity failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<ItemInfo> getFoodItems() {
        try {
            return getByCategory("food");
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeItemDB.getFoodItems failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (ItemInfo item : ITEMS.values()) {
                if (item.name().contains(lower) || item.category().contains(lower) || item.rarity().contains(lower)) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("Item: ").append(item.name()).append(" (").append(item.rarity()).append(" ").append(item.category()).append(")");
                    if (item.durability() > 0) {
                        sb.append(" dur:").append(item.durability());
                    }
                    if (item.damage() > 0) {
                        sb.append(" dmg:").append(item.damage());
                    }
                    if (item.foodValue() > 0) {
                        sb.append(" food:").append(item.foodValue());
                    }
                    results.add(sb.toString());
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeItemDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int itemCount() {
        return ITEMS.size();
    }

    private static void add(String key, ItemInfo info) {
        ITEMS.put(key, info);
    }

    public record ItemInfo(String name, int durability, int damage, int foodValue, String rarity, String category) {}
}
