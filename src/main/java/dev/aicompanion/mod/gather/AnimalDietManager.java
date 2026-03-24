package dev.aicompanion.mod.gather;

final class AnimalDietManager {
    record DietPlan(String animalType, String primaryFood, int reserveDays) {}

    private final AnimalFoodPreference animalFoodPreference = new AnimalFoodPreference();

    DietPlan plan(String animalType, int feedStock, int herdCount) {
        int reserveDays = herdCount <= 0 ? 0 : Math.max(0, feedStock / Math.max(1, herdCount));
        return new DietPlan(animalType == null || animalType.isBlank() ? "animal" : animalType, this.animalFoodPreference.getPreferredFood(animalType), reserveDays);
    }

    String emitCode(DietPlan plan) {
        DietPlan resolved = plan == null ? new DietPlan("animal", "feed", 0) : plan;
        return "animal:diet:type=" + resolved.animalType()
            + ":primary=" + resolved.primaryFood()
            + ":days=" + resolved.reserveDays();
    }
}
