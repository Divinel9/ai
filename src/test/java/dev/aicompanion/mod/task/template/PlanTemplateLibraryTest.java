package dev.aicompanion.mod.task.template;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanTemplateLibraryTest {
    @Test
    void testMiningTemplateFound() {
        PlanTemplateLibrary library = new PlanTemplateLibrary();
        library.registerTemplate("mine", new PlanDag(List.of(new PlanDag.PlanNode("1", "DIG_TERRAIN", "mine")), List.of(), "mine"));
        assertTrue(library.findTemplate("mine").isPresent());
    }
}
