package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

final class StorageLocationMemory {
    static final int MAX_STORED_LOCATIONS = 50;
    static final long LOCATION_EXPIRE_TICKS = 288000L;

    private final Map<BlockPos, StorageLocation> remembered = new LinkedHashMap<>();

    void rememberChest(BlockPos pos, String category, long lastAccessTick) {
        if (pos == null || category == null || category.isBlank()) {
            return;
        }
        this.remembered.put(pos.toImmutable(), new StorageLocation(pos.toImmutable(), category, lastAccessTick));
        while (this.remembered.size() > MAX_STORED_LOCATIONS) {
            BlockPos oldest = this.remembered.entrySet().stream()
                .min(Comparator.comparingLong(entry -> entry.getValue().lastAccessTick()))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldest == null) {
                break;
            }
            this.remembered.remove(oldest);
        }
    }

    Optional<BlockPos> findChestByCategory(String category, BlockPos nearPos) {
        if (category == null || category.isBlank()) {
            return Optional.empty();
        }
        return this.remembered.values().stream()
            .filter(entry -> entry.category().equals(category))
            .sorted(nearPos == null
                ? Comparator.comparingLong(StorageLocation::lastAccessTick).reversed()
                : Comparator.comparingDouble((StorageLocation entry) -> entry.pos().getSquaredDistance(nearPos))
                    .thenComparing(Comparator.comparingLong(StorageLocation::lastAccessTick).reversed()))
            .map(StorageLocation::pos)
            .findFirst()
            .map(BlockPos::toImmutable);
    }

    List<BlockPos> allByCategory(String category) {
        return this.remembered.values().stream()
            .filter(entry -> entry.category().equals(category))
            .sorted(Comparator.comparingLong(StorageLocation::lastAccessTick).reversed())
            .map(StorageLocation::pos)
            .toList();
    }

    List<BlockPos> allKnown() {
        return this.remembered.values().stream()
            .sorted(Comparator.comparingLong(StorageLocation::lastAccessTick).reversed())
            .map(StorageLocation::pos)
            .distinct()
            .toList();
    }

    Map<String, Integer> categoryCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        this.remembered.values().forEach(location -> counts.merge(location.category(), 1, Integer::sum));
        return Map.copyOf(counts);
    }

    private record StorageLocation(BlockPos pos, String category, long lastAccessTick) {
    }
}
