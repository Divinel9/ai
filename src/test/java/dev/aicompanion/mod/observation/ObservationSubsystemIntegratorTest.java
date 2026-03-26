package dev.aicompanion.mod.observation;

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

final class ObservationSubsystemIntegratorTest {
    private static final Path OBSERVATION_SOURCE_ROOT = Path.of("src/main/java/dev/aicompanion/mod/observation");

    @Test
    void staggeredSchedulerCoversEveryManagedInvokerExactlyOncePerCycleWindow() {
        ObservationSubsystemIntegrator integrator = new ObservationSubsystemIntegrator();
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
    void integratorCoversEveryObservationSourceExceptIntegratorAndEntryPoint() throws Exception {
        ObservationSubsystemIntegrator integrator = new ObservationSubsystemIntegrator();
        try (Stream<Path> files = Files.walk(OBSERVATION_SOURCE_ROOT)) {
            long expectedManagedFiles = files
                .filter(path -> path.toString().endsWith(".java"))
                .filter(path -> !path.getFileName().toString().equals("ObservationSubsystemIntegrator.java"))
                .filter(path -> !path.getFileName().toString().equals("ObservationSystem.java"))
                // Exclude non-observer utility types (interface + data records)
                .filter(path -> !path.getFileName().toString().equals("EnvironmentObserver.java"))
                .filter(path -> !path.getFileName().toString().equals("ObservationBundle.java"))
                .filter(path -> !path.getFileName().toString().equals("ObservationResult.java"))
                .count();
            assertEquals(expectedManagedFiles, integrator.managedInvokerCountForTest());
        }
    }

    @Test
    void observationSystemConstructsSubsystemIntegratorField() throws ReflectiveOperationException {
        ObservationSystem system = new ObservationSystem();
        Field field = ObservationSystem.class.getDeclaredField("obsSubIntegrator");
        field.setAccessible(true);
        Object value = field.get(system);
        assertNotNull(value);
        assertInstanceOf(ObservationSubsystemIntegrator.class, value);
    }
}
