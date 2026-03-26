package dev.aicompanion.mod.capability;

import java.util.List;

/**
 * A plan to obtain a specific item, computed from the recipe graph.
 */
public record ResourcePlan(
    String targetItem,
    int totalSteps,
    List<ResourceStep> steps
) {

    public record ResourceStep(
        String action,      // "mine", "craft", "smelt"
        String outputItem,
        int outputCount,
        List<String> inputs // item IDs consumed
    ) {}

    /**
     * Compact representation for LLM context.
     */
    public String toPromptLine() {
        StringBuilder sb = new StringBuilder();
        sb.append(targetItem).append(" (").append(totalSteps).append(" steps): ");
        for (int i = 0; i < steps.size(); i++) {
            ResourceStep step = steps.get(i);
            if (i > 0) sb.append(" → ");
            sb.append(step.action()).append("(").append(step.outputItem()).append(")");
        }
        return sb.toString();
    }
}
