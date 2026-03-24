package dev.aicompanion.mod.dialogue.verify;

public final class CombatVerificationCriteria {
    public static final double CREEPER_EXPLOSION_RADIUS = 3.0D;
    public static final int MAX_ARROW_HITS = 3;

    public VerificationCriteria forHostileType(String hostileType) {
        String normalized = hostileType == null ? "" : hostileType.toLowerCase(java.util.Locale.ROOT);
        VerificationCriteria.Builder builder = VerificationCriteria.builder();
        if (normalized.contains("creeper")) {
            builder.require("combat:creeper:no_explosion", context -> !context.targetExploded())
                .require("combat:creeper:safe_distance", context -> context.allyDamageRatio() <= 0.15D)
                .require("combat:creeper:kill", VerificationContext::targetEliminated);
        } else if (normalized.contains("skeleton")) {
            builder.require("combat:skeleton:arrow_control", context -> context.arrowHits() < MAX_ARROW_HITS)
                .require("combat:skeleton:shield", context -> context.shieldUsed() || context.arrowHits() <= 1)
                .require("combat:skeleton:kill", VerificationContext::targetEliminated);
        } else if (normalized.contains("wither") || normalized.contains("dragon") || normalized.contains("warden")) {
            builder.require("combat:boss:survive", context -> !context.companionDied())
                .require("combat:boss:ally_damage", context -> context.allyDamageRatio() <= 0.45D);
        }
        return builder.build();
    }
}
