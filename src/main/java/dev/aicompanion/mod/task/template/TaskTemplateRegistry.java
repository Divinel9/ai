package dev.aicompanion.mod.task.template;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.scheduler.TaskEntry;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class TaskTemplateRegistry {
    public static final int MAX_TEMPLATES = 30;
    private final LinkedHashMap<String, TaskTemplate> templates = new LinkedHashMap<>();

    public void register(String templateId, TaskTemplate template) {
        if (templateId == null || templateId.isBlank() || template == null) {
            return;
        }
        this.templates.put(templateId, template);
        while (this.templates.size() > MAX_TEMPLATES) {
            String oldest = this.templates.keySet().iterator().next();
            this.templates.remove(oldest);
        }
    }

    public Optional<TaskEntry> create(String templateId, Map<String, String> params) {
        TaskTemplate template = this.templates.get(templateId);
        if (template == null) {
            return Optional.empty();
        }
        Map<String, String> merged = new LinkedHashMap<>(template.defaults());
        if (params != null) {
            merged.putAll(params);
        }
        long estimatedTicks = Long.parseLong(merged.getOrDefault("estimatedTicks", "200"));
        int priority = Integer.parseInt(merged.getOrDefault("priority", "1"));
        return Optional.of(new TaskEntry(template.type(), priority, estimatedTicks, merged));
    }

    public boolean hasTemplate(String templateId) {
        return this.templates.containsKey(templateId);
    }

    public Optional<CompanionTask> createFromTemplate(String templateId, Map<String, Object> params) {
        TaskTemplate template = this.templates.get(templateId);
        if (template == null) {
            return Optional.empty();
        }
        JsonObject json = new JsonObject();
        template.defaults().forEach((key, value) -> json.addProperty(key, value));
        if (params != null) {
            params.forEach((key, value) -> json.addProperty(key, value == null ? "" : String.valueOf(value)));
        }
        CompanionTask task = new CompanionTask(template.type(), "template:" + templateId, "template", json, 0L, "");
        String priorityValue = template.defaults().getOrDefault("priority_name", "NORMAL");
        task.setPriority(TaskPriority.valueOf(priorityValue.toUpperCase(java.util.Locale.ROOT)));
        return Optional.of(task);
    }

    public record TaskTemplate(String type, Map<String, String> defaults) {
        public TaskTemplate {
            type = type == null ? "" : type;
            defaults = Map.copyOf(defaults == null ? Map.of() : defaults);
        }
    }
}
