package dev.aicompanion.mod.observation;

public record AnimalBehaviorObserver(String animalType, int count, String dominantBehavior, boolean juvenilePresent, boolean breedingReady) {
    public AnimalBehaviorObserver {
        animalType = ObservationAdapterSupport.normalizeToken(animalType);
        count = Math.max(0, count);
        dominantBehavior = dominantBehavior == null || dominantBehavior.isBlank() ? "idle" : dominantBehavior;
    }

    public static AnimalBehaviorObserver observe(String animalType, int count, int panicCount, int feedingCount, boolean juvenilePresent) {
        String behavior = panicCount > 0 ? "panic" : (feedingCount > 0 ? "feeding" : (count >= 4 ? "herding" : "idle"));
        boolean breedingReady = feedingCount >= Math.max(2, count / 2) && count >= 2;
        return new AnimalBehaviorObserver(animalType, count, behavior, juvenilePresent, breedingReady);
    }

    public String summary() {
        return "animal=" + this.animalType + ",count=" + this.count + ",behavior=" + this.dominantBehavior + ",breed=" + this.breedingReady;
    }

    public String statusCode() {
        return "observation:animal_behavior:type=" + this.animalType
            + ":count=" + this.count
            + ":behavior=" + this.dominantBehavior
            + ":juvenile=" + this.juvenilePresent
            + ":breeding_ready=" + this.breedingReady;
    }
}
