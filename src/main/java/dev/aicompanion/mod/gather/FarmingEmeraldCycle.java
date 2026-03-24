package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Locale;
import java.util.Map;

final class FarmingEmeraldCycle {
    static final double WHEAT_PER_EMERALD = 20.0D;
    static final double CARROT_PER_EMERALD = 22.0D;
    static final double POTATO_PER_EMERALD = 26.0D;
    static final int MIN_TRADE_BATCH = 64;
    private static final Map<String, Integer> EMERALDS_PER_STACK = Map.of(
        "wheat", 2,
        "carrot", 1,
        "potato", 1,
        "beetroot", 1
    );

    String selectBestCrop() {
        return EMERALDS_PER_STACK.entrySet().stream()
            .max(Comparator.comparingInt(Map.Entry::getValue))
            .map(Map.Entry::getKey)
            .orElse("wheat");
    }

    int emeraldsPerStack(String cropType) {
        return EMERALDS_PER_STACK.getOrDefault(normalize(cropType), 0);
    }

    String emitCode(String cropType) {
        String normalized = normalize(cropType);
        return "farm:emerald_cycle:crop=" + normalized + ":emeralds_per_stack=" + emeraldsPerStack(normalized);
    }

    boolean readyForTradeBatch(int cropCount) {
        return Math.max(0, cropCount) >= MIN_TRADE_BATCH;
    }

    double cropPerEmerald(String cropType) {
        return switch (normalize(cropType)) {
            case "carrot" -> CARROT_PER_EMERALD;
            case "potato" -> POTATO_PER_EMERALD;
            default -> WHEAT_PER_EMERALD;
        };
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
