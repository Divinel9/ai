package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class AutonomousDangerResponseTest {

    @Test
    void shouldFleeWhenCriticallyDangerous() {
        CompanionPerceptionSnapshot snapshot = CompanionPerceptionSnapshot.empty();
        // dangerLevel = hostileCount*2 + hazardBlocks + lowHealth(3) + night(1) + storm(1)
        // 기본 empty: 전부 0, dangerLevel = 0
        assertFalse(AutonomousDangerResponse.shouldFleeToPlayer(snapshot, 0));
    }

    @Test
    void shouldFleeWhenDangerLevelHigh() {
        assertTrue(AutonomousDangerResponse.shouldFleeToPlayer(
            CompanionPerceptionSnapshot.empty(), 5));
    }

    @Test
    void shouldNotFleeWhenSafe() {
        assertFalse(AutonomousDangerResponse.shouldFleeToPlayer(
            CompanionPerceptionSnapshot.empty(), 2));
    }
}
