package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class EnvironmentTaskGeneratorTest {
    private final EnvironmentTaskGenerator generator = new EnvironmentTaskGenerator();

    @Test
    void enemyObservationGeneratesCombatTask() {
        assertEquals("combat", generator.generate(List.of("enemy_nearby"), Set.of()).getFirst().id());
    }

    @Test
    void duplicateActiveTaskIsSkipped() {
        assertTrue(generator.generate(List.of("enemy_nearby"), Set.of("combat")).isEmpty());
    }

    @Test
    void emptyObservationsGenerateNothing() {
        assertTrue(generator.generate(List.of(), Set.of()).isEmpty());
    }

    @Test
    void boundaryCatchFallsBackToIdleTask() {
        List<String> broken = new java.util.AbstractList<>() {
            @Override
            public String get(int index) {
                throw new IllegalStateException("broken");
            }

            @Override
            public int size() {
                return 1;
            }
        };
        assertEquals("idle", generator.generate(broken, Set.of()).get(0).id());
    }
}
