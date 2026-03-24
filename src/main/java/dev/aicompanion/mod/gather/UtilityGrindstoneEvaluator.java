package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class UtilityGrindstoneEvaluator {
    static final int GRINDSTONE_XP_BASE = 5;
    static final int CURSE_BONUS = 6;
    static final int VALUABLE_ENCHANT_PENALTY = 4;

    boolean shouldDisenchant(String itemType, List<String> enchantments) {
        List<String> safeEnchantments = enchantments == null ? List.of() : enchantments;
        boolean hasCurse = safeEnchantments.stream().map(this::normalize).anyMatch(name -> name.contains("curse"));
        boolean hasValuable = safeEnchantments.stream().map(this::normalize).anyMatch(name -> name.contains("mending") || name.contains("silk_touch"));
        return hasCurse || (getXpValue(safeEnchantments) >= GRINDSTONE_XP_BASE + 3 && !hasValuable && !normalize(itemType).contains("mending"));
    }

    int getXpValue(List<String> enchantments) {
        List<String> safeEnchantments = enchantments == null ? List.of() : enchantments;
        int bonus = 0;
        for (String enchantment : safeEnchantments) {
            String normalized = normalize(enchantment);
            bonus += normalized.contains("curse") ? CURSE_BONUS : 3;
            if (normalized.contains("mending") || normalized.contains("silk_touch")) {
                bonus -= VALUABLE_ENCHANT_PENALTY;
            }
        }
        return Math.max(0, GRINDSTONE_XP_BASE + bonus);
    }

    String evaluateDisenchant(String itemType, List<String> enchantments) {
        List<String> safeEnchantments = enchantments == null ? List.of() : enchantments;
        int xp = getXpValue(safeEnchantments);
        String action = safeEnchantments.size() >= 2 ? "disenchant" : "keep";
        return "utility:grindstone:item="
            + normalize(itemType)
            + ":xp="
            + xp
            + ":action="
            + action;
    }

    String emitCode(String itemType, int xp, boolean worth) {
        return "utility:grindstone:item=" + normalize(itemType) + ":xp=" + Math.max(0, xp) + ":worth=" + worth;
    }

    String emitCode(String itemType, int xp, boolean worth, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:grindstone:item=" + normalize(itemType)
            + ":xp=" + Math.max(0, xp)
            + ":worth=" + worth
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + grindstoneMode(worth, normalizedContext)
            + ":focus=" + grindstoneFocus(normalizedContext);
    }

    private String grindstoneMode(boolean worth, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return worth ? "disenchant" : "keep";
    }

    private String grindstoneFocus(String context) {
        if (containsAny(context, "repair", "enchant", "grindstone")) {
            return "maintenance";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "grindstone";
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
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
