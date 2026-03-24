package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class KnowledgePotionDB {
    private static final Map<String, PotionInfo> POTIONS = new HashMap<>();

    static {
        add("healing", new PotionInfo("healing", "Restores 4 hearts", List.of("nether_wart", "glistering_melon_slice"), List.of("Awkward Potion", "Add glistering melon"), "3:00"));
        add("regeneration", new PotionInfo("regeneration", "Restores health over time", List.of("nether_wart", "ghast_tear"), List.of("Awkward Potion", "Add ghast tear"), "0:45"));
        add("strength", new PotionInfo("strength", "Increases melee damage by 3", List.of("nether_wart", "blaze_powder"), List.of("Awkward Potion", "Add blaze powder"), "3:00"));
        add("speed", new PotionInfo("speed", "Increases movement speed 20%", List.of("nether_wart", "sugar"), List.of("Awkward Potion", "Add sugar"), "3:00"));
        add("night_vision", new PotionInfo("night_vision", "See in darkness", List.of("nether_wart", "golden_carrot"), List.of("Awkward Potion", "Add golden carrot"), "3:00"));
        add("invisibility", new PotionInfo("invisibility", "Makes player invisible", List.of("nether_wart", "golden_carrot", "fermented_spider_eye"), List.of("Night Vision Potion", "Add fermented spider eye"), "3:00"));
        add("fire_resistance", new PotionInfo("fire_resistance", "Immune to fire and lava", List.of("nether_wart", "magma_cream"), List.of("Awkward Potion", "Add magma cream"), "3:00"));
        add("water_breathing", new PotionInfo("water_breathing", "Breathe underwater", List.of("nether_wart", "pufferfish"), List.of("Awkward Potion", "Add pufferfish"), "3:00"));
        add("slow_falling", new PotionInfo("slow_falling", "Fall slowly, no fall damage", List.of("nether_wart", "phantom_membrane"), List.of("Awkward Potion", "Add phantom membrane"), "1:30"));
        add("poison", new PotionInfo("poison", "Deals damage over time", List.of("nether_wart", "spider_eye"), List.of("Awkward Potion", "Add spider eye"), "0:45"));
        add("weakness", new PotionInfo("weakness", "Reduces melee damage by 4", List.of("fermented_spider_eye"), List.of("Water Bottle", "Add fermented spider eye"), "1:30"));
        add("turtle_master", new PotionInfo("turtle_master", "Slowness IV + Resistance III", List.of("nether_wart", "turtle_shell"), List.of("Awkward Potion", "Add turtle shell"), "0:20"));
    }

    public Optional<PotionInfo> lookup(String potionName) {
        try {
            return Optional.ofNullable(POTIONS.get(potionName.toLowerCase(Locale.ROOT)));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgePotionDB.lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public List<PotionInfo> getByIngredient(String ingredient) {
        try {
            String lower = ingredient.toLowerCase(Locale.ROOT);
            List<PotionInfo> results = new ArrayList<>();
            for (PotionInfo potion : POTIONS.values()) {
                for (String ing : potion.ingredients()) {
                    if (ing.contains(lower)) {
                        results.add(potion);
                        break;
                    }
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgePotionDB.getByIngredient failed: {}", e.getMessage());
            return List.of();
        }
    }

    public List<String> search(String query) {
        try {
            String lower = query.toLowerCase(Locale.ROOT);
            List<String> results = new ArrayList<>();
            for (PotionInfo potion : POTIONS.values()) {
                if (potion.name().contains(lower) || potion.effect().toLowerCase(Locale.ROOT).contains(lower)) {
                    results.add("Potion: " + potion.name() + " (" + potion.duration() + ") - " + potion.effect()
                        + " | Steps: " + String.join(" -> ", potion.brewingSteps()));
                }
            }
            return results;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("KnowledgePotionDB.search failed: {}", e.getMessage());
            return List.of();
        }
    }

    public int potionCount() {
        return POTIONS.size();
    }

    private static void add(String key, PotionInfo info) {
        POTIONS.put(key, info);
    }

    public record PotionInfo(String name, String effect, List<String> ingredients, List<String> brewingSteps, String duration) {}
}
