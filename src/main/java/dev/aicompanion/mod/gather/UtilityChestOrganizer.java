package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilityChestOrganizer {
    static final int CATEGORY_MAX = 20;
    static final int MAX_CHESTS_MANAGED = 20;
    static final int ORGANIZE_INTERVAL = 1200;

    private final Map<String, BlockPos> chestByCategory = new HashMap<>();

    void assignCategory(BlockPos chestPos, String category) {
        if (this.chestByCategory.size() >= Math.min(CATEGORY_MAX, MAX_CHESTS_MANAGED) && !this.chestByCategory.containsKey(normalize(category))) {
            return;
        }
        this.chestByCategory.put(normalize(category), chestPos == null ? BlockPos.ORIGIN : chestPos);
    }

    BlockPos findChestByCategory(String category) {
        return this.chestByCategory.getOrDefault(normalize(category), BlockPos.ORIGIN);
    }

    String categorize(String itemType) {
        String normalized = normalize(itemType);
        if (normalized.contains("ore") || normalized.contains("ingot") || normalized.contains("gem")) {
            return "ore";
        }
        if (normalized.contains("sword") || normalized.contains("bow") || normalized.contains("shield")) {
            return "weapon";
        }
        if (normalized.contains("helmet") || normalized.contains("chestplate") || normalized.contains("leggings") || normalized.contains("boots")) {
            return "armor";
        }
        if (normalized.contains("pickaxe") || normalized.contains("axe") || normalized.contains("shovel") || normalized.contains("hoe")) {
            return "tool";
        }
        if (normalized.contains("bread") || normalized.contains("meat") || normalized.contains("carrot") || normalized.contains("potato")) {
            return "food";
        }
        if (normalized.contains("potion")) {
            return "potion";
        }
        if (normalized.contains("redstone") || normalized.contains("repeater") || normalized.contains("comparator")) {
            return "redstone";
        }
        if (normalized.contains("cobblestone") || normalized.contains("planks") || normalized.contains("stone") || normalized.contains("dirt")) {
            return "block";
        }
        return "material";
    }

    String getTargetChest(String category) {
        return "utility:chest_target:" + normalize(category);
    }

    Map<String, Integer> organizeInventory(Map<String, Integer> items) {
        Map<String, Integer> plan = new java.util.LinkedHashMap<>();
        Map<String, Integer> safeItems = items == null ? Map.of() : items;
        for (Map.Entry<String, Integer> entry : safeItems.entrySet()) {
            plan.merge(categorize(entry.getKey()), Math.max(0, entry.getValue()), Integer::sum);
        }
        return plan;
    }

    int getOrganizationScore(int categorized, int total) {
        if (total <= 0) {
            return categorized > 0 ? 100 : 0;
        }
        return (int) Math.min(100L, Math.round(((double) Math.max(0, categorized) / (double) total) * 100.0D));
    }

    String emitCode(int chests, int itemsMoved) {
        return "utility:organize:chests=" + Math.max(0, chests)
            + ":items_moved=" + Math.max(0, itemsMoved);
    }

    String emitCode(int chests, int itemsMoved, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:organize:chests=" + Math.max(0, chests)
            + ":items_moved=" + Math.max(0, itemsMoved)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + organizeMode(normalizedContext)
            + ":focus=" + organizeFocus(normalizedContext);
    }

    String emitCategoryCode(String category) {
        BlockPos pos = findChestByCategory(category);
        return "utility:chest_category:category="
            + normalize(category)
            + ":pos="
            + pos.getX()
            + ","
            + pos.getY()
            + ","
            + pos.getZ();
    }

    private String organizeMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "secure";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "organize";
    }

    private String organizeFocus(String context) {
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        return "storage";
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
        return value == null || value.isBlank() ? "misc" : value.toLowerCase(Locale.ROOT);
    }
}
