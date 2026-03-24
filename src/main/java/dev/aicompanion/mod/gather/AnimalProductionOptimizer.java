package dev.aicompanion.mod.gather;

final class AnimalProductionOptimizer {
    String emitCode(String animalType, int herdCount, int dailyProducts) {
        int score = herdCount <= 0 ? 0 : (int) Math.round(dailyProducts * 100.0D / Math.max(1, herdCount));
        return "animal:production_optimize:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType)
            + ":herd=" + Math.max(0, herdCount)
            + ":daily=" + Math.max(0, dailyProducts)
            + ":score=" + Math.max(0, score);
    }
}
