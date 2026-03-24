package dev.aicompanion.mod.entity;

import java.util.Map;

public final class CompanionArmorEquipper {
    private static final Map<String, Integer> ARMOR_TIER = Map.of(
        "netherite", 5, "diamond", 4, "iron", 3, "chainmail", 2, "gold", 1, "leather", 0
    );

    private CompanionArmorEquipper() {}

    public static int armorTier(String material) {
        if (material == null) return -1;
        return ARMOR_TIER.getOrDefault(material.toLowerCase(java.util.Locale.ROOT), -1);
    }

    public static boolean shouldReplace(String current, String candidate) {
        return armorTier(candidate) > armorTier(current);
    }

    public static String bestMaterial(String a, String b) {
        return armorTier(a) >= armorTier(b) ? a : b;
    }

    public static boolean isKnownMaterial(String material) {
        return material != null && ARMOR_TIER.containsKey(material.toLowerCase(java.util.Locale.ROOT));
    }
}
