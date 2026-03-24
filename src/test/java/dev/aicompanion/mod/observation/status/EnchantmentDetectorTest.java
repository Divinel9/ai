package dev.aicompanion.mod.observation.status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EnchantmentDetectorTest {
    @Test
    void testEmptyDetection() {
        var detector = new EnchantmentDetector();
        var result = detector.detectEnchantments(null);
        assertTrue(result.isEmpty());
    }

    @Test
    void testNormalizeStripsMinecraftPrefix() {
        var info = new EnchantmentDetector.EnchantmentInfo("minecraft:sharpness", 4);
        assertEquals("sharpness", info.enchantmentId());
        assertEquals(4, info.level());
    }

    @Test
    void testLevelMinimumIsOne() {
        var info = new EnchantmentDetector.EnchantmentInfo("protection", 0);
        assertEquals(1, info.level());
    }
}
