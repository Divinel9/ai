package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Map;

public final class MultitaskMetricsDashboard {
    public static final int DASHBOARD_UPDATE_INTERVAL = 200;

    public String generateDashboard(Map<String, Float> metrics, List<CompanionTask> activeTasks) {
        int taskCount = activeTasks == null ? 0 : (int) activeTasks.stream().filter(task -> task != null && !task.isTerminal()).count();
        int metricCount = metrics == null ? 0 : metrics.size();
        return "task:multitask:dashboard:tasks=" + taskCount + ":metrics=" + metricCount;
    }
}
