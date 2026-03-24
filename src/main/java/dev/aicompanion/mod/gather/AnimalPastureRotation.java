package dev.aicompanion.mod.gather;

import java.util.List;

final class AnimalPastureRotation {
    static final long GRASS_REGROWTH_TICKS = 12000L;

    List<String> planPastureRotation(List<String> pastureIds, int herdSize) {
        if (pastureIds == null || pastureIds.isEmpty()) {
            return List.of();
        }
        int normalizedHerdSize = Math.max(0, herdSize);
        int chunkSize = Math.max(1, normalizedHerdSize / Math.max(1, pastureIds.size()));
        return pastureIds.stream()
            .filter(java.util.Objects::nonNull)
            .map(id -> "animal:pasture_rotation:id=" + id.toLowerCase(java.util.Locale.ROOT)
                + ":herd_chunk=" + chunkSize)
            .toList();
    }
}
