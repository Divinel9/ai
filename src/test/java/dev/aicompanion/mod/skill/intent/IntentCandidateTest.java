package dev.aicompanion.mod.skill.intent;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link IntentCandidate} — construction, null handling, and score delegation.
 * Pure model tests: no Minecraft bootstrap required.
 */
class IntentCandidateTest {

    private static Intent sampleIntent() {
        return Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName("goto")
                .goalCategory(GoalCategory.ASSIST_PLAYER)
                .build();
    }

    // ── Construction ────────────────────────────────────────────────────────

    @Test
    void constructionWithValidIntent() {
        IntentScore score = IntentScore.playerCommand(0.9f);
        List<String> evidence = List.of("player said go", "location known");

        IntentCandidate candidate = new IntentCandidate(sampleIntent(), score, evidence);

        assertNotNull(candidate.intent());
        assertSame(score, candidate.score());
        assertEquals(2, candidate.evidence().size());
        assertEquals("player said go", candidate.evidence().get(0));
    }

    @Test
    void constructionWithMinimalArgs() {
        Intent intent = sampleIntent();
        IntentCandidate candidate = new IntentCandidate(intent, IntentScore.zero(), List.of());

        assertNotNull(candidate.intent());
        assertEquals(0f, candidate.score().aggregate(), 0.001f);
        assertTrue(candidate.evidence().isEmpty());
    }

    // ── Null handling ───────────────────────────────────────────────────────

    @Test
    void nullIntentThrows() {
        assertThrows(NullPointerException.class,
                () -> new IntentCandidate(null, IntentScore.zero(), List.of()));
    }

    @Test
    void nullScoreDefaultsToZero() {
        IntentCandidate candidate = new IntentCandidate(sampleIntent(), null, List.of());
        assertNotNull(candidate.score());
        assertEquals(0f, candidate.score().aggregate(), 0.001f);
    }

    @Test
    void nullEvidenceDefaultsToEmptyList() {
        IntentCandidate candidate = new IntentCandidate(sampleIntent(), IntentScore.zero(), null);
        assertNotNull(candidate.evidence());
        assertTrue(candidate.evidence().isEmpty());
    }

    // ── aggregateScore() ────────────────────────────────────────────────────

    @Test
    void aggregateScoreDelegatesToScore() {
        IntentScore score = IntentScore.playerCommand(0.9f);
        IntentCandidate candidate = new IntentCandidate(sampleIntent(), score, List.of());

        assertEquals(score.aggregate(), candidate.aggregateScore(), 0.001f);
    }

    @Test
    void aggregateScoreWithZeroScore() {
        IntentCandidate candidate = new IntentCandidate(sampleIntent(), IntentScore.zero(), List.of());
        assertEquals(0f, candidate.aggregateScore(), 0.001f);
    }

    @Test
    void aggregateScoreReflectsScoreValues() {
        IntentScore highScore = IntentScore.playerCommand(1.0f);
        IntentScore lowScore = IntentScore.zero();

        IntentCandidate high = new IntentCandidate(sampleIntent(), highScore, List.of());
        IntentCandidate low = new IntentCandidate(sampleIntent(), lowScore, List.of());

        assertTrue(high.aggregateScore() > low.aggregateScore(),
                "High-score candidate should have higher aggregate than zero-score");
    }
}
