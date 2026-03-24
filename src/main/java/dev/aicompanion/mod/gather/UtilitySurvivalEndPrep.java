package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalEndPrep {
    static final int ENDER_PEARL_MIN = 16;
    static final int BLOCKS_MIN = 64;

    String prepareEndExpedition(Map<String, Integer> inventory) {
        int pearls = count(inventory, "ender_pearl");
        int eyes = count(inventory, "eye_of_ender");
        int pumpkins = count(inventory, "carved_pumpkin");
        int missing = 0;
        if (pearls < ENDER_PEARL_MIN) { missing++; }
        if (pumpkins <= 0) { missing++; }
        String status = missing > 0 ? "prep_more" : "ready";
        return "survival:end_prep:pearls=" + pearls + ":eyes=" + eyes + ":pumpkin=" + pumpkins + ":status=" + status;
    }

    String prepareEndExpedition(Map<String, Integer> inventory, String context, int failureCount) {
        int pearls = count(inventory, "ender_pearl");
        int eyes = count(inventory, "eye_of_ender");
        int pumpkins = count(inventory, "carved_pumpkin");
        int blocks = count(inventory, "cobblestone") + count(inventory, "dirt") + count(inventory, "end_stone");
        int missing = 0;
        if (pearls < ENDER_PEARL_MIN) {
            missing++;
        }
        if (pumpkins <= 0) {
            missing++;
        }
        if (blocks < BLOCKS_MIN) {
            missing++;
        }
        String status = missing > 0 ? "prep_more" : "ready";
        String normalizedContext = normalize(context);
        return "survival:end_prep:pearls="
            + pearls
            + ":eyes="
            + eyes
            + ":pumpkin="
            + pumpkins
            + ":blocks="
            + blocks
            + ":status="
            + status
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + prepMode(normalizedContext, status)
            + ":focus="
            + prepFocus(normalizedContext, pearls, pumpkins, blocks);
    }

    private int count(Map<String, Integer> inventory, String key) {
        return inventory == null ? 0 : Math.max(0, inventory.getOrDefault(key, 0));
    }

    private String prepMode(String context, String status) {
        if ("prep_more".equals(status) || containsAny(context, "critical", "unsafe", "danger", "end")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "ready";
    }

    private String prepFocus(String context, int pearls, int pumpkins, int blocks) {
        if (pearls < ENDER_PEARL_MIN) {
            return "pearls";
        }
        if (pumpkins <= 0) {
            return "pumpkin";
        }
        if (blocks < BLOCKS_MIN) {
            return "bridging";
        }
        if (containsAny(context, "dragon", "enderman", "void")) {
            return "end";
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
