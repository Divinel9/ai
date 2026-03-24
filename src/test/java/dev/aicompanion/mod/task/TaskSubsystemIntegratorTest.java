package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

final class TaskSubsystemIntegratorTest {
    private static final Path TASK_SOURCE_ROOT = Path.of("src/main/java/dev/aicompanion/mod/task");

    @Test
    void staggeredSchedulerCoversEveryManagedInvokerExactlyOncePerCycleWindow() {
        TaskSubsystemIntegrator integrator = new TaskSubsystemIntegrator();
        int invokerCount = integrator.managedInvokerCountForTest();
        Set<Integer> scheduled = new HashSet<>();
        assertTrue(integrator.scheduledIndicesForTest(1L).isEmpty());
        for (int cycleIndex = 0; cycleIndex < integrator.staggerCycleForTest(); cycleIndex++) {
            long tick = (long) cycleIndex * integrator.staggerIntervalTicksForTest();
            List<Integer> indices = integrator.scheduledIndicesForTest(tick);
            for (int index : indices) {
                assertEquals(cycleIndex, Math.floorMod(index, integrator.staggerCycleForTest()));
                assertTrue(scheduled.add(index), "duplicate scheduled index " + index);
            }
        }
        assertEquals(invokerCount, scheduled.size());
    }

    @Test
    void integratorCoversEveryTaskSourceExceptIntegratorAndEntryPoint() throws Exception {
        TaskSubsystemIntegrator integrator = new TaskSubsystemIntegrator();
        try (Stream<Path> files = Files.walk(TASK_SOURCE_ROOT)) {
            long expectedManagedFiles = files
                .filter(path -> path.toString().endsWith(".java"))
                .filter(path -> !path.getFileName().toString().equals("TaskSubsystemIntegrator.java"))
                .filter(path -> !path.getFileName().toString().equals("TaskController.java"))
                .count();
            assertEquals(expectedManagedFiles, integrator.managedInvokerCountForTest());
        }
    }

    @Test
    void taskControllerConstructsSubsystemIntegratorField() throws ReflectiveOperationException {
        TaskController controller = new TaskController();
        Field field = TaskController.class.getDeclaredField("taskSubIntegrator");
        field.setAccessible(true);
        Object value = field.get(controller);
        assertNotNull(value);
        assertInstanceOf(TaskSubsystemIntegrator.class, value);
    }
}
