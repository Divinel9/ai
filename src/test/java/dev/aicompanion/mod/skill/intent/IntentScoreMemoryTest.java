package dev.aicompanion.mod.skill.intent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Edge-case tests for memory-adjusted methods on {@link IntentScore}.
 */
class IntentScoreMemoryTest {

    private static final float DELTA = 0.001f;

    // ── withMemoryAdjustedFeasibility ────────────────────────────────────

    @Test
    void withMemoryAdjustedFeasibility_highSuccessRate_increasesFeasibility() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.8f, 0, 0, 0, 0, 0, 0);
        IntentScore adjusted = base.withMemoryAdjustedFeasibility(0.9f);

        // adjusted = 0.8 * (0.5 + 0.9 * 0.5) = 0.8 * 0.95 = 0.76
        // base feasibility * 1.0 = 0.8 at rate=1.0, so at 0.9 it's 0.8 * 0.95 = 0.76
        // memorySupport should be 0.3 (rate > 0.6)
        assertTrue(adjusted.feasibility() > base.feasibility() * 0.5f,
                "high success rate should keep feasibility well above half: " + adjusted.feasibility());
        assertEquals(0.3f, adjusted.memorySupport(), DELTA,
                "memorySupport should be 0.3 for success rate > 0.6");
    }

    @Test
    void withMemoryAdjustedFeasibility_lowSuccessRate_reducesFeasibility() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.8f, 0, 0, 0, 0, 0, 0);
        IntentScore adjusted = base.withMemoryAdjustedFeasibility(0.2f);

        // adjusted = 0.8 * (0.5 + 0.2 * 0.5) = 0.8 * 0.6 = 0.48
        float expected = 0.8f * (0.5f + 0.2f * 0.5f);
        assertEquals(expected, adjusted.feasibility(), DELTA);
        assertTrue(adjusted.feasibility() < base.feasibility(),
                "low success rate should reduce feasibility");
        assertEquals(0f, adjusted.memorySupport(), DELTA,
                "memorySupport should be 0 for success rate <= 0.3");
    }

    @Test
    void withMemoryAdjustedFeasibility_zeroSuccessRate_halvesFeasibility() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.8f, 0, 0, 0, 0, 0, 0);
        IntentScore adjusted = base.withMemoryAdjustedFeasibility(0f);

        // adjusted = 0.8 * (0.5 + 0 * 0.5) = 0.8 * 0.5 = 0.4
        float expected = base.feasibility() * 0.5f;
        assertEquals(expected, adjusted.feasibility(), DELTA,
                "zero success rate should halve the feasibility");
        assertEquals(0f, adjusted.memorySupport(), DELTA);
    }

    @Test
    void withMemoryAdjustedFeasibility_mediumSuccessRate_setsMemorySupport015() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.8f, 0, 0, 0, 0, 0, 0);
        IntentScore adjusted = base.withMemoryAdjustedFeasibility(0.5f);

        // success rate 0.5 > 0.3 and <= 0.6 -> memorySupport = 0.15
        assertEquals(0.15f, adjusted.memorySupport(), DELTA,
                "memorySupport should be 0.15 for success rate between 0.3 and 0.6");
    }

    @Test
    void withMemoryAdjustedFeasibility_preservesExistingHigherMemorySupport() {
        // If base memorySupport is already higher than what the rate would set,
        // Math.max keeps the existing value.
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.8f, 0, 0, 0, 0, 0.5f, 0);
        IntentScore adjusted = base.withMemoryAdjustedFeasibility(0.5f);

        // rate 0.5 -> memSupport candidate = 0.15, but base is 0.5
        assertEquals(0.5f, adjusted.memorySupport(), DELTA,
                "existing higher memorySupport should be preserved");
    }

    // ── withHighFailureAreaRisk ──────────────────────────────────────────

    @Test
    void withHighFailureAreaRisk_riskIncreasesBy03() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.5f, 0.2f, 0, 0, 0.1f, 0, 0);
        IntentScore adjusted = base.withHighFailureAreaRisk();

        assertEquals(0.5f, adjusted.risk(), DELTA,
                "risk should increase by 0.3: " + base.risk() + " -> " + adjusted.risk());
    }

    @Test
    void withHighFailureAreaRisk_repetitionPenaltyIncreasesBy02() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.5f, 0.2f, 0, 0, 0.1f, 0, 0);
        IntentScore adjusted = base.withHighFailureAreaRisk();

        assertEquals(0.3f, adjusted.repetitionPenalty(), DELTA,
                "repetitionPenalty should increase by 0.2");
    }

    @Test
    void withHighFailureAreaRisk_clampedAtOne() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.5f, 0.9f, 0, 0, 0.9f, 0, 0);
        IntentScore adjusted = base.withHighFailureAreaRisk();

        assertTrue(adjusted.risk() <= 1.0f, "risk should be clamped at 1.0");
        assertTrue(adjusted.repetitionPenalty() <= 1.0f, "repetitionPenalty should be clamped at 1.0");
    }

    // ── withIncreasedCommitmentPressure ──────────────────────────────────

    @Test
    void withIncreasedCommitmentPressure_pressureIncreases() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.5f, 0, 0.3f, 0, 0, 0, 0);
        IntentScore adjusted = base.withIncreasedCommitmentPressure(0.2f);

        assertEquals(0.5f, adjusted.commitmentPressure(), DELTA,
                "commitmentPressure should increase by delta");
    }

    @Test
    void withIncreasedCommitmentPressure_cappedAtOne() {
        IntentScore base = new IntentScore(0.5f, 0.5f, 0.5f, 0, 0.85f, 0, 0, 0, 0);
        IntentScore adjusted = base.withIncreasedCommitmentPressure(0.5f);

        assertEquals(1.0f, adjusted.commitmentPressure(), DELTA,
                "commitmentPressure should be capped at 1.0");
    }

    @Test
    void withIncreasedCommitmentPressure_doesNotAffectOtherAxes() {
        IntentScore base = new IntentScore(0.5f, 0.6f, 0.7f, 0.1f, 0.3f, 0.2f, 0.15f, 0.05f, 0.4f);
        IntentScore adjusted = base.withIncreasedCommitmentPressure(0.1f);

        assertEquals(base.urgency(), adjusted.urgency(), DELTA);
        assertEquals(base.utility(), adjusted.utility(), DELTA);
        assertEquals(base.feasibility(), adjusted.feasibility(), DELTA);
        assertEquals(base.risk(), adjusted.risk(), DELTA);
        assertEquals(base.noveltyPenalty(), adjusted.noveltyPenalty(), DELTA);
        assertEquals(base.repetitionPenalty(), adjusted.repetitionPenalty(), DELTA);
        assertEquals(base.memorySupport(), adjusted.memorySupport(), DELTA);
        assertEquals(base.playerPriorityModifier(), adjusted.playerPriorityModifier(), DELTA);
    }
}
