package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

final class HumorInjectorTest {
    @Test void noHumorInCombat() { assertFalse(HumorInjector.isAppropriate(true, false)); }
    @Test void humorAllowedWhenSafe() { assertTrue(HumorInjector.isAppropriate(false, false)); }
    @Test void hasFiveCodes() { assertTrue(HumorInjector.HUMOR_CODES.length >= 5); }

    @Test
    void testHumorChance() {
        assertTrue(HumorInjector.shouldInjectHumor(new Random() {
            @Override
            public double nextDouble() {
                return 0.05D;
            }
        }));
        assertFalse(HumorInjector.shouldInjectHumor(new Random() {
            @Override
            public double nextDouble() {
                return 0.15D;
            }
        }));
        assertEquals("dialogue:humor:joke:v1", HumorInjector.selectHumorCode(new Random(0L)));
    }
}
