package dev.aicompanion.mod.combat.strategy;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class BossLootPredictor {
    public LootPrediction predict(String bossType) {
        String normalized = normalize(bossType);
        Map<String, Integer> loot = new LinkedHashMap<>();
        switch (normalized) {
            case "wither" -> {
                loot.put("nether_star", 1);
                loot.put("experience", 50);
            }
            case "ender_dragon", "dragon" -> {
                loot.put("dragon_breath", 1);
                loot.put("experience", 500);
            }
            case "warden" -> {
                loot.put("sculk_catalyst", 1);
                loot.put("experience", 5);
            }
            case "elder_guardian" -> {
                loot.put("wet_sponge", 1);
                loot.put("prismarine_shard", 2);
                loot.put("experience", 10);
            }
            default -> {
                return new LootPrediction(normalized, Map.of(), false, "combat:boss_loot:none");
            }
        }
        return new LootPrediction(normalized, loot, true, "combat:boss_loot:boss=" + normalized + ":items=" + loot.keySet().size());
    }

    private static String normalize(String bossType) {
        if (bossType == null || bossType.isBlank()) {
            return "";
        }
        return bossType.toLowerCase(Locale.ROOT).replace("minecraft:", "").replaceAll("[^a-z0-9]+", "_").replaceAll("_+", "_").replaceAll("^_|_$", "");
    }

    public record LootPrediction(
        String bossType,
        Map<String, Integer> loot,
        boolean rare,
        String summaryCode
    ) {
    }
}
