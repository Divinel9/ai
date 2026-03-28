package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class CraftingEnchantmentPlanner {
    static final int MIN_XP_FOR_ENCHANT = 5;
    static final int IDEAL_XP_FOR_ENCHANT = 30;
    static final int MAX_TRACKED_TABLES = 4;

    public record EnchantSuggestion(String toolType, String enchantment, int priority,
                                    String reason, String statusCode) {}
    public record XpStatus(int currentXp, boolean readyToEnchant, String statusCode) {}
    public record TableInfo(BlockPos pos, String statusCode) {}

    private static final Map<String, List<String>> BEST_ENCHANTMENTS = Map.ofEntries(
            Map.entry("pickaxe", List.of("efficiency", "fortune", "unbreaking", "mending")),
            Map.entry("axe", List.of("efficiency", "unbreaking", "sharpness", "mending")),
            Map.entry("sword", List.of("sharpness", "looting", "unbreaking", "fire_aspect", "mending")),
            Map.entry("shovel", List.of("efficiency", "unbreaking", "silk_touch", "mending")),
            Map.entry("bow", List.of("power", "infinity", "unbreaking", "flame")),
            Map.entry("helmet", List.of("protection", "unbreaking", "respiration", "aqua_affinity")),
            Map.entry("chestplate", List.of("protection", "unbreaking", "mending")),
            Map.entry("leggings", List.of("protection", "unbreaking", "mending")),
            Map.entry("boots", List.of("protection", "feather_falling", "unbreaking", "depth_strider"))
    );

    private final Map<BlockPos, TableInfo> trackedTables = new LinkedHashMap<>();
    private int currentXp;

    public List<EnchantSuggestion> suggestEnchantments(String toolType) {
        if (toolType == null || toolType.isBlank()) {
            return List.of();
        }
        try {
            String normalized = toolType.trim().toLowerCase(Locale.ROOT);
            List<String> enchants = BEST_ENCHANTMENTS.get(normalized);
            if (enchants == null) {
                return List.of();
            }
            List<EnchantSuggestion> suggestions = new ArrayList<>();
            int priority = 100;
            for (String enchant : enchants) {
                suggestions.add(new EnchantSuggestion(normalized, enchant, priority,
                        "best for " + normalized,
                        "enchant:suggest:tool=" + normalized + ":enchant=" + enchant
                                + ":pri=" + priority));
                priority -= 15;
            }
            return List.copyOf(suggestions);
        } catch (Exception e) {
            return List.of();
        }
    }

    public XpStatus checkXp(int xpLevel) {
        try {
            this.currentXp = Math.max(0, xpLevel);
            boolean ready = currentXp >= MIN_XP_FOR_ENCHANT;
            String level = currentXp >= IDEAL_XP_FOR_ENCHANT ? "ideal"
                    : currentXp >= MIN_XP_FOR_ENCHANT ? "sufficient" : "insufficient";
            return new XpStatus(currentXp, ready,
                    "enchant:xp:level=" + currentXp + ":status=" + level);
        } catch (Exception e) {
            return new XpStatus(0, false, "enchant:xp:error");
        }
    }

    public boolean shouldEnchantNow(int xpLevel, boolean hasUnenchantedTools) {
        try {
            return xpLevel >= IDEAL_XP_FOR_ENCHANT && hasUnenchantedTools;
        } catch (Exception e) {
            return false;
        }
    }

    public void registerTable(BlockPos pos) {
        if (pos == null) {
            return;
        }
        try {
            if (trackedTables.size() >= MAX_TRACKED_TABLES && !trackedTables.containsKey(pos)) {
                BlockPos oldest = trackedTables.keySet().iterator().next();
                trackedTables.remove(oldest);
            }
            trackedTables.put(pos.toImmutable(),
                    new TableInfo(pos.toImmutable(),
                            "enchant:table:pos=" + pos.toShortString().replace(", ", ",")));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[CraftingEnchantmentPlanner] Swallowed exception", e); // silently ignore
        }
    }

    public BlockPos findNearestTable(BlockPos currentPos) {
        if (currentPos == null || trackedTables.isEmpty()) {
            return null;
        }
        try {
            return trackedTables.keySet().stream()
                    .min(Comparator.comparingDouble(p -> p.getSquaredDistance(currentPos)))
                    .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    public List<TableInfo> listTables() {
        return List.copyOf(trackedTables.values());
    }

    public int tableCount() {
        return trackedTables.size();
    }

    public void clearTables() {
        trackedTables.clear();
    }
}
