package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class AnimalLocationTracker {
    static final long LOCATION_UPDATE_INTERVAL = 200L;

    private final Map<String, BlockPos> lastKnown = new HashMap<>();
    private final Map<String, Long> lastUpdateTick = new HashMap<>();

    void update(String animalType, BlockPos pos) {
        if (pos == null) {
            return;
        }
        this.lastKnown.put(normalize(animalType), pos.toImmutable());
    }

    void updateLocation(String animalId, BlockPos pos, long tick) {
        if (pos == null || animalId == null || animalId.isBlank()) {
            return;
        }
        String normalizedId = normalize(animalId);
        this.lastKnown.put(normalizedId, pos.toImmutable());
        this.lastUpdateTick.put(normalizedId, Math.max(0L, tick));
    }

    BlockPos lastKnown(String animalType) {
        return this.lastKnown.get(normalize(animalType));
    }

    BlockPos getLastKnownLocation(String animalId) {
        return this.lastKnown.get(normalize(animalId));
    }

    String emitCode(String animalType) {
        BlockPos pos = lastKnown(animalType);
        if (pos == null) {
            return "animal:location:type=" + normalize(animalType) + ":pos=unknown";
        }
        return "animal:location:type=" + normalize(animalType) + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(Locale.ROOT);
    }
}
