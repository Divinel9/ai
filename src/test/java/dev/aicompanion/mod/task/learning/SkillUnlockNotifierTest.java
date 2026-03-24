package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class SkillUnlockNotifierTest {
    @Test
    void testAdvancedMiningUnlocked() {
        String code = new SkillUnlockNotifier().checkUnlock("mining", Map.of("tool_use", 25)).orElseThrow();

        assertEquals("learning:unlock:skill=mining", code);
    }
}
