package dev.aicompanion.mod.observation.autonomy;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class HarvestDetector {
    public static final int HARVEST_SCAN_RADIUS = 24;
    public static final Set<String> MATURE_CROP_STATES = Set.of("wheat_age_7", "carrot_age_7", "potato_age_7");

    public Optional<String> detectMatureCrops(List<String> nearbyBlocks) {
        if (nearbyBlocks == null || nearbyBlocks.isEmpty()) {
            return Optional.empty();
        }
        long count = nearbyBlocks.stream()
            .map(block -> block == null ? "" : block.toLowerCase(Locale.ROOT))
            .filter(MATURE_CROP_STATES::contains)
            .count();
        if (count <= 0) {
            return Optional.empty();
        }
        String crop = nearbyBlocks.stream()
            .map(block -> block == null ? "" : block.toLowerCase(Locale.ROOT))
            .filter(MATURE_CROP_STATES::contains)
            .findFirst()
            .orElse("crop_age_7");
        String cropType = crop.substring(0, crop.indexOf("_age_"));
        return Optional.of(emitSuggestion(cropType, (int) count));
    }

    public String emitSuggestion(String cropType, int count) {
        String safeCrop = cropType == null || cropType.isBlank() ? "crop" : cropType;
        int safeCount = Math.max(0, count);
        return "observation:harvest_ready:crop=" + safeCrop
            + ":count=" + safeCount
            + ":estimated_yield=" + estimatedYield(safeCrop, safeCount);
    }

    public int estimatedYield(String cropType, int count) {
        int multiplier = "wheat".equalsIgnoreCase(cropType) ? 2 : 1;
        return Math.max(0, count) * multiplier;
    }
}
