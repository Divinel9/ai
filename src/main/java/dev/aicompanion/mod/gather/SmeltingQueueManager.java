package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class SmeltingQueueManager {
    static final int SMELT_TICKS_PER_ITEM = 200;
    static final int COAL_ITEMS_PER_FUEL = 8;
    static final int MAX_TRACKED_FURNACES = 8;

    public record SmeltEntry(String item, int count, int priority) {}
    public record FurnaceInfo(BlockPos pos, boolean active, int itemsRemaining, String statusCode) {}
    public record FuelReport(int fuelCount, int smeltCapacity, String statusCode) {}
    public record QueueStatus(int totalQueued, int estimatedTicks, String statusCode) {}

    private final List<SmeltEntry> queue = new ArrayList<>();
    private final Map<BlockPos, FurnaceInfo> trackedFurnaces = new LinkedHashMap<>();
    private int availableFuel;

    public String queueItem(String item, int count, int priority) {
        if (item == null || item.isBlank() || count <= 0) {
            return "smelt:queue:invalid";
        }
        try {
            String normalized = item.trim().toLowerCase(Locale.ROOT);
            queue.add(new SmeltEntry(normalized, count, priority));
            queue.sort(Comparator.comparingInt((SmeltEntry e) -> -e.priority()));
            return "smelt:queue:item=" + normalized + ":count=" + count + ":pri=" + priority;
        } catch (Exception e) {
            return "smelt:queue:error";
        }
    }

    public void registerFurnace(BlockPos pos, boolean active, int itemsRemaining) {
        if (pos == null) {
            return;
        }
        try {
            if (trackedFurnaces.size() >= MAX_TRACKED_FURNACES && !trackedFurnaces.containsKey(pos)) {
                BlockPos oldest = trackedFurnaces.keySet().iterator().next();
                trackedFurnaces.remove(oldest);
            }
            trackedFurnaces.put(pos.toImmutable(),
                    new FurnaceInfo(pos.toImmutable(), active, Math.max(0, itemsRemaining),
                            "smelt:furnace:pos=" + pos.toShortString().replace(", ", ",")));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[SmeltingQueueManager] Swallowed exception", e); // silently ignore
        }
    }

    public BlockPos findBestFurnace(BlockPos currentPos) {
        if (currentPos == null || trackedFurnaces.isEmpty()) {
            return null;
        }
        try {
            return trackedFurnaces.entrySet().stream()
                    .filter(e -> !e.getValue().active())
                    .map(Map.Entry::getKey)
                    .min(Comparator.comparingDouble(p -> p.getSquaredDistance(currentPos)))
                    .orElse(trackedFurnaces.keySet().stream()
                            .min(Comparator.comparingDouble(p -> p.getSquaredDistance(currentPos)))
                            .orElse(null));
        } catch (Exception e) {
            return null;
        }
    }

    public FuelReport analyzeFuel(int fuelCount) {
        try {
            this.availableFuel = Math.max(0, fuelCount);
            int capacity = availableFuel * COAL_ITEMS_PER_FUEL;
            String level = capacity <= 0 ? "none" : capacity < 16 ? "low" : "ok";
            return new FuelReport(availableFuel, capacity,
                    "smelt:fuel:count=" + availableFuel + ":capacity=" + capacity + ":level=" + level);
        } catch (Exception e) {
            return new FuelReport(0, 0, "smelt:fuel:error");
        }
    }

    public QueueStatus queueStatus() {
        try {
            int totalQueued = queue.stream().mapToInt(SmeltEntry::count).sum();
            int estimatedTicks = totalQueued * SMELT_TICKS_PER_ITEM;
            return new QueueStatus(totalQueued, estimatedTicks,
                    "smelt:status:queued=" + totalQueued + ":ticks=" + estimatedTicks);
        } catch (Exception e) {
            return new QueueStatus(0, 0, "smelt:status:error");
        }
    }

    public SmeltEntry nextInQueue() {
        if (queue.isEmpty()) {
            return null;
        }
        return queue.get(0);
    }

    public String completeItem(int count) {
        try {
            if (queue.isEmpty()) {
                return "smelt:complete:empty";
            }
            SmeltEntry top = queue.getFirst();
            int remaining = top.count() - Math.max(0, count);
            if (remaining <= 0) {
                queue.remove(0);
                return "smelt:complete:item=" + top.item() + ":done";
            }
            queue.set(0, new SmeltEntry(top.item(), remaining, top.priority()));
            return "smelt:complete:item=" + top.item() + ":remaining=" + remaining;
        } catch (Exception e) {
            return "smelt:complete:error";
        }
    }

    public List<FurnaceInfo> listFurnaces() {
        return List.copyOf(trackedFurnaces.values());
    }

    public int furnaceCount() {
        return trackedFurnaces.size();
    }

    public void clearQueue() {
        queue.clear();
    }

    public void clearFurnaces() {
        trackedFurnaces.clear();
    }
}
