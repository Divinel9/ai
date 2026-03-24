package dev.aicompanion.mod.combat;

public final class CombatDamageTypeAnalyzer {
    public DamageProfile analyze(String source, boolean bypassesArmor, boolean fire, boolean projectile, boolean magic) {
        String normalized = source == null ? "unknown" : source;
        String category = magic ? "magic" : projectile ? "projectile" : fire ? "fire" : bypassesArmor ? "true_damage" : "melee";
        String mitigation = bypassesArmor ? "avoid" : fire ? "resist_fire" : projectile ? "shield" : magic ? "cleanse" : "armor";
        return new DamageProfile(normalized, category, mitigation);
    }

    public record DamageProfile(String source, String category, String mitigation) {
    }
}
