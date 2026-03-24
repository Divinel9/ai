package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;

public final class TaskMigrationHandler {
    public static final int MIGRATION_COST_TICKS = 10;

    public MigrationResult migrate(CompanionTask task, String fromDomain, String toDomain) {
        String taskId = task == null ? "" : task.id();
        String source = fromDomain == null ? "unknown" : fromDomain;
        String target = toDomain == null ? "unknown" : toDomain;
        return new MigrationResult(taskId, source, target, MIGRATION_COST_TICKS, "task:migration:from=" + source + ":to=" + target);
    }

    public record MigrationResult(String taskId, String fromDomain, String toDomain, int migrationCostTicks, String statusCode) {}
}
