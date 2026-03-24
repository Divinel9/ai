package dev.aicompanion.mod.gather;

import java.util.Locale;

final class ResourceAcquisitionPlanner {
    static final String METHOD_MINE = "acquire.mine";
    static final String METHOD_CHOP = "acquire.chop";
    static final String METHOD_TRADE = "acquire.trade";
    static final String METHOD_CRAFT = "acquire.craft";

    String planAcquisition(String itemType, int quantity) {
        String normalized = itemType == null ? "" : itemType.trim().toLowerCase(Locale.ROOT);
        String method = switch (normalized) {
            case "coal", "iron_ingot", "iron_ore", "gold_ingot", "gold_ore", "diamond", "emerald" -> METHOD_MINE;
            case "oak_log", "spruce_log", "wood", "planks" -> METHOD_CHOP;
            case "bread", "torch", "stone_pickaxe", "stone_axe" -> METHOD_CRAFT;
            default -> METHOD_TRADE;
        };
        return "gather:acquire:item=" + normalized + ":count=" + Math.max(0, quantity) + ":method=" + method;
    }
}
