package dev.aicompanion.mod.gather.event;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class ItemDiscoveryLogger {
    public static final int MAX_DISCOVERY_LOG = 200;

    private final List<Discovery> discoveries = new ArrayList<>();

    public void logDiscovery(String itemId, BlockPos pos, long tick) {
        if (itemId == null || itemId.isBlank() || pos == null) {
            return;
        }
        this.discoveries.add(new Discovery(itemId, pos.toImmutable(), tick));
        while (this.discoveries.size() > MAX_DISCOVERY_LOG) {
            this.discoveries.removeFirst();
        }
    }

    public List<Discovery> getDiscoveries(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return this.discoveries.stream()
            .sorted(Comparator.comparingLong(Discovery::tick).reversed())
            .limit(limit)
            .toList();
    }

    public record Discovery(String itemId, BlockPos pos, long tick) {
    }
}
