package dev.aicompanion.mod.ai.personality;

public final class PersonalityBiomePreference {
    public BiomeAffinity evaluate(PersonalityType type, String biomeKey, boolean hostileDensityHigh) {
        PersonalityType resolved = type == null ? PersonalityType.CURIOUS : type;
        String resolvedBiome = biomeKey == null ? "unknown" : biomeKey;
        double affinity = switch (resolved) {
            case BRAVE -> hostileDensityHigh ? 0.8D : 0.6D;
            case CAUTIOUS -> hostileDensityHigh ? 0.2D : 0.7D;
            case CURIOUS -> 0.85D;
            case LOYAL -> 0.65D;
        };
        return new BiomeAffinity(resolvedBiome, affinity, affinity >= 0.7D);
    }

    public record BiomeAffinity(String biomeKey, double affinity, boolean preferred) {
    }
}
