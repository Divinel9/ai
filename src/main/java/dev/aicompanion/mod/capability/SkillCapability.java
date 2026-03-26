package dev.aicompanion.mod.capability;

import java.util.List;

/**
 * Extended metadata for each skill: what it needs, what domain it belongs to,
 * and whether it's currently feasible given the companion's state.
 */
public record SkillCapability(
    String skillName,
    String domain,              // movement, inventory, crafting, combat, build, farming, animal, survival, info, social
    List<String> requiredItems, // item IDs needed in inventory (empty = no requirement)
    List<String> requiredStations, // block IDs that must be nearby (crafting_table, furnace, etc.)
    List<String> targetTypes,   // entity/block types this skill targets (empty = no target)
    int estimatedLatencyTicks,  // rough estimate of how long this takes
    float riskLevel,            // 0.0 safe, 1.0 deadly
    boolean feasibleNow,        // computed at query time
    String infeasibilityReason  // null if feasible, reason string if not
) {

    /**
     * Create a feasible capability (no infeasibility reason).
     */
    public static SkillCapability feasible(
            String skillName, String domain,
            List<String> requiredItems, List<String> requiredStations,
            List<String> targetTypes, int estimatedLatencyTicks, float riskLevel) {
        return new SkillCapability(
            skillName, domain, requiredItems, requiredStations,
            targetTypes, estimatedLatencyTicks, riskLevel, true, null
        );
    }

    /**
     * Create an infeasible copy of this capability with a reason.
     */
    public SkillCapability withInfeasibility(String reason) {
        return new SkillCapability(
            skillName, domain, requiredItems, requiredStations,
            targetTypes, estimatedLatencyTicks, riskLevel, false, reason
        );
    }

    /**
     * Compact single-line representation for LLM prompts.
     */
    public String toPromptLine() {
        StringBuilder sb = new StringBuilder();
        sb.append(skillName).append(" [").append(domain).append("]");
        if (!feasibleNow) {
            sb.append(" UNAVAILABLE: ").append(infeasibilityReason);
        } else {
            if (!requiredItems.isEmpty()) {
                sb.append(" needs:").append(String.join(",", requiredItems));
            }
            if (!requiredStations.isEmpty()) {
                sb.append(" station:").append(String.join(",", requiredStations));
            }
            if (riskLevel > 0.5f) {
                sb.append(" RISKY");
            }
        }
        return sb.toString();
    }
}
