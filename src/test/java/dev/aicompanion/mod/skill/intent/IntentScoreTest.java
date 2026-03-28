package dev.aicompanion.mod.skill.intent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link IntentScore} — aggregate calculation and factory methods.
 * Pure model tests: no Minecraft bootstrap required.
 */
class IntentScoreTest {

    private static final float DELTA = 0.001f;

    // ── aggregate() ─────────────────────────────────────────────────────────

    @Test
    void aggregate_returnsBetweenZeroAndOne() {
        IntentScore score = new IntentScore(0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f);
        float agg = score.aggregate();
        assertTrue(agg >= 0f, "aggregate must be >= 0, got " + agg);
        assertTrue(agg <= 1f, "aggregate must be <= 1, got " + agg);
    }

    @Test
    void aggregate_allZerosReturnsZero() {
        IntentScore score = IntentScore.zero();
        assertEquals(0f, score.aggregate(), DELTA);
    }

    @Test
    void aggregate_allOnesReturnsExpectedValue() {
        IntentScore score = new IntentScore(1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f);
        // positive = 0.25 + 0.20 + 0.15 + 0.10 + 0.05 + 0.15 = 0.90
        // negative = 0.05 + 0.025 + 0.025 = 0.10
        // result = clamp(0.90 - 0.10) = 0.80
        assertEquals(0.80f, score.aggregate(), DELTA);
    }

    @Test
    void aggregate_clampedToZeroWhenNegativeDominates() {
        // High penalties, zero positives
        IntentScore score = new IntentScore(0, 0, 0, 1f, 0, 1f, 1f, 0, 0);
        float agg = score.aggregate();
        assertEquals(0f, agg, DELTA, "aggregate should be clamped to 0");
    }

    @Test
    void aggregate_clampedToOneWhenExcessive() {
        // Even with very high positive axes, result is clamped to 1
        // All positive axes at 1, no penalties
        IntentScore score = new IntentScore(1f, 1f, 1f, 0, 1f, 0, 0, 1f, 1f);
        float agg = score.aggregate();
        assertTrue(agg <= 1f, "aggregate must be clamped to 1, got " + agg);
    }

    // ── Factory methods ─────────────────────────────────────────────────────

    @Test
    void playerCommand_createsHighPriorityScore() {
        IntentScore score = IntentScore.playerCommand(0.9f);
        assertEquals(1.0f, score.urgency(), DELTA);
        assertEquals(1.0f, score.utility(), DELTA);
        assertEquals(0.9f, score.feasibility(), DELTA);
        assertEquals(1.0f, score.playerPriorityModifier(), DELTA);
        assertEquals(0f, score.risk(), DELTA);
        // aggregate should be high
        assertTrue(score.aggregate() > 0.7f,
                "playerCommand aggregate should be high, got " + score.aggregate());
    }

    @Test
    void safetyReflex_createsHighUrgencyScore() {
        IntentScore score = IntentScore.safetyReflex(1.0f, 0.8f);
        assertEquals(1.0f, score.urgency(), DELTA);
        assertEquals(0.8f, score.utility(), DELTA);
        assertEquals(1.0f, score.feasibility(), DELTA);
        assertEquals(0.8f, score.risk(), DELTA);
        assertEquals(0f, score.playerPriorityModifier(), DELTA);
        // Should still produce a reasonably high aggregate despite risk penalty
        assertTrue(score.aggregate() > 0.5f,
                "safetyReflex aggregate should be significant, got " + score.aggregate());
    }

    @Test
    void zero_returnsAllZeroScore() {
        IntentScore score = IntentScore.zero();
        assertEquals(0f, score.urgency(), DELTA);
        assertEquals(0f, score.utility(), DELTA);
        assertEquals(0f, score.feasibility(), DELTA);
        assertEquals(0f, score.risk(), DELTA);
        assertEquals(0f, score.commitmentPressure(), DELTA);
        assertEquals(0f, score.noveltyPenalty(), DELTA);
        assertEquals(0f, score.repetitionPenalty(), DELTA);
        assertEquals(0f, score.memorySupport(), DELTA);
        assertEquals(0f, score.playerPriorityModifier(), DELTA);
    }

    // ── Comparative tests ───────────────────────────────────────────────────

    @Test
    void higherUrgencyProducesHigherAggregate() {
        IntentScore low = new IntentScore(0.2f, 0.5f, 0.5f, 0, 0, 0, 0, 0, 0);
        IntentScore high = new IntentScore(0.9f, 0.5f, 0.5f, 0, 0, 0, 0, 0, 0);
        assertTrue(high.aggregate() > low.aggregate(),
                "Higher urgency should yield higher aggregate: " +
                        high.aggregate() + " vs " + low.aggregate());
    }

    @Test
    void higherPlayerPriorityModifierProducesHigherAggregate() {
        IntentScore low = new IntentScore(0.5f, 0.5f, 0.5f, 0, 0, 0, 0, 0, 0.1f);
        IntentScore high = new IntentScore(0.5f, 0.5f, 0.5f, 0, 0, 0, 0, 0, 0.9f);
        assertTrue(high.aggregate() > low.aggregate(),
                "Higher playerPriorityModifier should yield higher aggregate: " +
                        high.aggregate() + " vs " + low.aggregate());
    }

    @Test
    void higherRiskReducesAggregate() {
        IntentScore lowRisk = new IntentScore(0.5f, 0.5f, 0.5f, 0.1f, 0, 0, 0, 0, 0);
        IntentScore highRisk = new IntentScore(0.5f, 0.5f, 0.5f, 0.9f, 0, 0, 0, 0, 0);
        assertTrue(lowRisk.aggregate() > highRisk.aggregate(),
                "Higher risk should reduce aggregate: " +
                        lowRisk.aggregate() + " vs " + highRisk.aggregate());
    }
}
