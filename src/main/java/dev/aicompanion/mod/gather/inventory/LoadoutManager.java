package dev.aicompanion.mod.gather.inventory;

import java.util.List;

public final class LoadoutManager {
    private static final List<String> LOADOUT_MINING = List.of("pickaxe", "torch", "food", "bucket");
    private static final List<String> LOADOUT_BUILDING = List.of("axe", "blocks", "food", "crafting_table");
    private static final List<String> LOADOUT_COMBAT = List.of("weapon", "shield", "food", "blocks");
    private static final List<String> LOADOUT_EXPLORING = List.of("pickaxe", "food", "torch", "water_bucket");

    private LoadoutManager() {
    }

    public static String prepareLoadout(String activity) {
        String safeActivity = activity == null || activity.isBlank() ? "exploring" : activity;
        List<String> items = switch (safeActivity) {
            case "coal", "stone", "mining", "sand" -> LOADOUT_MINING;
            case "wood", "build", "building", "utility" -> LOADOUT_BUILDING;
            case "combat" -> LOADOUT_COMBAT;
            default -> LOADOUT_EXPLORING;
        };
        return "gather:loadout:activity=" + safeActivity + ":items=" + String.join("|", items);
    }
}
