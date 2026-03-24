package dev.aicompanion.mod.task.template;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class PlanTemplateLibrary {
    public static final int MAX_TEMPLATES = 50;

    private final LinkedHashMap<String, PlanDag> templates = new LinkedHashMap<>();

    public Optional<PlanDag> findTemplate(String goalType) {
        if (goalType == null || goalType.isBlank()) {
            return Optional.empty();
        }
        PlanDag dag = this.templates.get(goalType);
        return dag == null ? Optional.empty() : Optional.of(dag);
    }

    public void registerTemplate(String goalType, PlanDag template) {
        if (goalType == null || goalType.isBlank() || template == null) {
            return;
        }
        this.templates.put(goalType, template);
        while (this.templates.size() > MAX_TEMPLATES) {
            String oldest = this.templates.keySet().iterator().next();
            this.templates.remove(oldest);
        }
    }
}
