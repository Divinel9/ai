package dev.aicompanion.mod.task.planning;

import java.util.ArrayList;
import java.util.List;

public final class AlternativePlanGenerator {
    public static final int MAX_ALTERNATIVES = 3;
    private static final double MIN_ALTERNATIVE_QUALITY = 0.5D;

    public List<PlanDag> generateAlternatives(PlanDag original, int maxAlternatives) {
        if (original == null || original.nodes().isEmpty()) {
            return List.of();
        }
        int safeMax = Math.max(1, Math.min(MAX_ALTERNATIVES, maxAlternatives));
        List<PlanDag> alternatives = new ArrayList<>();
        for (int i = 1; i <= safeMax; i++) {
            PlanDag alternative = createAlternative(original, i);
            if (quality(alternative, original) >= MIN_ALTERNATIVE_QUALITY) {
                alternatives.add(alternative);
            }
        }
        return List.copyOf(alternatives);
    }

    private static PlanDag createAlternative(PlanDag original, int variant) {
        List<PlanDag.PlanNode> nodes = new ArrayList<>();
        for (int index = 0; index < original.nodes().size(); index++) {
            PlanDag.PlanNode node = original.nodes().get(index);
            if (variant == 1 && node.actionId().toLowerCase(java.util.Locale.ROOT).contains("combat")) {
                nodes.add(new PlanDag.PlanNode(node.id() + "_avoid", "AVOID_THREAT", "avoid_" + node.label()));
                continue;
            }
            if (variant == 2 && node.actionId().toLowerCase(java.util.Locale.ROOT).contains("gather")) {
                nodes.add(new PlanDag.PlanNode(node.id() + "_trade", "TRADE_RESOURCE", "trade_" + node.label()));
                continue;
            }
            if (variant == 3 && index == original.nodes().size() - 1) {
                nodes.add(new PlanDag.PlanNode(node.id() + "_verify", "VERIFY_OUTCOME", "verify_" + node.label()));
            } else {
                nodes.add(node);
            }
        }
        List<PlanDag.PlanEdge> edges = new ArrayList<>();
        for (int i = 1; i < nodes.size(); i++) {
            edges.add(new PlanDag.PlanEdge(nodes.get(i - 1).id(), nodes.get(i).id()));
        }
        return new PlanDag(nodes, edges, original.goalType() + "_alt_" + variant);
    }

    private static boolean contains(List<PlanDag.PlanNode> nodes, String nodeId) {
        return nodes.stream().anyMatch(node -> node.id().equals(nodeId));
    }

    private static double quality(PlanDag alternative, PlanDag original) {
        if (alternative == null || original == null || original.nodes().isEmpty()) {
            return 0.0D;
        }
        double coverage = Math.min(1.0D, alternative.nodes().size() / (double) original.nodes().size());
        double continuity = alternative.edges().size() >= Math.max(0, alternative.nodes().size() - 1) ? 1.0D : 0.6D;
        return (coverage * 0.7D) + (continuity * 0.3D);
    }
}
