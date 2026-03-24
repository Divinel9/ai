package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceResponseVariationTest {

    @Test
    void varySuffixesBaseCode() {
        String result = VoiceResponseVariation.vary("voice:test", 0L);
        assertTrue(result.startsWith("voice:test:"));
    }

    @Test
    void variantIsWithinRange() {
        for (long seed = 0; seed < 10; seed++) {
            String result = VoiceResponseVariation.vary("base", seed);
            String suffix = result.substring(result.lastIndexOf(':') + 1);
            int variant = Integer.parseInt(suffix);
            assertTrue(variant >= 1 && variant <= 3);
        }
    }

    @Test
    void nullBaseReturnsUnknown() {
        assertEquals("voice:unknown:1", VoiceResponseVariation.vary(null, 5L));
    }

    @Test
    void blankBaseReturnsUnknown() {
        assertEquals("voice:unknown:1", VoiceResponseVariation.vary("  ", 5L));
    }

    @Test
    void customMaxVariations() {
        for (long seed = 0; seed < 20; seed++) {
            String result = VoiceResponseVariation.vary("voice:x", seed, 5);
            String suffix = result.substring(result.lastIndexOf(':') + 1);
            int variant = Integer.parseInt(suffix);
            assertTrue(variant >= 1 && variant <= 5);
        }
    }

    @Test
    void zeroMaxVariationsClampedToOne() {
        String result = VoiceResponseVariation.vary("voice:x", 99L, 0);
        assertTrue(result.endsWith(":1"));
    }
}
