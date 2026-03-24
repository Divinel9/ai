package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class LearningProgressDataTest {
    @Test
    void testStatusCodeGenerated() {
        String code = new LearningProgressData().toStatusCode(
            Map.of("mining", 80, "building", 40),
            Map.of("mining", 0.7f, "building", 0.5f)
        );

        assertTrue(code.startsWith("learning:progress:skills=2:top="));
    }
}
