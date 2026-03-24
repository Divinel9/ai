package dev.aicompanion.mod.voice;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class VoicePrioritySorter {
    public List<VoiceTask> sortByPriority(List<VoiceTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        List<VoiceTask> sorted = new ArrayList<>(tasks);
        sorted.sort(Comparator
            .comparingInt((VoiceTask task) -> task.context().priorityWeight()).reversed()
            .thenComparingLong(VoiceTask::queuedTick));
        return List.copyOf(sorted);
    }

    public record VoiceTask(String id, TtsPriorityContext context, long queuedTick) {
    }
}
