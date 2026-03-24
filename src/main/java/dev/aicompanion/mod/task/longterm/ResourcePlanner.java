package dev.aicompanion.mod.task.longterm;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ResourcePlanner {
    private static final double RESOURCE_BUFFER_RATIO = 1.2D;
    private static final double RESOURCE_SHARE_OVERHEAD = 1.1D;
    private static final double TIME_COST_WEIGHT = 0.3D;
    private static final double RESOURCE_COST_WEIGHT = 0.4D;
    private static final double RISK_COST_WEIGHT = 0.3D;

    public record ResourceRequirement(String resource, int needed, String obtainMethod) {
        public ResourceRequirement {
            resource = resource == null ? "" : resource;
            needed = Math.max(0, needed);
            obtainMethod = obtainMethod == null ? "" : obtainMethod;
        }
    }

    public record CostEstimate(double timeCost, double resourceCost, double riskCost, double totalCost) {
    }

    public List<ResourceRequirement> planResources(String goalType, String target, int remaining) {
        if (remaining <= 0) {
            return List.of();
        }
        String normalizedGoal = normalize(goalType);
        String normalizedTarget = normalize(target);
        int buffered = Math.max(1, (int) Math.ceil(remaining * RESOURCE_BUFFER_RATIO));
        if ((normalizedGoal.contains("collect") || normalizedGoal.contains("savings")) && normalizedTarget.contains("emerald")) {
            return List.of(
                requirement("emerald", buffered, "trade"),
                requirement("food", Math.max(4, buffered / 8), "farm")
            );
        }
        if ((normalizedGoal.contains("craft") || normalizedGoal.contains("equip") || normalizedGoal.contains("equipment")) && normalizedTarget.contains("diamond")) {
            return List.of(
                requirement("diamond", Math.max(8, buffered), "mine"),
                requirement("coal", Math.max(4, buffered / 2), "mine")
            );
        }
        if (normalizedGoal.contains("build") || normalizedGoal.contains("house") || normalizedGoal.contains("village") || normalizedTarget.contains("house") || normalizedTarget.contains("base")) {
            return List.of(
                requirement("building_material", Math.max(16, buffered * 8), "gather"),
                requirement("torch", Math.max(8, buffered), "craft")
            );
        }
        if (normalizedGoal.contains("nether")) {
            return List.of(
                requirement("obsidian", 10, "mine"),
                requirement("flint_and_steel", 1, "craft"),
                requirement("food", 32, "farm")
            );
        }
        if (normalizedGoal.contains("farm")) {
            return List.of(
                requirement("seed", Math.max(16, buffered), "gather"),
                requirement("fence", 40, "craft"),
                requirement("water_bucket", 1, "craft")
            );
        }
        return List.of(requirement(normalizedTarget.isBlank() ? "resource" : normalizedTarget, buffered, inferMethod(normalizedTarget)));
    }

    public List<ResourceRequirement> planResources(LongTermGoalManager.LongTermGoal goal) {
        if (goal == null) {
            return List.of();
        }
        int remaining = Math.max(1, goal.targetCount() - goal.currentCount());
        return planResources(goal.goalType(), goal.target(), remaining);
    }

    public Map<String, Integer> missingResources(List<ResourceRequirement> requirements, Map<String, Integer> inventory) {
        LinkedHashMap<String, Integer> missing = new LinkedHashMap<>();
        if (requirements == null || requirements.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> available = inventory == null ? Map.of() : inventory;
        for (ResourceRequirement requirement : requirements) {
            if (requirement == null || requirement.resource().isBlank()) {
                continue;
            }
            int current = Math.max(0, available.getOrDefault(requirement.resource(), 0));
            if (current < requirement.needed()) {
                missing.put(requirement.resource(), requirement.needed() - current);
            }
        }
        return Map.copyOf(missing);
    }

    public Map<String, Integer> aggregateDemand(List<LongTermGoalManager.LongTermGoal> goals) {
        LinkedHashMap<String, Integer> demand = new LinkedHashMap<>();
        if (goals == null || goals.isEmpty()) {
            return Map.of();
        }
        for (LongTermGoalManager.LongTermGoal goal : goals) {
            for (ResourceRequirement requirement : planResources(goal)) {
                demand.merge(requirement.resource(), Math.max(1, (int) Math.ceil(requirement.needed() * RESOURCE_SHARE_OVERHEAD)), Integer::sum);
            }
        }
        return Map.copyOf(demand);
    }

    public List<CompanionTask> gatherTasksForMissingResources(LongTermGoalManager.LongTermGoal goal, Map<String, Integer> inventory) {
        if (goal == null) {
            return List.of();
        }
        List<CompanionTask> tasks = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : missingResources(planResources(goal), inventory).entrySet()) {
            com.google.gson.JsonObject params = new com.google.gson.JsonObject();
            params.addProperty("count", entry.getValue());
            params.addProperty("resource_type", entry.getKey());
            tasks.add(new CompanionTask("GATHER_RESOURCE", "goal_resource_" + entry.getKey(), "goal_resource_planner", params, goal.startTick(), ""));
        }
        return List.copyOf(tasks);
    }

    public CostEstimate estimateCost(LongTermGoalManager.LongTermGoal goal) {
        if (goal == null) {
            return new CostEstimate(0.0D, 0.0D, 0.0D, 0.0D);
        }
        List<ResourceRequirement> requirements = planResources(goal);
        double timeCost = Math.max(0.1D, requirements.stream().mapToInt(ResourceRequirement::needed).sum() / 64.0D);
        double resourceCost = Math.max(0.1D, requirements.size() / 3.0D);
        double riskCost = switch (goal.category()) {
            case EXPLORATION, COMBAT -> 0.8D;
            case EQUIPMENT -> 0.6D;
            case BUILDING, FARMING -> 0.3D;
            case ECONOMY -> 0.2D;
            case SURVIVAL -> 0.7D;
        };
        double totalCost = timeCost * TIME_COST_WEIGHT + resourceCost * RESOURCE_COST_WEIGHT + riskCost * RISK_COST_WEIGHT;
        return new CostEstimate(timeCost, resourceCost, riskCost, totalCost);
    }

    public String explorationHint(LongTermGoalManager.LongTermGoal goal) {
        if (goal == null) {
            return "";
        }
        String normalized = normalize(goal.target() + ":" + goal.goalType());
        if (normalized.contains("diamond")) {
            return "deep_cave";
        }
        if (normalized.contains("emerald")) {
            return "village";
        }
        if (normalized.contains("nether")) {
            return "lava_edge";
        }
        if (normalized.contains("ender")) {
            return "stronghold";
        }
        if (normalized.contains("farm")) {
            return "plains";
        }
        return "surface";
    }

    private static ResourceRequirement requirement(String resource, int needed, String obtainMethod) {
        return new ResourceRequirement(resource, needed, obtainMethod);
    }

    private static String inferMethod(String target) {
        if (target.contains("ore") || target.contains("diamond") || target.contains("iron") || target.contains("obsidian")) {
            return "mine";
        }
        if (target.contains("emerald") || target.contains("book")) {
            return "trade";
        }
        if (target.contains("food") || target.contains("seed")) {
            return "farm";
        }
        return "gather";
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace(' ', '_');
    }
}
