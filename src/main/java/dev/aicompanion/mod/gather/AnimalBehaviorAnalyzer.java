package dev.aicompanion.mod.gather;

final class AnimalBehaviorAnalyzer {
    String emitCode(String animalType, int roamingRange, int nearbyHostiles) {
        String state = nearbyHostiles > 0 ? "alert" : roamingRange > 8 ? "wandering" : "calm";
        return "animal:behavior_analyze:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType)
            + ":state=" + state
            + ":range=" + Math.max(0, roamingRange)
            + ":hostiles=" + Math.max(0, nearbyHostiles);
    }
}
