package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TtsSpeedAdjusterTest {
    @Test void combatSpeed() { assertEquals(1.5D, TtsSpeedAdjuster.getSpeed(TtsPriorityContext.COMBAT)); }
    @Test void normalSpeed() { assertEquals(1.2D, TtsSpeedAdjuster.getSpeed(TtsPriorityContext.NORMAL)); }
    @Test void casualSpeed() { assertEquals(1.0D, TtsSpeedAdjuster.getSpeed(TtsPriorityContext.CASUAL)); }
}
