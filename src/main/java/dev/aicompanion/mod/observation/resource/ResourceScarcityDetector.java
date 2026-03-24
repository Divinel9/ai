package dev.aicompanion.mod.observation.resource;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

public final class ResourceScarcityDetector {
    public static final int SCARCITY_SCAN_RADIUS = 32;
    private static final List<String> RESOURCE_KEYS = List.of("iron", "coal", "copper", "gold", "diamond", "redstone", "lapis");
    private static final int ABUNDANT_THRESHOLD = 24;
    private static final int NORMAL_THRESHOLD = 10;
    private static final int SCARCE_THRESHOLD = 3;

    public Map<String, ScarcityLevel> detectScarcity(CompanionEntity companion, int scanRadius) {
        if (companion == null || companion.getWorld() == null) {
            return Map.of();
        }
        int safeRadius = Math.max(1, scanRadius);
        Map<String, Integer> counts = new LinkedHashMap<>();
        BlockPos center = companion.getBlockPos();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -safeRadius; y <= safeRadius; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockState state = companion.getWorld().getBlockState(center.add(x, y, z));
                    String path = Registries.BLOCK.getId(state.getBlock()).getPath();
                    if (!path.contains("ore")) {
                        continue;
                    }
                    for (String resourceKey : RESOURCE_KEYS) {
                        if (path.contains(resourceKey)) {
                            counts.merge(resourceKey, 1, Integer::sum);
                        }
                    }
                }
            }
        }
        return detectScarcityFromCounts(counts);
    }

    static Map<String, ScarcityLevel> detectScarcityFromCounts(Map<String, Integer> counts) {
        Map<String, ScarcityLevel> scarcity = new LinkedHashMap<>();
        for (String resourceKey : RESOURCE_KEYS) {
            int count = counts == null ? 0 : counts.getOrDefault(resourceKey, 0);
            scarcity.put(resourceKey, classify(count));
        }
        return Map.copyOf(scarcity);
    }

    private static ScarcityLevel classify(int count) {
        if (count >= ABUNDANT_THRESHOLD) {
            return ScarcityLevel.ABUNDANT;
        }
        if (count >= NORMAL_THRESHOLD) {
            return ScarcityLevel.NORMAL;
        }
        if (count >= SCARCE_THRESHOLD) {
            return ScarcityLevel.SCARCE;
        }
        return ScarcityLevel.DEPLETED;
    }

    public enum ScarcityLevel {
        ABUNDANT,
        NORMAL,
        SCARCE,
        DEPLETED;

        public String statusCode(String resource) {
            String safeResource = resource == null ? "unknown" : resource.toLowerCase(Locale.ROOT);
            return "observation:resource_scarcity:type=" + safeResource + ":level=" + name().toLowerCase(Locale.ROOT);
        }
    }
}
