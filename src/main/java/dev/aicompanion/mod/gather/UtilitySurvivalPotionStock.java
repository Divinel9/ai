package dev.aicompanion.mod.gather;

import java.util.Map;

final class UtilitySurvivalPotionStock {
    static final int HEALING_POTION_MIN = 3;
    static final int REGEN_POTION_MIN = 2;
    static final int FIRE_RESIST_MIN = 2;

    String checkPotionStock(Map<String, Integer> potions) {
        int healing = count(potions, "healing");
        int regeneration = count(potions, "regeneration");
        int fireResistance = count(potions, "fire_resistance");
        String plan = healing < HEALING_POTION_MIN || regeneration < REGEN_POTION_MIN || fireResistance < FIRE_RESIST_MIN ? "brew" : "ready";
        return "survival:potion_stock:healing="
            + healing
            + ":regen="
            + regeneration
            + ":plan="
            + plan;
    }

    private int count(Map<String, Integer> potions, String key) {
        if (potions == null || key == null) {
            return 0;
        }
        return Math.max(0, potions.getOrDefault(key, 0));
    }
}
