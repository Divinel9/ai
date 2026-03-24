package dev.aicompanion.mod.task.multitask;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class DependencyChainResolver {
    public static final int MAX_CHAIN_DEPTH = 15;

    public List<CompanionTask> resolveChain(CompanionTask target, Map<String, List<String>> dependencies) {
        if (target == null) {
            return List.of();
        }
        List<CompanionTask> chain = new ArrayList<>();
        chain.add(target);
        if (dependencies == null || dependencies.isEmpty()) {
            return List.copyOf(chain);
        }
        ArrayDeque<String> queue = new ArrayDeque<>(dependencies.getOrDefault(target.id(), List.of()));
        Set<String> seen = new HashSet<>();
        while (!queue.isEmpty() && chain.size() < MAX_CHAIN_DEPTH) {
            String dependencyId = queue.removeFirst();
            if (!seen.add(dependencyId)) {
                continue;
            }
            chain.add(new CompanionTask(dependencyId, dependencyId, "dependency_chain", new JsonObject(), 0L, ""));
            queue.addAll(dependencies.getOrDefault(dependencyId, List.of()));
        }
        return List.copyOf(chain);
    }
}
