package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class ResourcePlanningEngine {
    static final int MAX_PLAN_ITEMS = 16;
    static final int DEFAULT_SESSION_MINUTES = 10;
    static final int MAX_SESSION_MINUTES = 60;
    static final double PRIORITY_HIGH = 1.0D;
    static final double PRIORITY_MEDIUM = 0.5D;
    static final double PRIORITY_LOW = 0.2D;
    static final int TICKS_PER_MINUTE = 1200;

    record GatherTarget(String resource, int quantity, BlockPos suggestedLocation, double priority) {}
    record GatherPlan(List<GatherTarget> targets, int estimatedMinutes, String statusCode) {}

    GatherPlan planSession(CompanionEntity companion, Map<String, Integer> demands) {
        try {
            if (companion == null || demands == null || demands.isEmpty()) {
                return new GatherPlan(List.of(), 0, "plan:empty");
            }
            List<GatherTarget> targets = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : demands.entrySet()) {
                String resource = entry.getKey();
                int needed = Math.max(0, entry.getValue());
                if (needed <= 0 || resource == null || resource.isBlank()) {
                    continue;
                }
                double priority = classifyPriority(resource);
                BlockPos location = estimateLocation(companion, resource);
                targets.add(new GatherTarget(resource, needed, location, priority));
                if (targets.size() >= MAX_PLAN_ITEMS) {
                    break;
                }
            }
            targets.sort(Comparator.comparingDouble(GatherTarget::priority).reversed());
            int estimatedMinutes = estimateTime(targets);
            return new GatherPlan(targets, estimatedMinutes, "plan:ok:targets=" + targets.size());
        } catch (Exception e) {
            return new GatherPlan(List.of(), 0, "plan:error:" + e.getMessage());
        }
    }

    GatherPlan planSessionForProject(CompanionEntity companion, String projectName, Map<String, Integer> materials) {
        try {
            if (companion == null || materials == null || materials.isEmpty()) {
                return new GatherPlan(List.of(), 0, "plan:project:empty");
            }
            Map<String, Integer> adjustedDemands = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> entry : materials.entrySet()) {
                int current = countInInventory(companion, entry.getKey());
                int deficit = Math.max(0, entry.getValue() - current);
                if (deficit > 0) {
                    adjustedDemands.put(entry.getKey(), deficit);
                }
            }
            return planSession(companion, adjustedDemands);
        } catch (Exception e) {
            return new GatherPlan(List.of(), 0, "plan:project:error:" + e.getMessage());
        }
    }

    int estimateTime(List<GatherTarget> targets) {
        if (targets == null || targets.isEmpty()) {
            return 0;
        }
        int totalItems = 0;
        for (GatherTarget target : targets) {
            totalItems += target.quantity();
        }
        int blocksPerMinute = 30;
        return Math.min(MAX_SESSION_MINUTES, Math.max(1, totalItems / blocksPerMinute));
    }

    double classifyPriority(String resource) {
        if (resource == null) {
            return PRIORITY_LOW;
        }
        String lower = resource.toLowerCase(Locale.ROOT);
        if (lower.contains("diamond") || lower.contains("netherite") || lower.contains("elytra")) {
            return PRIORITY_HIGH;
        }
        if (lower.contains("iron") || lower.contains("gold") || lower.contains("food") || lower.contains("coal")) {
            return PRIORITY_MEDIUM;
        }
        return PRIORITY_LOW;
    }

    BlockPos estimateLocation(CompanionEntity companion, String resource) {
        try {
            if (companion == null) {
                return BlockPos.ORIGIN;
            }
            return companion.getBlockPos();
        } catch (Exception e) {
            return BlockPos.ORIGIN;
        }
    }

    String emitCode(GatherPlan plan) {
        if (plan == null) {
            return "plan:none";
        }
        return plan.statusCode();
    }

    private int countInInventory(CompanionEntity companion, String resource) {
        try {
            if (companion == null || resource == null) {
                return 0;
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }
}
