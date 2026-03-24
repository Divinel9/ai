package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class NullGuardCheckerTest {
    @Test
    void testNullFieldDetected() {
        List<String> risks = new NullGuardChecker().checkNullRisks("ok", null, 3);

        assertTrue(risks.contains("quality:null_guard:index=1"));
    }
}
