package dev.aicompanion.mod.task.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TaskSimulatorTest {
    private final TaskSimulator simulator = new TaskSimulator();

    @Test
    void enoughResourcesGiveHighSuccessChance() {
        assertTrue(simulator.simulate("mine", Map.of("pickaxe", 1)).successChance() > 0.8D);
    }

    @Test
    void missingResourcesAreReported() {
        assertTrue(simulator.simulate("build", Map.of()).missingResources().contains("blocks"));
    }

    @Test
    void mineTaskHasPositiveDuration() {
        assertTrue(simulator.simulate("mine", Map.of("pickaxe", 1)).estimatedTicks() > 0L);
    }
}
