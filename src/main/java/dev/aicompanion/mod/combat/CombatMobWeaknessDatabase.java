package dev.aicompanion.mod.combat;

import java.util.Locale;
import java.util.Map;

public final class CombatMobWeaknessDatabase {
    private static final Map<String, WeaknessProfile> WEAKNESSES = Map.of(
        "wither_skeleton", new WeaknessProfile("smite", "mid", "fire_resistance"),
        "blaze", new WeaknessProfile("snowball", "ranged", "fire_damage"),
        "warden", new WeaknessProfile("range_kite", "long", "sonic_boom"),
        "phantom", new WeaknessProfile("projectile", "mid", "swoop")
    );

    public WeaknessProfile lookup(String mobType) {
        String key = mobType == null ? "unknown" : mobType.trim().toLowerCase(Locale.ROOT);
        return WEAKNESSES.getOrDefault(key, new WeaknessProfile("generic_damage", "close", "unknown"));
    }

    public record WeaknessProfile(String weakness, String preferredRange, String caution) {
    }
}
