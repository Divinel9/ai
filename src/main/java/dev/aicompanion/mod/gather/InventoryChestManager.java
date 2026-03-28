package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class InventoryChestManager {
    static final int MAX_TRACKED_CHESTS = 32;
    static final int CHEST_SCAN_RADIUS = 64;
    static final int CHEST_SLOTS = 27;

    private final Map<BlockPos, Map<String, Integer>> chestContents = new LinkedHashMap<>();
    private final Map<BlockPos, String> chestLabels = new LinkedHashMap<>();

    public record ChestInfo(BlockPos pos, String label, int itemCount, String statusCode) {}
    public record DepositResult(int deposited, int remaining, String statusCode) {}
    public record RetrieveResult(String item, int retrieved, BlockPos source, String statusCode) {}

    public void registerChest(BlockPos pos, Map<String, Integer> contents) {
        if (pos == null) {
            return;
        }
        try {
            if (chestContents.size() >= MAX_TRACKED_CHESTS) {
                BlockPos oldest = chestContents.keySet().iterator().next();
                chestContents.remove(oldest);
                chestLabels.remove(oldest);
            }
            chestContents.put(pos.toImmutable(), contents == null ? new LinkedHashMap<>() : new LinkedHashMap<>(contents));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[InventoryChestManager] Swallowed exception", e); // silently ignore
        }
    }

    public void updateContents(BlockPos pos, Map<String, Integer> contents) {
        if (pos == null || !chestContents.containsKey(pos)) {
            return;
        }
        chestContents.put(pos.toImmutable(), contents == null ? new LinkedHashMap<>() : new LinkedHashMap<>(contents));
    }

    public void labelChest(BlockPos pos, String label) {
        if (pos == null || label == null) {
            return;
        }
        chestLabels.put(pos.toImmutable(), label);
    }

    public List<ChestInfo> listTrackedChests() {
        try {
            List<ChestInfo> result = new ArrayList<>();
            for (Map.Entry<BlockPos, Map<String, Integer>> entry : chestContents.entrySet()) {
                int itemCount = entry.getValue().values().stream().mapToInt(Integer::intValue).sum();
                String label = chestLabels.getOrDefault(entry.getKey(), "");
                result.add(new ChestInfo(entry.getKey(), label, itemCount,
                    "chest:info:pos=" + entry.getKey().toShortString().replace(", ", ",") + ":items=" + itemCount));
            }
            return List.copyOf(result);
        } catch (Exception e) {
            return List.of();
        }
    }

    public BlockPos findChestWithItem(String itemName, BlockPos currentPos) {
        if (itemName == null || currentPos == null) {
            return null;
        }
        try {
            return chestContents.entrySet().stream()
                .filter(entry -> entry.getValue().getOrDefault(itemName, 0) > 0)
                .map(Map.Entry::getKey)
                .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(currentPos)))
                .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    public DepositResult simulateDeposit(BlockPos chestPos, String item, int count) {
        if (chestPos == null || item == null || count <= 0) {
            return new DepositResult(0, count, "chest:deposit:invalid");
        }
        try {
            Map<String, Integer> contents = chestContents.get(chestPos);
            if (contents == null) {
                return new DepositResult(0, count, "chest:deposit:unknown_chest");
            }
            int currentSlots = contents.size();
            int canDeposit = currentSlots < CHEST_SLOTS ? count : 0;
            contents.merge(item, canDeposit, Integer::sum);
            return new DepositResult(canDeposit, count - canDeposit,
                "chest:deposit:item=" + item + ":deposited=" + canDeposit);
        } catch (Exception e) {
            return new DepositResult(0, count, "chest:deposit:error");
        }
    }

    public RetrieveResult simulateRetrieve(BlockPos chestPos, String item, int count) {
        if (chestPos == null || item == null || count <= 0) {
            return new RetrieveResult(item, 0, chestPos, "chest:retrieve:invalid");
        }
        try {
            Map<String, Integer> contents = chestContents.get(chestPos);
            if (contents == null) {
                return new RetrieveResult(item, 0, chestPos, "chest:retrieve:unknown_chest");
            }
            int available = contents.getOrDefault(item, 0);
            int retrieved = Math.min(available, count);
            if (retrieved > 0) {
                contents.put(item, available - retrieved);
                if (contents.get(item) <= 0) {
                    contents.remove(item);
                }
            }
            return new RetrieveResult(item, retrieved, chestPos,
                "chest:retrieve:item=" + item + ":count=" + retrieved);
        } catch (Exception e) {
            return new RetrieveResult(item, 0, chestPos, "chest:retrieve:error");
        }
    }

    public int trackedChestCount() {
        return chestContents.size();
    }

    public void clearAll() {
        chestContents.clear();
        chestLabels.clear();
    }
}
