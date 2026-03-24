package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TaskEventBusTest {
    @Test
    void testEventDelivered() {
        TaskEventBus bus = new TaskEventBus();
        bus.subscribe("danger", "taskA");
        bus.publish("danger", "lava");
        assertTrue(bus.channel().receive("taskA").isPresent());
    }
}
