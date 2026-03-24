package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.ai.personality.PersonalityType;

public final class CompanionSkinSelector {
    private static final String BASE = "textures/entity/";
    private static final String DEFAULT = BASE + "companion.png";

    private CompanionSkinSelector() {}

    public static String texturePath(PersonalityType type) {
        if (type == null) return DEFAULT;
        return switch (type) {
            case BRAVE -> BASE + "companion_brave.png";
            case CAUTIOUS -> BASE + "companion_cautious.png";
            case CURIOUS -> BASE + "companion_curious.png";
            case LOYAL -> BASE + "companion_loyal.png";
        };
    }

    public static String defaultTexturePath() {
        return DEFAULT;
    }

    public static boolean isValidPath(String path) {
        return path != null && path.startsWith(BASE) && path.endsWith(".png");
    }
}
