package dev.aicompanion.mod.combat;

import java.util.Map;

public final class CombatEnchantmentAnalyzer {
    public EnchantmentSummary analyze(Map<String, Integer> enchantments) {
        Map<String, Integer> safe = enchantments == null ? Map.of() : enchantments;
        int offense = safe.getOrDefault("sharpness", 0) + safe.getOrDefault("power", 0) + safe.getOrDefault("smite", 0);
        int defense = safe.getOrDefault("protection", 0) + safe.getOrDefault("projectile_protection", 0);
        String highlight = offense >= defense ? "offense" : "defense";
        return new EnchantmentSummary(offense, defense, highlight);
    }

    public record EnchantmentSummary(int offenseScore, int defenseScore, String highlight) {
    }
}
