package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class LearningStylePreferenceTest {
    @Test
    void testObservationPreferred() {
        String preferred = new LearningStylePreference().getPreferredStyle(
            Map.of("observation", 0.8f, "instruction", 0.5f, "trial", 0.4f)
        );

        assertEquals("observation", preferred);
    }
}
