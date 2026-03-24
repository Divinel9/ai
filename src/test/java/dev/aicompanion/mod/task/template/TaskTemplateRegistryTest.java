package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TaskTemplateRegistryTest {
    private final TaskTemplateRegistry registry = new TaskTemplateRegistry();

    @Test
    void registeredTemplateCreatesTask() {
        registry.register("mine_basic", new TaskTemplateRegistry.TaskTemplate("mine", Map.of("priority", "2", "estimatedTicks", "150")));
        assertEquals("mine", registry.create("mine_basic", Map.of()).orElseThrow().id());
    }

    @Test
    void missingTemplateReturnsEmpty() {
        assertTrue(registry.create("missing", Map.of()).isEmpty());
    }

    @Test
    void oldestTemplateIsEvictedAfterLimit() {
        for (int i = 0; i < 31; i++) {
            registry.register("template_" + i, new TaskTemplateRegistry.TaskTemplate("mine", Map.of()));
        }
        assertFalse(registry.hasTemplate("template_0"));
    }
}
