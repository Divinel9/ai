package dev.aicompanion.mod.task;

import dev.aicompanion.mod.task.template.TaskTemplateRegistry;
import java.util.Map;
import java.util.Optional;

public final class TaskTemplateLibrary {
    private final TaskTemplateRegistry registry = new TaskTemplateRegistry();

    public TaskTemplateLibrary() {
        registerDefaults();
    }

    public void registerDefaults() {
        this.registry.register("repair", new TaskTemplateRegistry.TaskTemplate("AUTO_REPAIR", Map.of("priority_name", "HIGH", "target", "tool")));
        this.registry.register("cleanup", new TaskTemplateRegistry.TaskTemplate("AUTO_CLEANUP", Map.of("priority_name", "NORMAL", "target", "drops")));
        this.registry.register("patrol", new TaskTemplateRegistry.TaskTemplate("AUTO_PATROL", Map.of("priority_name", "HIGH", "target", "perimeter")));
    }

    public Optional<CompanionTask> create(String templateId, Map<String, Object> params) {
        return this.registry.createFromTemplate(TaskRound2Support.normalize(templateId), params);
    }

    public String statusCode() {
        return "task:template_library:defaults=3";
    }
}
