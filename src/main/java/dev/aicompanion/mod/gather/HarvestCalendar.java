package dev.aicompanion.mod.gather;

final class HarvestCalendar {
    static final long WHEAT_GROW_TICKS = 4800L;
    static final long POTATO_GROW_TICKS = 4800L;
    static final long CARROT_GROW_TICKS = 4800L;
    static final long DEFAULT_GROW_TICKS = 4800L;

    long predictHarvest(String cropType, long plantedTick, double growthMultiplier) {
        double normalizedMultiplier = growthMultiplier <= 0.0D ? 1.0D : growthMultiplier;
        return plantedTick + Math.round(getBaseGrowTime(cropType) / normalizedMultiplier);
    }

    long getBaseGrowTime(String cropType) {
        String normalized = cropType == null ? "" : cropType.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "wheat" -> WHEAT_GROW_TICKS;
            case "potato" -> POTATO_GROW_TICKS;
            case "carrot" -> CARROT_GROW_TICKS;
            default -> DEFAULT_GROW_TICKS;
        };
    }

    boolean isReadyToHarvest(String cropType, long plantedTick, long currentTick, double multiplier) {
        return currentTick >= predictHarvest(cropType, plantedTick, multiplier);
    }

    String harvestEtaStatusCode(String cropType, long predictedTick) {
        return "farming:harvest_eta:crop=" + normalize(cropType) + ":tick=" + Math.max(0L, predictedTick);
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(java.util.Locale.ROOT);
    }
}
