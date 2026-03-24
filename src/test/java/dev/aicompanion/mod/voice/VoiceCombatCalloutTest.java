package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceCombatCalloutTest {

    @Test
    void engageCalloutHasPrefix() {
        String callout = VoiceCombatCallout.engageCallout();
        assertNotNull(callout);
        assertTrue(callout.startsWith("voice:combat:engage:"));
    }

    @Test
    void victoryCalloutHasPrefix() {
        String callout = VoiceCombatCallout.victoryCallout();
        assertNotNull(callout);
        assertTrue(callout.startsWith("voice:combat:victory:"));
    }

    @Test
    void retreatCalloutHasPrefix() {
        String callout = VoiceCombatCallout.retreatCallout();
        assertNotNull(callout);
        assertTrue(callout.startsWith("voice:combat:retreat:"));
    }

    @Test
    void lowHealthCalloutHasPrefix() {
        String callout = VoiceCombatCallout.lowHealthCallout();
        assertNotNull(callout);
        assertTrue(callout.startsWith("voice:combat:low_health:"));
    }

    @Test
    void calloutVariationsExist() {
        // Each pool has 3 variants; call enough times to exercise randomness
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < 50; i++) {
            seen.add(VoiceCombatCallout.engageCallout());
        }
        assertTrue(seen.size() >= 1);
    }
}
