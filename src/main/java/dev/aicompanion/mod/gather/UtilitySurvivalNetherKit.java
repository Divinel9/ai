package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalNetherKit {
    static final int NETHER_FIRE_RESIST_POTIONS = 2;
    static final int OBSIDIAN_MIN = 10;

    String prepareNetherKit(Map<String, Integer> inventory) {
        { String __r = prepareNetherKit(inventory, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String prepareNetherKit(Map<String, Integer> inventory, String context, int failureCount) {
        int fireResist = count(inventory, "fire_resistance_potion");
        int blocks = count(inventory, "cobblestone") + count(inventory, "netherrack");
        int food = count(inventory, "bread") + count(inventory, "cooked_beef");
        int missing = 0;
        if (fireResist < NETHER_FIRE_RESIST_POTIONS) {
            missing++;
        }
        if (blocks < 32) {
            missing++;
        }
        if (food < 16) {
            missing++;
        }
        String normalizedContext = normalize(context);
        return "survival:nether_kit:missing="
            + missing
            + ":fire_resist="
            + fireResist
            + ":blocks="
            + blocks
            + ":food="
            + food
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + prepMode(normalizedContext, missing)
            + ":focus="
            + prepFocus(normalizedContext, fireResist, blocks, food);
    }

    private int count(Map<String, Integer> inventory, String key) {
        return inventory == null ? 0 : Math.max(0, inventory.getOrDefault(key, 0));
    }

    private String prepMode(String context, int missing) {
        if (missing >= 2 || containsAny(context, "critical", "unsafe", "danger", "nether")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return missing > 0 ? "prepare" : "ready";
    }

    private String prepFocus(String context, int fireResist, int blocks, int food) {
        if (fireResist < NETHER_FIRE_RESIST_POTIONS) {
            return "fire_resist";
        }
        if (blocks < 32) {
            return "blocks";
        }
        if (food < 16) {
            return "food";
        }
        if (containsAny(context, "lava", "portal", "piglin")) {
            return "nether";
        }
        return "loadout";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
