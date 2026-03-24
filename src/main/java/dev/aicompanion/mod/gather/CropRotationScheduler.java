package dev.aicompanion.mod.gather;

import java.util.List;

final class CropRotationScheduler {
    static final List<String> ROTATION_CYCLE = List.of("wheat", "potato", "carrot", "fallow");

    String getNextCrop(String currentCrop) {
        int index = getCycleIndex(currentCrop);
        return ROTATION_CYCLE.get((index + 1) % ROTATION_CYCLE.size());
    }

    boolean isFallow(String crop) {
        return "fallow".equals(normalize(crop));
    }

    int getCycleIndex(String crop) {
        String normalized = normalize(crop);
        int index = ROTATION_CYCLE.indexOf(normalized);
        return index >= 0 ? index : 0;
    }

    private String normalize(String crop) {
        return crop == null || crop.isBlank() ? "wheat" : crop.toLowerCase(java.util.Locale.ROOT);
    }
}
