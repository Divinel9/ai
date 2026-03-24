package dev.aicompanion.mod.task;

import java.util.Locale;

public final class TaskResourceChecker {
    public ResourceCheck inspect(CompanionTask task, String inventorySummary) {
        String focus = TaskSurfaceSupport.primaryTarget(task);
        int requiredUnits = TaskSurfaceSupport.requestedAmount(task);
        String normalizedInventory = inventorySummary == null ? "" : inventorySummary.toLowerCase(Locale.ROOT);
        boolean ready = focus.isBlank() || "general".equals(focus) || normalizedInventory.contains(focus);
        return new ResourceCheck(ready, requiredUnits, focus);
    }

    public record ResourceCheck(boolean ready, int requiredUnits, String focus) {
        public ResourceCheck {
            requiredUnits = Math.max(0, requiredUnits);
            focus = focus == null || focus.isBlank() ? "general" : focus;
        }

        public String statusCode() {
            return "task:resource:ready=" + this.ready + ":required=" + this.requiredUnits + ":focus=" + this.focus;
        }
    }
}
