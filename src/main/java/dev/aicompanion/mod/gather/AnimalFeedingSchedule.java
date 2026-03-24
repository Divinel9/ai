package dev.aicompanion.mod.gather;

final class AnimalFeedingSchedule {
    String emitCode(String animalType, int intervalTicks, int deliveries) {
        return "animal:feeding_schedule:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType)
            + ":interval=" + Math.max(0, intervalTicks)
            + ":deliveries=" + Math.max(0, deliveries);
    }
}
