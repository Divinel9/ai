package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class FarmingCropRotationPlanner {
    static final int ROTATION_CYCLE_LENGTH = 4;
    static final double SAME_CROP_PENALTY = 0.1D;
    static final double ROTATION_BONUS = 0.15D;
    private static final List<String> ROTATION_ORDER = List.of("wheat", "potato", "carrot", "beetroot");

    String planRotation(String fieldId, List<String> cropHistory) {
        List<String> history = cropHistory == null ? List.of() : cropHistory;
        if (history.isEmpty()) {
            return ROTATION_ORDER.get(0);
        }
        List<String> recent = new ArrayList<>();
        for (int i = Math.max(0, history.size() - ROTATION_CYCLE_LENGTH); i < history.size(); i++) {
            recent.add(normalize(history.get(i)));
        }
        String lastCrop = recent.get(recent.size() - 1);
        if (recent.stream().allMatch(lastCrop::equals)) {
            return nextCrop(lastCrop);
        }
        for (String crop : ROTATION_ORDER) {
            if (!recent.contains(crop)) {
                return crop;
            }
        }
        return nextCrop(lastCrop);
    }

    private String nextCrop(String crop) {
        int index = ROTATION_ORDER.indexOf(normalize(crop));
        if (index < 0) {
            return ROTATION_ORDER.get(0);
        }
        return ROTATION_ORDER.get((index + 1) % ROTATION_ORDER.size());
    }

    private String normalize(String crop) {
        return crop == null || crop.isBlank() ? "wheat" : crop.toLowerCase(Locale.ROOT);
    }

    double scoreRotationChoice(String candidateCrop, List<String> cropHistory) {
        String normalizedCandidate = normalize(candidateCrop);
        List<String> history = cropHistory == null ? List.of() : cropHistory.stream().map(this::normalize).toList();
        if (history.isEmpty()) {
            return ROTATION_BONUS;
        }
        String last = history.get(history.size() - 1);
        if (last.equals(normalizedCandidate)) {
            return -SAME_CROP_PENALTY;
        }
        return ROTATION_BONUS + (history.contains(normalizedCandidate) ? 0.0D : 0.05D);
    }
}
