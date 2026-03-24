package dev.aicompanion.mod.tutorial;

/**
 * Enum of tutorial steps the player progresses through when first using a companion.
 */
public enum TutorialStep {
    SUMMON("tutorial.step.summon", "Summon your first companion"),
    GREETING("tutorial.step.greeting", "Greet your companion"),
    FOLLOW("tutorial.step.follow", "Make your companion follow you"),
    GATHER("tutorial.step.gather", "Ask your companion to gather resources"),
    COMBAT("tutorial.step.combat", "Fight alongside your companion"),
    BUILD("tutorial.step.build", "Have your companion build something"),
    INVENTORY("tutorial.step.inventory", "Manage your companion's inventory");

    private final String translationKey;
    private final String description;

    TutorialStep(String translationKey, String description) {
        this.translationKey = translationKey;
        this.description = description;
    }

    public String translationKey() {
        return this.translationKey;
    }

    public String description() {
        return this.description;
    }

    /**
     * Returns the next step in the tutorial sequence, or null if this is the last step.
     */
    public TutorialStep next() {
        TutorialStep[] values = values();
        int nextOrdinal = this.ordinal() + 1;
        if (nextOrdinal >= values.length) {
            return null;
        }
        return values[nextOrdinal];
    }

    /**
     * Safe parse with fallback.
     */
    public static TutorialStep fromName(String name, TutorialStep fallback) {
        if (name == null || name.isEmpty()) {
            return fallback;
        }
        try {
            return TutorialStep.valueOf(name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
