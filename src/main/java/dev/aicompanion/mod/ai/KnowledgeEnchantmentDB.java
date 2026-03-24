package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class KnowledgeEnchantmentDB {
    private static final Map<String, EnchantmentInfo> ENCHANTMENTS = new HashMap<>();

    static {
        add("sharpness", new EnchantmentInfo("sharpness", "Increases melee damage", 5, "sword, axe", 1));
        add("smite", new EnchantmentInfo("smite", "Extra damage to undead mobs", 5, "sword, axe", 1));
        add("bane_of_arthropods", new EnchantmentInfo("bane_of_arthropods", "Extra damage to arthropods", 5, "sword, axe", 1));
        add("knockback", new EnchantmentInfo("knockback", "Increases knockback distance", 2, "sword", 1));
        add("fire_aspect", new EnchantmentInfo("fire_aspect", "Sets target on fire", 2, "sword", 2));
        add("looting", new EnchantmentInfo("looting", "Increases mob drops", 3, "sword", 2));
        add("sweeping_edge", new EnchantmentInfo("sweeping_edge", "Increases sweep attack damage", 3, "sword", 2));
        add("protection", new EnchantmentInfo("protection", "Reduces all damage", 4, "armor", 1));
        add("fire_protection", new EnchantmentInfo("fire_protection", "Reduces fire damage", 4, "armor", 1));
        add("blast_protection", new EnchantmentInfo("blast_protection", "Reduces explosion damage", 4, "armor", 1));
        add("projectile_protection", new EnchantmentInfo("projectile_protection", "Reduces projectile damage", 4, "armor", 1));
        add("feather_falling", new EnchantmentInfo("feather_falling", "Reduces fall damage", 4, "boots", 1));
        add("thorns", new EnchantmentInfo("thorns", "Damages attackers", 3, "armor", 4));
        add("respiration", new EnchantmentInfo("respiration", "Extends underwater breathing", 3, "helmet", 2));
        add("aqua_affinity", new EnchantmentInfo("aqua_affinity", "Normal mining speed underwater", 1, "helmet", 2));
        add("depth_strider", new EnchantmentInfo("depth_strider", "Increases underwater speed", 3, "boots", 2));
        add("frost_walker", new EnchantmentInfo("frost_walker", "Turns water to ice", 2, "boots", 2));
        add("efficiency", new EnchantmentInfo("efficiency", "Increases mining speed", 5, "pickaxe, shovel, axe", 1));
        add("fortune", new EnchantmentInfo("fortune", "Increases block drops", 3, "pickaxe, shovel, axe", 2));
        add("silk_touch", new EnchantmentInfo("silk_touch", "Mines blocks as-is", 1, "pickaxe, shovel, axe", 4));
        add("unbreaking", new EnchantmentInfo("unbreaking", "Increases durability", 3, "all", 1));
        add("mending", new EnchantmentInfo("mending", "XP repairs item durability", 1, "all", 4));
        add("infinity", new EnchantmentInfo("infinity", "Infinite arrows with one", 1, "bow", 4));
        add("power", new EnchantmentInfo("power", "Increases arrow damage", 5, "bow", 1));
        add("punch", new EnchantmentInfo("punch", "Increases arrow knockback", 2, "bow", 2));
        add("flame", new EnchantmentInfo("flame", "Fire arrows", 1, "bow", 2));
        add("swift_sneak", new EnchantmentInfo("swift_sneak", "Faster sneaking speed", 3, "leggings", 4));
    }

    public Optional<EnchantmentInfo> lookup(String enchantmentName) {
        try {
            return Optional.ofNullable(ENCHANTMENTS.get(enchantmentName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeEnchantmentDB.lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<EnchantmentInfo> getForItem(String itemType) {
        try {
            String lower = itemType.toLowerCase(Locale.ROOT);
            List<EnchantmentInfo> results = new ArrayList<>();
            for (EnchantmentInfo ench : ENCHANTMENTS.values()) {
                if (ench.compatibleItems().contains(lower) || ench.compatibleItems().equals("all")) {
                    results.add(ench);
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeEnchantmentDB.getForItem failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (EnchantmentInfo ench : ENCHANTMENTS.values()) {
                if (ench.name().contains(lower) || ench.effect().toLowerCase(Locale.ROOT).contains(lower)
                        || ench.compatibleItems().contains(lower)) {
                    results.add("Enchantment: " + ench.name() + " (max:" + ench.maxLevel()
                        + " cost:" + ench.levelCost() + ") - " + ench.effect()
                        + " | Items: " + ench.compatibleItems());
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgeEnchantmentDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int enchantmentCount() {
        return ENCHANTMENTS.size();
    }

    private static void add(String key, EnchantmentInfo info) {
        ENCHANTMENTS.put(key, info);
    }

    public record EnchantmentInfo(String name, String effect, int maxLevel, String compatibleItems, int levelCost) {}
}
