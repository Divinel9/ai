package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.TaskCollaborationPlanner;
import dev.aicompanion.mod.task.TaskHistoryBrowser;
import dev.aicompanion.mod.task.TaskProgressVisualizer;
import dev.aicompanion.mod.task.TaskQueueOptimizer;
import dev.aicompanion.mod.task.TaskSuggestionEngine;
import java.util.Map;

public final class TaskContextProvider implements ContextProvider {
    private final TaskSuggestionEngine suggestionEngine = new TaskSuggestionEngine();
    private final TaskQueueOptimizer queueOptimizer = new TaskQueueOptimizer();
    private final TaskProgressVisualizer progressVisualizer = new TaskProgressVisualizer();
    private final TaskHistoryBrowser historyBrowser = new TaskHistoryBrowser();
    private final TaskCollaborationPlanner collaborationPlanner = new TaskCollaborationPlanner();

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
        ContextProviderSupport.put(values, "optimized", this.queueOptimizer.statusCode(companion.getTaskQueue().snapshot(), companion.getPerceptionSnapshot()));
        ContextProviderSupport.put(values, "progress", this.progressVisualizer.describe(companion.getTaskQueue().peek().orElse(null), companion.getTaskQueue(), currentTick).statusCode());
        ContextProviderSupport.put(values, "history", this.historyBrowser.browse(companion.getTaskQueue().getTaskHistory()).statusCode());
        ContextProviderSupport.put(values, "collab", this.collaborationPlanner.plan(companion.getTaskQueue().snapshot(), companion.getPerceptionSnapshot().ownerVisible() ? 2 : 1).statusCode());
        return values;
    }
}
