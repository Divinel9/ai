package dev.aicompanion.mod.gather;

final class AnimalBreedingOptimizer {
    record BreedingPlan(String animalType, int pairs, int feedNeeded, boolean ready) {}

    private final BreedingOptimizer breedingOptimizer = new BreedingOptimizer();

    BreedingPlan plan(String animalType, int currentCount, int targetCount, long lastBreedTick, long currentTick) {
        int gap = Math.max(0, targetCount - currentCount);
        int pairs = Math.min(Math.max(0, currentCount / 2), gap);
        return new BreedingPlan(animalType == null || animalType.isBlank() ? "animal" : animalType, pairs, pairs * 2, this.breedingOptimizer.isCooldownOver(lastBreedTick, currentTick));
    }

    String emitCode(BreedingPlan plan) {
        BreedingPlan resolved = plan == null ? new BreedingPlan("animal", 0, 0, false) : plan;
        return "animal:breeding_optimize:type=" + resolved.animalType()
            + ":pairs=" + resolved.pairs()
            + ":feed=" + resolved.feedNeeded()
            + ":ready=" + resolved.ready();
    }
}
