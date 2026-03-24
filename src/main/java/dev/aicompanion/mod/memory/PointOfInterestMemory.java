package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

public record PointOfInterestMemory(
    String kind,
    String label,
    BlockPos position,
    long firstSeenGameTime,
    long lastSeenGameTime,
    int sightings
) {
    public static final double POI_MERGE_RADIUS = 8.0D;
    public static final int MAX_POIS = 256;
    private static final String KIND_KEY = "Kind";
    private static final String LABEL_KEY = "Label";
    private static final String POSITION_KEY = "Position";
    private static final String FIRST_SEEN_GAME_TIME_KEY = "FirstSeenGameTime";
    private static final String LAST_SEEN_GAME_TIME_KEY = "LastSeenGameTime";
    private static final String SIGHTINGS_KEY = "Sightings";
    private static final Map<String, PointOfInterestMemory> REGISTERED_POIS = new LinkedHashMap<>();

    public PointOfInterestMemory refresh(long gameTime, String updatedLabel) {
        return new PointOfInterestMemory(
            this.kind,
            updatedLabel == null || updatedLabel.isBlank() ? this.label : updatedLabel,
            this.position,
            this.firstSeenGameTime,
            gameTime,
            this.sightings + 1
        );
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString(KIND_KEY, this.kind);
        nbt.putString(LABEL_KEY, this.label);
        nbt.putLong(POSITION_KEY, this.position.asLong());
        nbt.putLong(FIRST_SEEN_GAME_TIME_KEY, this.firstSeenGameTime);
        nbt.putLong(LAST_SEEN_GAME_TIME_KEY, this.lastSeenGameTime);
        nbt.putInt(SIGHTINGS_KEY, this.sightings);
        return nbt;
    }

    public static PointOfInterestMemory fromNbt(NbtCompound nbt) {
        return new PointOfInterestMemory(
            nbt.getString(KIND_KEY),
            nbt.getString(LABEL_KEY),
            BlockPos.fromLong(nbt.getLong(POSITION_KEY)),
            nbt.getLong(FIRST_SEEN_GAME_TIME_KEY),
            nbt.getLong(LAST_SEEN_GAME_TIME_KEY),
            nbt.getInt(SIGHTINGS_KEY)
        );
    }

    public static PointOfInterestMemory registerPoi(BlockPos pos, String poiType, double importance) {
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        String safeType = poiType == null ? "" : poiType.trim().toLowerCase(java.util.Locale.ROOT);
        if (safeType.isBlank()) {
            return new PointOfInterestMemory("", "", safePos, 0L, 0L, 0);
        }
        String existingKey = REGISTERED_POIS.entrySet().stream()
            .filter(entry -> entry.getValue().kind().equals(safeType))
            .filter(entry -> entry.getValue().position().isWithinDistance(safePos, POI_MERGE_RADIUS))
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
        if (existingKey != null) {
            PointOfInterestMemory refreshed = REGISTERED_POIS.get(existingKey).refresh(Math.round(Math.max(0.0D, importance)), safeType);
            REGISTERED_POIS.put(existingKey, refreshed);
            return refreshed;
        }
        PointOfInterestMemory poi = new PointOfInterestMemory(safeType, safeType, safePos, 0L, Math.round(Math.max(0.0D, importance)), 1);
        REGISTERED_POIS.put(safeType + "@" + safePos.asLong(), poi);
        while (REGISTERED_POIS.size() > MAX_POIS) {
            String oldest = REGISTERED_POIS.keySet().iterator().next();
            REGISTERED_POIS.remove(oldest);
        }
        return poi;
    }

    public static Optional<PoiMatch> findNearestPoi(BlockPos from, String poiType) {
        if (from == null || poiType == null || poiType.isBlank()) {
            return Optional.empty();
        }
        return REGISTERED_POIS.values().stream()
            .filter(poi -> poi.kind().equals(poiType))
            .min(java.util.Comparator.comparingDouble(poi -> poi.position().getSquaredDistance(from)))
            .map(poi -> new PoiMatch(poi.position(), Math.sqrt(poi.position().getSquaredDistance(from))));
    }

    public record PoiMatch(BlockPos position, double distance) {
    }
}
