package dev.aicompanion.mod.memory.learning;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class ResourceDepletionLearner {
    public static final float DEPLETION_THRESHOLD = 0.1F;
    private final Map<String, List<String>> depletionHistory = new LinkedHashMap<>();

    public ResourceDepletionLearner() {}

    public static String learnDepletion(BlockPos area, String resourceType, int remaining) {
        if (area == null || resourceType == null || resourceType.isBlank()) {
            return "";
        }
        String state = remaining <= 0 ? "empty" : remaining <= 10 ? "depleted" : "viable";
        return "memory:depletion:resource=" + sanitize(resourceType) + ":state=" + state + ":area=" + compact(area);
    }

    private static String sanitize(String token) {
        return token.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    private static String compact(BlockPos pos) {
        return pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
    }

    public void recordDepletion(String resource, BlockPos location, long tick) {
        String normalized = sanitize(resource);
        if (normalized.isBlank() || location == null) {
            return;
        }
        this.depletionHistory.computeIfAbsent(normalized, ignored -> new ArrayList<>()).add(compact(location) + "@" + Math.max(0L, tick));
    }

    public long predictDepletion(String resource, int currentAmount, int usageRate) {
        if (usageRate <= 0) {
            return Long.MAX_VALUE;
        }
        return Math.max(0, currentAmount) / Math.max(1, usageRate);
    }

    public String getAlternativeResource(String depletedResource) {
        String normalized = sanitize(depletedResource);
        return switch (normalized) {
            case "iron" -> "copper";
            case "coal" -> "charcoal";
            case "diamond" -> "emerald";
            default -> "stone";
        };
    }

    public List<String> getDepletionHistory(String resource) {
        return List.copyOf(this.depletionHistory.getOrDefault(sanitize(resource), List.of()));
    }
}
