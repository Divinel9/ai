package dev.aicompanion.mod.util;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class TickTimerTest {
    @Test void expiresAfterTicks() { TickTimer t = new TickTimer(3); assertFalse(t.tick()); assertFalse(t.tick()); assertTrue(t.tick()); }
    @Test void resetWorks() { TickTimer t = new TickTimer(1); t.tick(); assertTrue(t.isExpired()); t.reset(2); assertFalse(t.isExpired()); }
}
