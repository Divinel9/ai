package dev.aicompanion.mod.memory.sharing;

import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PoiSharer {
    private PoiSharer() {
    }

    public static List<PointOfInterestMemory> sharePois(List<PointOfInterestMemory> pois) {
        return pois == null ? List.of() : List.copyOf(pois);
    }

    public static List<PointOfInterestMemory> receivePois(List<PointOfInterestMemory> existing, List<PointOfInterestMemory> incoming) {
        Map<String, PointOfInterestMemory> merged = new LinkedHashMap<>();
        if (existing != null) {
            existing.forEach(poi -> merged.put(key(poi), poi));
        }
        if (incoming != null) {
            for (PointOfInterestMemory poi : incoming) {
                merged.merge(key(poi), poi, (left, right) -> left.lastSeenGameTime() >= right.lastSeenGameTime() ? left : right);
            }
        }
        return new ArrayList<>(merged.values());
    }

    private static String key(PointOfInterestMemory poi) {
        return poi == null ? "" : poi.kind() + "@" + poi.position().asLong();
    }
}
