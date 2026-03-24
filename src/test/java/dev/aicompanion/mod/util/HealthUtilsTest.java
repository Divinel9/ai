package dev.aicompanion.mod.util;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class HealthUtilsTest {
    @Test void percentCorrect() { assertEquals(50, HealthUtils.percent(10, 20)); }
    @Test void tierHealthy() { assertEquals("healthy", HealthUtils.tier(18, 20)); }
    @Test void tierWounded() { assertEquals("wounded", HealthUtils.tier(8, 20)); }
    @Test void tierCritical() { assertEquals("critical", HealthUtils.tier(3, 20)); }
    @Test void isCritical() { assertTrue(HealthUtils.isCritical(3, 20)); assertFalse(HealthUtils.isCritical(10, 20)); }
}
