package dev.aicompanion.mod.task.planning;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class PlanComparator {
    public static final int DIFF_MAX_ENTRIES = 100;

    public PlanDiff compare(PlanDag planA, PlanDag planB) {
        Set<String> left = signatures(planA);
        Set<String> right = signatures(planB);
        List<String> added = difference(right, left);
        List<String> removed = difference(left, right);
        return new PlanDiff(added, removed, Math.min(DIFF_MAX_ENTRIES, added.size() + removed.size()));
    }

    private static Set<String> signatures(PlanDag dag) {
        Set<String> signatures = new LinkedHashSet<>();
        if (dag == null) {
            return signatures;
        }
        for (PlanDag.PlanNode node : dag.nodes()) {
            signatures.add(node.actionId() + ":" + node.label());
        }
        return signatures;
    }

    private static List<String> difference(Set<String> left, Set<String> right) {
        List<String> diff = new ArrayList<>();
        for (String value : left) {
            if (!right.contains(value) && diff.size() < DIFF_MAX_ENTRIES) {
                diff.add(value);
            }
        }
        return List.copyOf(diff);
    }

    public record PlanDiff(List<String> addedTasks, List<String> removedTasks, int entryCount) {
        public PlanDiff {
            addedTasks = addedTasks == null ? List.of() : List.copyOf(addedTasks);
            removedTasks = removedTasks == null ? List.of() : List.copyOf(removedTasks);
            entryCount = Math.max(0, entryCount);
        }
    }
}
