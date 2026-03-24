package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.*;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class MistakeSimulatorTest {

    @Test
    void baseMistakeChanceIsLow() {
        MistakeSimulator sim = new MistakeSimulator(new Random(42));
        int mistakes = 0;
        for (int i = 0; i < 1000; i++) {
            if (sim.shouldMakeMistake(1.0)) mistakes++;
        }
        assertTrue(mistakes > 0 && mistakes < 100, "mistakes=" + mistakes);
    }

    @Test
    void learningReducesMistakeChance() {
        MistakeSimulator sim = new MistakeSimulator(new Random(42));
        sim.recordMistake();
        sim.recordMistake();
        sim.recordMistake();
        // 3번 실수 후 확률 감소
        int mistakes = 0;
        for (int i = 0; i < 1000; i++) {
            if (sim.shouldMakeMistake(1.0)) mistakes++;
        }
        assertTrue(mistakes < 50, "mistakes after learning=" + mistakes);
    }

    @Test
    void confidenceIncreasesWithStreak() {
        MistakeSimulator sim = new MistakeSimulator();
        assertEquals(0.5, sim.confidenceFromStreak(), 0.01);
        for (int i = 0; i < 10; i++) sim.recordSuccess();
        assertEquals(1.0, sim.confidenceFromStreak(), 0.01);
    }

    @Test
    void hesitationTicksInRange() {
        MistakeSimulator sim = new MistakeSimulator(new Random(42));
        int ticks = sim.hesitationTicks();
        assertTrue(ticks >= 20 && ticks <= 60, "ticks=" + ticks);
    }

    @Test
    void experiencedAfterTenActions() {
        MistakeSimulator sim = new MistakeSimulator();
        assertFalse(sim.isExperienced(9));
        assertTrue(sim.isExperienced(10));
    }

    @Test
    void resetClearsState() {
        MistakeSimulator sim = new MistakeSimulator();
        sim.recordMistake();
        sim.recordSuccess();
        sim.reset();
        assertEquals(0.5, sim.confidenceFromStreak(), 0.01);
    }

    @Test
    void testMineMistakeRate() {
        MistakeSimulator sim = new MistakeSimulator(new Random(42));
        int count = 0;
        for (int i = 0; i < 1000; i++) {
            if (sim.shouldMineAdjacentBlock()) count++;
        }
        assertTrue(count > 0 && count < 60, "count=" + count);
    }

    @Test
    void testBuildMistakeRate() {
        MistakeSimulator sim = new MistakeSimulator(new Random(42));
        int count = 0;
        for (int i = 0; i < 1000; i++) {
            if (sim.shouldMisplaceBlock()) count++;
        }
        assertTrue(count > 0 && count < 40, "count=" + count);
    }

    @Test
    void testMistakeStatusCode() {
        MistakeSimulator sim = new MistakeSimulator();
        assertEquals("mistake:oops", sim.onMistake());
        assertEquals(20, sim.getCorrectionDelayTicks());
    }

    @Test
    void testMistakeLearning() {
        MistakeSimulator sim = new MistakeSimulator();
        sim.recordMistake("mining");
        sim.recordMistake("mining");
        assertEquals(0.25D, sim.getLearnedMistakeMultiplier("mining"), 1.0E-6D);
    }

    @Test
    void testFatigueMistakeRate() {
        assertEquals(2.0D, new MistakeSimulator().getFatigueMultiplier(true), 1.0E-6D);
    }

    @Test
    void testConfidenceMistakeReduction() {
        assertEquals(0.7D, new MistakeSimulator().getConfidenceMultiplier(0.9D), 1.0E-6D);
    }

    @Test
    void testDeepHesitation() {
        assertEquals(40, new MistakeSimulator().getHesitationTicks(-10));
    }

    @Test
    void testNewMobHesitation() {
        assertEquals(30, new MistakeSimulator().getNewMobHesitationTicks(true));
    }

    @Test
    void testHesitationLookAround() {
        assertEquals(3.0D, new MistakeSimulator().getLookAroundFrequency(true), 1.0E-6D);
    }

    @Test
    void testExperiencedNoHesitation() {
        assertFalse(new MistakeSimulator().shouldHesitate("mining", 6));
    }

    @Test
    void testConsecutiveMistakesSad() {
        assertEquals(EmotionState.SAD, new MistakeSimulator().checkConsecutiveMistakes(3));
    }
}
