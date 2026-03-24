package dev.aicompanion.mod.util;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class CooldownManagerTest {
    @Test void cooldownWorks() { CooldownManager m = new CooldownManager(); m.set("a", 3); assertFalse(m.isReady("a")); m.tick(); m.tick(); m.tick(); assertTrue(m.isReady("a")); }
    @Test void remainingCorrect() { CooldownManager m = new CooldownManager(); m.set("b", 5); assertEquals(5, m.remaining("b")); }
}
