package dev.aicompanion.mod.util;

import java.util.Locale;
import java.util.Set;

/**
 * Centralised item classification helpers.
 * <p>
 * Note: Item.getFoodComponent() cannot be used at compile-time outside the
 * registry lifecycle, so we keep a manually-maintained exhaustive set of all
 * vanilla Minecraft food item IDs (path-only, no namespace).
 * All callers should use {@link #isFood(String)} instead of scattering
 * string-fragment checks across the codebase.
 */
public final class ItemClassification {

    private ItemClassification() {}

    /**
     * Exhaustive set of vanilla food item IDs (path portion only, lower-case).
     * Update when new food items are added by Minecraft or relevant mods.
     */
    public static final Set<String> KNOWN_FOOD_IDS = Set.of(
        "apple",
        "baked_potato",
        "beef",
        "beetroot",
        "beetroot_soup",
        "bread",
        "cake",
        "carrot",
        "chicken",
        "chorus_fruit",
        "cod",
        "cooked_beef",
        "cooked_chicken",
        "cooked_cod",
        "cooked_mutton",
        "cooked_porkchop",
        "cooked_rabbit",
        "cooked_salmon",
        "cookie",
        "dried_kelp",
        "enchanted_golden_apple",
        "glow_berries",
        "golden_apple",
        "golden_carrot",
        "honey_bottle",
        "melon_slice",
        "mushroom_stew",
        "mutton",
        "porkchop",
        "potato",
        "pufferfish",
        "pumpkin_pie",
        "rabbit",
        "rabbit_stew",
        "raw_beef",
        "raw_chicken",
        "raw_cod",
        "raw_mutton",
        "raw_porkchop",
        "raw_rabbit",
        "raw_salmon",
        "rotten_flesh",
        "salmon",
        "spider_eye",
        "suspicious_stew",
        "sweet_berries",
        "tropical_fish"
    );

    /**
     * Returns true if the given item ID (path-only, with or without namespace)
     * represents a food item.
     *
     * @param itemId item identifier — may include "minecraft:" prefix or not
     */
    public static boolean isFood(String itemId) {
        if (itemId == null || itemId.isBlank()) return false;
        String path = itemId.toLowerCase(Locale.ROOT);
        // Strip namespace prefix if present
        int colon = path.lastIndexOf(':');
        if (colon >= 0) path = path.substring(colon + 1);
        return KNOWN_FOOD_IDS.contains(path);
    }
}
