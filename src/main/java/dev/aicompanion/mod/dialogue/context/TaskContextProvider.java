package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.TaskSuggestionEngine;
import java.util.Map;

public final class TaskContextProvider implements ContextProvider {
    private final TaskSuggestionEngine suggestionEngine = new TaskSuggestionEngine();

    @Override
    public String key() {
        return "task";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        long currentTick = companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        ContextProviderSupport.put(values, "queue", companion.getTaskQueue().snapshotSummary());
        ContextProviderSupport.put(values, "recent", companion.getBehaviorSettings().getLastWorkCycleSummary());
        ContextProviderSupport.put(values, "suggestion", this.suggestionEngine.statusCode(companion, currentTick));
        return values;
    }
}
