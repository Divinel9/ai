package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class LearningFromFailureTest {

    static final class FailureLearningEngine {
        private final Map<String, List<String>> failureLog = new HashMap<>();
        private final Map<String, String> derivedStrategies = new HashMap<>();

        void recordFailure(String action, String reason) {
            failureLog.computeIfAbsent(action, k -> new ArrayList<>()).add(reason);

            List<String> reasons = failureLog.get(action);
            if (reasons.size() >= 3) {
                String mostCommon = reasons.stream()
                    .reduce((a, b) -> countOccurrences(reasons, a) >= countOccurrences(reasons, b) ? a : b)
                    .orElse("unknown");
                derivedStrategies.put(action, "avoid:" + mostCommon);
            }
        }

        Optional<String> getStrategy(String action) {
            return Optional.ofNullable(derivedStrategies.get(action));
        }

        int failureCount(String action) {
            return failureLog.getOrDefault(action, List.of()).size();
        }

        boolean hasLearnedFrom(String action) {
            return derivedStrategies.containsKey(action);
        }

        private long countOccurrences(List<String> list, String item) {
            return list.stream().filter(s -> s.equals(item)).count();
        }
    }

    @Test
    void tracksFailuresAndDerivesStrategy() {
        FailureLearningEngine engine = new FailureLearningEngine();

        engine.recordFailure("gather_diamond", "no_ore_nearby");
        engine.recordFailure("gather_diamond", "no_ore_nearby");
        assertFalse(engine.hasLearnedFrom("gather_diamond"));

        engine.recordFailure("gather_diamond", "no_ore_nearby");
        assertTrue(engine.hasLearnedFrom("gather_diamond"));
        assertEquals("avoid:no_ore_nearby", engine.getStrategy("gather_diamond").orElseThrow());
    }

    @Test
    void countFailures() {
        FailureLearningEngine engine = new FailureLearningEngine();

        engine.recordFailure("explore_cave", "dead_end");
        engine.recordFailure("explore_cave", "hostile_mob");

        assertEquals(2, engine.failureCount("explore_cave"));
        assertEquals(0, engine.failureCount("gather_wood"));
    }

    @Test
    void strategyReflectsMostCommonReason() {
        FailureLearningEngine engine = new FailureLearningEngine();

        engine.recordFailure("farm_wheat", "no_seeds");
        engine.recordFailure("farm_wheat", "no_water");
        engine.recordFailure("farm_wheat", "no_seeds");

        assertEquals("avoid:no_seeds", engine.getStrategy("farm_wheat").orElseThrow());
    }
}
