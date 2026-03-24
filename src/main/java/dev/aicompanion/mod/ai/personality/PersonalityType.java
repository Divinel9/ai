package dev.aicompanion.mod.ai.personality;

import java.util.Locale;
import java.util.Optional;
import java.util.Random;

public enum PersonalityType {
    BRAVE,
    CAUTIOUS,
    CURIOUS,
    LOYAL;

    public static PersonalityType randomPersonality() {
        return values()[new Random().nextInt(values().length)];
    }

    public String getTag() {
        return "personality:type=" + name().toLowerCase(Locale.ROOT);
    }

    public static Optional<PersonalityType> fromString(String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        try {
            return Optional.of(PersonalityType.valueOf(name.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }
}
