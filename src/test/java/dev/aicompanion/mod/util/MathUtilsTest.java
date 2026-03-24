package dev.aicompanion.mod.util;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class MathUtilsTest {
    @Test void clampDouble() { assertEquals(5.0, MathUtils.clamp(10.0, 0.0, 5.0)); }
    @Test void clampInt() { assertEquals(0, MathUtils.clamp(-5, 0, 100)); }
    @Test void lerp() { assertEquals(5.0, MathUtils.lerp(0, 10, 0.5), 0.01); }
    @Test void smoothStep() { double v = MathUtils.smoothStep(0, 1, 0.5); assertTrue(v > 0.4 && v < 0.6); }
}
