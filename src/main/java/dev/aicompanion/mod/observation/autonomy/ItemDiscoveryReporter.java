package dev.aicompanion.mod.observation.autonomy;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class ItemDiscoveryReporter {
    public static final Set<String> VALUABLE_ITEMS = Set.of("diamond", "emerald", "enchanted_book", "golden_apple", "totem_of_undying");
    private static final int RUN_INTERVAL = 20;
    private static final int OFFSET = 12;
    private static final int CACHE_VALID_TICKS = 20;
    private long lastDiscoveryTick = Long.MIN_VALUE / 2;
    private Optional<String> cachedDiscovery = Optional.empty();

    public Optional<String> detectValuableItems(List<String> groundItems) {
        if (groundItems == null || groundItems.isEmpty()) {
            return Optional.empty();
        }
        return groundItems.stream()
            .map(item -> item == null ? "" : item.toLowerCase(Locale.ROOT))
            .filter(VALUABLE_ITEMS::contains)
            .findFirst()
            .map(this::emitCode);
    }

    public Optional<String> detectValuableItems(List<String> groundItems, long tick) {
        if (!shouldRun(tick) && tick - this.lastDiscoveryTick <= CACHE_VALID_TICKS) {
            return this.cachedDiscovery;
        }
        if (groundItems == null || groundItems.isEmpty()) {
            return Optional.empty();
        }
        this.lastDiscoveryTick = Math.max(0L, tick);
        this.cachedDiscovery = groundItems.stream()
            .map(item -> item == null ? "" : item.toLowerCase(Locale.ROOT))
            .filter(VALUABLE_ITEMS::contains)
            .findFirst()
            .map(this::emitCode);
        return this.cachedDiscovery;
    }

    public String emitCode(String itemType) {
        String safeType = itemType == null || itemType.isBlank() ? "item" : itemType;
        return "suggestion:item_found:" + safeType;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
