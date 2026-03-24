package dev.aicompanion.mod.observation.scanner;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class OreDetector {
    public static final int ORE_SCAN_RADIUS = 8;
    public static final Set<String> VALUABLE_ORES = Set.of("diamond_ore", "emerald_ore", "gold_ore", "ancient_debris");
    private static final int RUN_INTERVAL = 20;
    private static final int OFFSET = 6;

    public Optional<String> detect(Map<BlockPos, String> nearbyBlocks) {
        if (nearbyBlocks == null || nearbyBlocks.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        BlockPos firstPos = null;
        String firstType = "";
        java.util.List<Map.Entry<BlockPos, String>> sortedEntries = new java.util.ArrayList<>(nearbyBlocks.entrySet());
        sortedEntries.sort(java.util.Comparator.<Map.Entry<BlockPos, String>, Integer>comparing(e -> e.getKey().getX())
            .thenComparingInt(e -> e.getKey().getY())
            .thenComparingInt(e -> e.getKey().getZ()));
        for (Map.Entry<BlockPos, String> entry : sortedEntries) {
            if (entry.getKey() == null || entry.getValue() == null) {
                continue;
            }
            String blockId = entry.getValue();
            if (!VALUABLE_ORES.contains(blockId)) {
                continue;
            }
            counts.merge(blockId, 1, Integer::sum);
            if (firstPos == null) {
                firstPos = entry.getKey().toImmutable();
                firstType = blockId;
            }
        }
        if (counts.isEmpty() || firstPos == null) {
            return Optional.empty();
        }
        int count = counts.getOrDefault(firstType, 0);
        return Optional.of("observation:ore_spotted:type=" + firstType
            + ":count=" + count
            + ":pos=" + firstPos.getX() + "," + firstPos.getY() + "," + firstPos.getZ());
    }

    public Map<String, Integer> countValuableOres(Map<BlockPos, String> nearbyBlocks) {
        if (nearbyBlocks == null || nearbyBlocks.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, String> entry : nearbyBlocks.entrySet()) {
            String blockId = entry.getValue();
            if (blockId != null && VALUABLE_ORES.contains(blockId)) {
                counts.merge(blockId, 1, Integer::sum);
            }
        }
        return Map.copyOf(counts);
    }

    public String highestPriorityOre(Map<BlockPos, String> nearbyBlocks) {
        Map<String, Integer> counts = countValuableOres(nearbyBlocks);
        if (counts.containsKey("diamond_ore")) {
            return "diamond_ore";
        }
        if (counts.containsKey("ancient_debris")) {
            return "ancient_debris";
        }
        if (counts.containsKey("emerald_ore")) {
            return "emerald_ore";
        }
        if (counts.containsKey("gold_ore")) {
            return "gold_ore";
        }
        return "";
    }

    public String summarize(Map<BlockPos, String> nearbyBlocks) {
        Map<String, Integer> counts = countValuableOres(nearbyBlocks);
        return "observation:ore_summary:types=" + counts.size()
            + ":priority=" + (highestPriorityOre(nearbyBlocks).isBlank() ? "none" : highestPriorityOre(nearbyBlocks));
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
