package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.BossPatternRecognizer;
import org.junit.jupiter.api.Test;

final class BossPatternRecognizerTest {
    @Test
    void testPatternRecording() {
        BossPatternRecognizer recognizer = new BossPatternRecognizer();
        recognizer.recordPattern("boss.slam", 0L);
        recognizer.recordPattern("boss.spin", 2L);
        recognizer.recordPattern("boss.spin", 5L);

        assertEquals(2, recognizer.getRecentPatterns().size());
        assertEquals("boss.slam", recognizer.getRecentPatterns().get(0));
    }

    @Test
    void testAttackTimingAverage() {
        BossPatternRecognizer recognizer = new BossPatternRecognizer();
        recognizer.recordAttackTiming(10L);
        recognizer.recordAttackTiming(20L);
        recognizer.recordAttackTiming(35L);

        assertEquals(12.5D, recognizer.getAverageAttackInterval(), 1.0E-6D);
    }

    @Test
    void testSafeDistanceByBossType() {
        BossPatternRecognizer recognizer = new BossPatternRecognizer();
        assertEquals(12.0D, recognizer.calculateSafeDistance("wither"), 1.0E-6D);
        assertEquals(15.0D, recognizer.calculateSafeDistance("ender_dragon"), 1.0E-6D);
        assertEquals(8.0D, recognizer.calculateSafeDistance("warden"), 1.0E-6D);
    }

    @Test
    void testVulnerabilityWindowDetection() {
        BossPatternRecognizer recognizer = new BossPatternRecognizer();
        recognizer.recordAttackTiming(100L);
        recognizer.recordAttackTiming(120L);

        assertTrue(recognizer.isVulnerableWindow(130L));
        assertFalse(recognizer.isVulnerableWindow(145L));
    }

    @Test
    void testStrategySelection() {
        BossPatternRecognizer recognizer = new BossPatternRecognizer();
        assertEquals(BossPatternRecognizer.BossStrategy.RANGE_KITE, recognizer.selectBossStrategy("wither"));
        recognizer.recordAttackTiming(100L);
        recognizer.recordAttackTiming(120L);
        assertEquals(BossPatternRecognizer.BossStrategy.HIT_AND_RUN, recognizer.selectBossStrategy("guardian"));
    }
}
