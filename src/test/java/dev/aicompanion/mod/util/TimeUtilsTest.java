package dev.aicompanion.mod.util;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class TimeUtilsTest {
    @Test void morning() { assertEquals("morning", TimeUtils.timeOfDay(1000)); }
    @Test void afternoon() { assertEquals("afternoon", TimeUtils.timeOfDay(8000)); }
    @Test void night() { assertEquals("night", TimeUtils.timeOfDay(15000)); }
    @Test void isDaytime() { assertTrue(TimeUtils.isDaytime(6000)); assertFalse(TimeUtils.isDaytime(18000)); }
    @Test void secondsToTicks() { assertEquals(100, TimeUtils.secondsToTicks(5)); }
}
