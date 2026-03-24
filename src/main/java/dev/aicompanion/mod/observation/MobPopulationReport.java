package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public record MobPopulationReport(
    int totalMobs,
    int hostileCount,
    int passiveCount,
    int hotspotCount,
    int peakChunkDensity,
    String dominantMob
) {
    private static final int HOTSPOT_THRESHOLD = 3;

    public MobPopulationReport {
        totalMobs = Math.max(0, totalMobs);
        hostileCount = Math.max(0, hostileCount);
        passiveCount = Math.max(0, passiveCount);
        hotspotCount = Math.max(0, hotspotCount);
        peakChunkDensity = Math.max(0, peakChunkDensity);
        dominantMob = normalizeEntityId(dominantMob);
    }

    public static MobPopulationReport analyze(List<String> entityIds, List<BlockPos> positions) {
        EntityClassificationReport classification = EntityClassificationReport.analyze(entityIds);
        Map<String, Integer> densityByChunk = new LinkedHashMap<>();
        if (positions != null) {
            for (BlockPos pos : positions) {
                if (pos == null) {
                    continue;
                }
                String key = (pos.getX() >> 4) + "," + (pos.getZ() >> 4);
                densityByChunk.merge(key, 1, Integer::sum);
            }
        }
        int hotspotCount = (int) densityByChunk.values().stream().filter(count -> count >= HOTSPOT_THRESHOLD).count();
        int peakDensity = densityByChunk.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        return new MobPopulationReport(
            classification.totalEntities(),
            classification.categoryCount("hostile"),
            classification.categoryCount("passive") + classification.categoryCount("neutral") + classification.categoryCount("tameable"),
            hotspotCount,
            peakDensity,
            classification.dominantEntity()
        );
    }

    public String summary() {
        return "total=" + this.totalMobs
            + ",hostile=" + this.hostileCount
            + ",passive=" + this.passiveCount
            + ",hotspots=" + this.hotspotCount
            + ",top=" + this.dominantMob;
    }

    public String statusCode() {
        return "observation:mob_population:total=" + this.totalMobs
            + ":hostile=" + this.hostileCount
            + ":passive=" + this.passiveCount
            + ":hotspots=" + this.hotspotCount
            + ":peak_chunk_density=" + this.peakChunkDensity
            + ":dominant_mob=" + this.dominantMob;
    }

    private static String normalizeEntityId(String entityId) {
        if (entityId == null || entityId.isBlank()) {
            return "none";
        }
        String normalized = entityId.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("entity.minecraft.")) {
            normalized = normalized.substring("entity.minecraft.".length());
        }
        if (normalized.contains(":")) {
            normalized = normalized.substring(normalized.indexOf(':') + 1);
        }
        return normalized.replace(' ', '_');
    }
}
