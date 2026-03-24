package dev.aicompanion.mod.task.planning;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class PlanMergeEngine {
    public static final double MERGE_SIMILARITY_THRESHOLD = 0.6D;

    public PlanDag merge(PlanDag planA, PlanDag planB) {
        if (planA == null) {
            return planB == null ? new PlanDag(List.of(), List.of(), "generic") : planB;
        }
        if (planB == null) {
            return planA;
        }
        List<PlanDag.PlanNode> mergedNodes = new ArrayList<>(planA.nodes());
        Set<String> existingActions = new LinkedHashSet<>();
        Map<String, PlanDag.PlanNode> canonicalByFamily = new LinkedHashMap<>();
        for (PlanDag.PlanNode node : mergedNodes) {
            existingActions.add(signature(node));
            canonicalByFamily.putIfAbsent(family(node.actionId()), node);
        }
        for (PlanDag.PlanNode node : planB.nodes()) {
            PlanDag.PlanNode canonical = canonicalByFamily.get(family(node.actionId()));
            if (canonical != null && similarity(canonical, node) >= MERGE_SIMILARITY_THRESHOLD) {
                continue;
            }
            if (!existingActions.contains(signature(node))) {
                mergedNodes.add(node);
                existingActions.add(signature(node));
                canonicalByFamily.putIfAbsent(family(node.actionId()), node);
            }
        }
        List<PlanDag.PlanEdge> mergedEdges = dedupeEdges(planA.edges(), planB.edges());
        return new PlanDag(mergedNodes, mergedEdges, planA.goalType().equals("generic") ? planB.goalType() : planA.goalType());
    }

    private static String signature(PlanDag.PlanNode node) {
        return node.actionId() + ":" + node.label();
    }

    private static List<PlanDag.PlanEdge> dedupeEdges(List<PlanDag.PlanEdge> a, List<PlanDag.PlanEdge> b) {
        List<PlanDag.PlanEdge> merged = new ArrayList<>(a);
        Set<String> signatures = new LinkedHashSet<>();
        for (PlanDag.PlanEdge edge : merged) {
            signatures.add(edge.fromId() + "->" + edge.toId());
        }
        for (PlanDag.PlanEdge edge : b) {
            String signature = edge.fromId() + "->" + edge.toId();
            if (signatures.add(signature)) {
                merged.add(edge);
            }
        }
        return merged;
    }

    private static double similarity(PlanDag.PlanNode a, PlanDag.PlanNode b) {
        if (a == null || b == null) {
            return 0.0D;
        }
        double score = family(a.actionId()).equals(family(b.actionId())) ? 0.6D : 0.0D;
        if (normalize(a.label()).equals(normalize(b.label()))) {
            score += 0.4D;
        } else if (normalize(a.label()).contains(normalize(b.label())) || normalize(b.label()).contains(normalize(a.label()))) {
            score += 0.2D;
        }
        return Math.min(1.0D, score);
    }

    private static String family(String actionId) {
        String normalized = normalize(actionId);
        int separator = normalized.indexOf('_');
        return separator > 0 ? normalized.substring(0, separator) : normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
