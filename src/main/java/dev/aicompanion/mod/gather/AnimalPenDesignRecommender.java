package dev.aicompanion.mod.gather;

final class AnimalPenDesignRecommender {
    static final int PEN_MIN_SIZE = 16;

    record PenDesignRecommendation(String animalType, int width, int depth, String layout) {}

    private final AnimalPenCapacityCalculator capacityCalculator = new AnimalPenCapacityCalculator();

    PenDesignRecommendation recommendDesign(String animalType, int count) {
        String normalizedType = animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT);
        int normalizedCount = Math.max(1, count);
        int side = Math.max(PEN_MIN_SIZE, normalizedCount * AnimalPenCapacityCalculator.BLOCKS_PER_ANIMAL);
        int width = (int) Math.ceil(Math.sqrt(side));
        int depth = Math.max(width, side / Math.max(1, width));
        String layout = normalizedType.contains("chicken") || normalizedType.contains("rabbit") ? "compact_grid" : "open_rect";
        return new PenDesignRecommendation(normalizedType, width, depth, layout);
    }

    String emitCode(PenDesignRecommendation recommendation) {
        PenDesignRecommendation normalized = recommendation == null
            ? new PenDesignRecommendation("animal", PEN_MIN_SIZE, PEN_MIN_SIZE, "open_rect")
            : recommendation;
        return "animal:pen_design:type=" + normalized.animalType()
            + ":width=" + normalized.width()
            + ":depth=" + normalized.depth()
            + ":layout=" + normalized.layout();
    }
}
