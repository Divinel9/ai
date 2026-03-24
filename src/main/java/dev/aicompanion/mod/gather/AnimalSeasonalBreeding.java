package dev.aicompanion.mod.gather;

final class AnimalSeasonalBreeding {
    static final long ANIMAL_SEASON_TICKS = 168000L;

    boolean isBreedingSeason(String animalType, long worldTime) {
        String normalizedType = animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT);
        long season = Math.floorMod(worldTime, ANIMAL_SEASON_TICKS * 4L) / ANIMAL_SEASON_TICKS;
        return switch (normalizedType) {
            case "sheep", "cow" -> season == 0L || season == 1L;
            case "pig", "chicken" -> season != 3L;
            case "bee" -> season == 1L || season == 2L;
            default -> season == 0L;
        };
    }

    String emitCode(String animalType, boolean breedingSeason) {
        String normalizedType = animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT);
        return "animal:breeding_season:type=" + normalizedType + ":active=" + breedingSeason;
    }
}
