package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class DangerAlertLevelTest {
    @Test void caution() { assertEquals(DangerAlertLevel.CAUTION, DangerAlertLevel.classify(2, 0.8D, 10.0D)); }
    @Test void warning() { assertEquals(DangerAlertLevel.WARNING, DangerAlertLevel.classify(4, 0.4D, 10.0D)); }
    @Test void danger() { assertEquals(DangerAlertLevel.DANGER, DangerAlertLevel.classify(6, 0.2D, 3.0D)); }
}
