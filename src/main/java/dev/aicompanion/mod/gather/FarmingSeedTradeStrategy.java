package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Locale;
import java.util.Map;

final class FarmingSeedTradeStrategy {
    static final int SURPLUS_THRESHOLD = 24;

    record SeedTradePlan(String giveType, int giveCount, String getType, int getCount) {}

    SeedTradePlan plan(String neededCropType, int neededCount, Map<String, Integer> inventory) {
        if (neededCount <= 0 || inventory == null || inventory.isEmpty()) {
            return null;
        }
        String normalizedNeed = normalizeSeedKey(neededCropType);
        String giveType = inventory.entrySet().stream()
            .filter(entry -> !normalizeSeedKey(entry.getKey()).equals(normalizedNeed))
            .filter(entry -> entry.getValue() >= SURPLUS_THRESHOLD)
            .max(Comparator.comparingInt(Map.Entry::getValue))
            .map(Map.Entry::getKey)
            .orElse("");
        if (giveType.isBlank()) {
            return null;
        }
        int giveCount = Math.min(inventory.getOrDefault(giveType, 0) / 2, Math.max(1, neededCount * 2));
        return new SeedTradePlan(normalizeSeedKey(giveType), Math.max(1, giveCount), normalizedNeed, Math.max(1, neededCount));
    }

    String emitCode(SeedTradePlan plan) {
        if (plan == null) {
            return "";
        }
        return "farm:seed_trade:give=" + normalizeSeedKey(plan.giveType())
            + ":" + Math.max(0, plan.giveCount())
            + ":get=" + normalizeSeedKey(plan.getType())
            + ":" + Math.max(0, plan.getCount());
    }

    private String normalizeSeedKey(String cropType) {
        if (cropType == null || cropType.isBlank()) {
            return "seed";
        }
        String normalized = cropType.toLowerCase(Locale.ROOT);
        return normalized.endsWith("_seeds") || normalized.endsWith("_seed") ? normalized : normalized + "_seeds";
    }
}
