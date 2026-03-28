package dev.aicompanion.mod.gather;

final class ResourceSharingProtocol {
    static final float SHARE_TRUST_THRESHOLD = 30.0F;
    static final boolean SHARE_FOOD_ALWAYS = true;
    static final float SHARE_RATIO = 0.5F;

    boolean shouldShareWithPlayer(String itemType, int companionCount, int playerCount, float trustLevel) {
        String normalized = normalize(itemType);
        if (normalized.isBlank()) {
            return false;
        }
        if (SHARE_FOOD_ALWAYS && isFood(normalized) && companionCount > 1) {
            return true;
        }
        return trustLevel >= SHARE_TRUST_THRESHOLD && companionCount > Math.max(1, playerCount) && companionCount * SHARE_RATIO >= 1.0F;
    }

    int shareAmount(String itemType, int companionCount) {
        if (!shouldShareWithPlayer(itemType, companionCount, 0, SHARE_TRUST_THRESHOLD)) {
            return 0;
        }
        return Math.max(1, Math.round(companionCount * SHARE_RATIO));
    }

    // TODO: Replace hardcoded food detection with Item.getFoodComponent() check via Registries.ITEM.get().
    private static boolean isFood(String itemType) {
        return itemType.contains("bread") || itemType.contains("cooked_") || itemType.contains("apple") || itemType.contains("carrot") || itemType.contains("potato");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
