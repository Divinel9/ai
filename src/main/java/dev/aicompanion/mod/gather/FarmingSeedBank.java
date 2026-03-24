package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class FarmingSeedBank {
    static final int MIN_SEED_RESERVE = 32;
    static final double SEED_FROM_HARVEST_RATIO = 0.3D;
    static final int SURPLUS_TRADE_THRESHOLD = 128;
    static final int SEED_BANK_MAX_PER_TYPE = 256;

    private final Map<String, Integer> stored = new HashMap<>();

    int deposit(String seedType, int count) {
        String normalized = normalize(seedType);
        int current = this.stored.getOrDefault(normalized, 0);
        int accepted = Math.min(Math.max(0, count), Math.max(0, SEED_BANK_MAX_PER_TYPE - current));
        this.stored.put(normalized, current + accepted);
        return accepted;
    }

    int withdraw(String seedType, int count) {
        String normalized = normalize(seedType);
        int current = this.stored.getOrDefault(normalized, 0);
        int withdrawn = Math.min(Math.max(0, count), current);
        this.stored.put(normalized, current - withdrawn);
        return withdrawn;
    }

    int getStored(String seedType) {
        return this.stored.getOrDefault(normalize(seedType), 0);
    }

    int depositSeeds(String cropType, int count) {
        return deposit(cropType, count);
    }

    int withdrawSeeds(String cropType, int count) {
        return withdraw(cropType, count);
    }

    String emitCode(String seedType) {
        return "farm:seed_bank:type=" + normalize(seedType) + ":stored=" + getStored(seedType);
    }

    int reserveShortage(String seedType) {
        return Math.max(0, MIN_SEED_RESERVE - getStored(seedType));
    }

    int extractFromHarvest(int harvestCount) {
        return Math.max(1, (int) Math.round(Math.max(0, harvestCount) * SEED_FROM_HARVEST_RATIO));
    }

    boolean shouldTradeSurplus(String seedType) {
        return getStored(seedType) >= SURPLUS_TRADE_THRESHOLD;
    }

    private String normalize(String seedType) {
        return seedType == null || seedType.isBlank() ? "seed" : seedType.toLowerCase(Locale.ROOT);
    }
}
