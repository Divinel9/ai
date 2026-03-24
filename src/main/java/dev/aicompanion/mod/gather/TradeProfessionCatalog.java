package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Map;

final class TradeProfessionCatalog {
    static final int PROFESSION_COUNT = 13;
    private static final Map<String, List<String>> CATALOG = Map.ofEntries(
        Map.entry("farmer", List.of("wheat", "carrot", "potato", "bread")),
        Map.entry("librarian", List.of("enchanted_book", "bookshelf", "lantern")),
        Map.entry("toolsmith", List.of("iron_pickaxe", "diamond_pickaxe")),
        Map.entry("weaponsmith", List.of("iron_sword", "diamond_sword")),
        Map.entry("armorer", List.of("iron_chestplate", "diamond_chestplate")),
        Map.entry("cleric", List.of("redstone", "glowstone", "ender_pearl")),
        Map.entry("butcher", List.of("cooked_porkchop", "cooked_chicken", "rabbit_stew")),
        Map.entry("leatherworker", List.of("leather", "saddle", "item_frame")),
        Map.entry("shepherd", List.of("white_wool", "light_gray_wool", "painting")),
        Map.entry("fletcher", List.of("arrow", "bow", "crossbow")),
        Map.entry("cartographer", List.of("map", "item_frame", "banner_pattern")),
        Map.entry("mason", List.of("brick", "quartz_block", "terracotta")),
        Map.entry("fisherman", List.of("cod", "campfire", "boat"))
    );

    List<String> itemsFor(String profession) {
        return CATALOG.getOrDefault(normalize(profession), List.of());
    }

    String emitCode(String profession) {
        return "trade:profession:type=" + normalize(profession) + ":items=" + itemsFor(profession).size();
    }

    List<String> rankProfessions(List<String> professions) {
        if (professions == null) {
            return List.of();
        }
        return professions.stream()
            .map(this::normalize)
            .sorted(java.util.Comparator.comparingInt((String profession) -> itemsFor(profession).size()).reversed())
            .limit(PROFESSION_COUNT)
            .toList();
    }

    int levelTradeCount(String profession, int level) {
        List<String> items = itemsFor(profession);
        if (items.isEmpty()) {
            return 0;
        }
        int normalizedLevel = Math.max(1, Math.min(5, level));
        return Math.min(items.size(), Math.max(1, normalizedLevel));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
