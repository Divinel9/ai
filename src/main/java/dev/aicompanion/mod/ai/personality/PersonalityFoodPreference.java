package dev.aicompanion.mod.ai.personality;

public final class PersonalityFoodPreference {
    public FoodChoice choose(PersonalityType type, boolean sweet, boolean hearty, boolean risky) {
        PersonalityType resolved = type == null ? PersonalityType.CURIOUS : type;
        String choice = switch (resolved) {
            case BRAVE -> risky ? "spicy_ration" : "hearty_stew";
            case CAUTIOUS -> "safe_meal";
            case CURIOUS -> sweet ? "novel_snack" : "tasting_plate";
            case LOYAL -> hearty ? "shared_meal" : "balanced_meal";
        };
        return new FoodChoice(choice, risky && resolved == PersonalityType.BRAVE);
    }

    public record FoodChoice(String choice, boolean adventurous) {
    }
}
