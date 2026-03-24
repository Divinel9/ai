package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class ChestContentScanner {
    private static final int RUN_INTERVAL = 20;
    private static final int OFFSET = 4;

    public Optional<String> summarize(BlockPos pos, int itemCount) {
        if (pos == null || itemCount < 0) {
            return Optional.empty();
        }
        BlockPos safePos = pos.toImmutable();
        return Optional.of("observation:chest_contents:pos="
            + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":items=" + itemCount);
    }

    public Map<String, Integer> scanContents(Map<String, Integer> items) {
        return items == null ? Map.of() : Map.copyOf(items);
    }

    public String getValueRating(Map<String, Integer> items) {
        int total = items == null ? 0 : items.values().stream().mapToInt(value -> Math.max(0, value)).sum();
        if (total >= 128) {
            return "treasure";
        }
        if (total >= 64) {
            return "high";
        }
        if (total >= 16) {
            return "medium";
        }
        return "low";
    }

    public boolean hasDesiredItem(Map<String, Integer> items, String target) {
        return items != null && target != null && items.getOrDefault(target, 0) > 0;
    }

    public String summarize(Map<String, Integer> items) {
        Map<String, Integer> scanned = scanContents(items);
        int total = scanned.values().stream().mapToInt(Integer::intValue).sum();
        return "observation:chest_summary:value=" + getValueRating(scanned) + ":items=" + total + ":unique=" + scanned.size();
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
