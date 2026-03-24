package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class FarmingSurplusStorage {
    static final int SURPLUS_THRESHOLD = 32;
    static final int STACKS_PER_CHEST = 27;
    static final int EXPIRATION_RISK_LOW_DAYS = 3;
    static final int EXPIRATION_RISK_HIGH_DAYS = 7;

    boolean shouldStore(int count) {
        return count >= SURPLUS_THRESHOLD;
    }

    int calculateSurplus(int harvested, int consumed, int reserved) {
        return Math.max(0, harvested - consumed - reserved);
    }

    int getStorageNeeded(int surplus) {
        return Math.max(0, (int) Math.ceil(Math.max(0, surplus) / (double) STACKS_PER_CHEST));
    }

    boolean shouldSell(int surplus, int emeraldPrice) {
        return Math.max(0, surplus) >= SURPLUS_THRESHOLD && Math.max(0, emeraldPrice) > 0;
    }

    String getExpirationRisk(int storedDays) {
        int normalizedDays = Math.max(0, storedDays);
        if (normalizedDays >= EXPIRATION_RISK_HIGH_DAYS) {
            return "high";
        }
        if (normalizedDays >= EXPIRATION_RISK_LOW_DAYS) {
            return "medium";
        }
        return "low";
    }

    String emitCode(String itemType, int count, BlockPos chestPos) {
        String pos = chestPos == null ? "0,0,0" : chestPos.getX() + "," + chestPos.getY() + "," + chestPos.getZ();
        return "farm:stored:item=" + normalize(itemType) + ":count=" + Math.max(0, count) + ":chest=" + pos;
    }

    String emitCode(int surplus, int stored) {
        return "farm:surplus:surplus=" + Math.max(0, surplus) + ":stored=" + Math.max(0, stored);
    }

    private String normalize(String itemType) {
        return itemType == null || itemType.isBlank() ? "crop" : itemType.toLowerCase(java.util.Locale.ROOT);
    }
}
