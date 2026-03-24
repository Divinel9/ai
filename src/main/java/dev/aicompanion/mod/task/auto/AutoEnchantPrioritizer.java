package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class AutoEnchantPrioritizer {
    public static final int ENCHANT_MIN_XP_LEVEL = 15;
    private static final Map<String, String> ENCHANTMENT_BY_TOOL = createEnchantments();

    public Optional<EnchantPlan> prioritizeEnchant(CompanionEntity companion, int xpLevel) {
        if (companion == null || companion.getInventoryController() == null || xpLevel < ENCHANT_MIN_XP_LEVEL) {
            return Optional.empty();
        }
        for (Map.Entry<String, String> entry : ENCHANTMENT_BY_TOOL.entrySet()) {
            if (companion.getInventoryController().countMatchingTarget(entry.getKey()) > 0) {
                return Optional.of(new EnchantPlan(entry.getKey(), entry.getValue(), xpLevel));
            }
        }
        return Optional.empty();
    }

    private static Map<String, String> createEnchantments() {
        Map<String, String> priorities = new LinkedHashMap<>();
        priorities.put("pickaxe", "efficiency");
        priorities.put("sword", "sharpness");
        priorities.put("bow", "power");
        priorities.put("axe", "efficiency");
        return Map.copyOf(priorities);
    }

    public record EnchantPlan(String itemType, String enchantment, int xpLevel) {
        public EnchantPlan {
            itemType = itemType == null ? "" : itemType;
            enchantment = enchantment == null ? "" : enchantment;
            xpLevel = Math.max(0, xpLevel);
        }
    }
}
