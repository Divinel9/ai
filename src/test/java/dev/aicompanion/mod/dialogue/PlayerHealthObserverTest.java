package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PlayerHealthObserverTest {
    @Test void lowHealth() { assertEquals("dialogue:player_health_low", new PlayerHealthObserver().checkHealth(4f, 20f).orElseThrow()); }
    @Test void criticalHealth() { assertEquals("dialogue:player_health_critical", new PlayerHealthObserver().checkHealth(2f, 20f).orElseThrow()); }
    @Test void healthyNoWarning() { assertTrue(new PlayerHealthObserver().checkHealth(16f, 20f).isEmpty()); }
}
