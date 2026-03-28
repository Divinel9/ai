package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.*;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link CommitmentIntentSource}.
 * Pure model tests: no Minecraft bootstrap required.
 */
class CommitmentIntentSourceTest {

    private final CommitmentIntentSource source = new CommitmentIntentSource();

    // ── No memory → empty candidates ──────────────────────────────────────

    @Test
    void noMemory_returnsEmptyCandidates() {
        // memoryFacade is null via the 15-arg constructor
        IntentSourceContext ctx = new IntentSourceContext(
                null, null, List.of(),
                1000L, true, 5.0, true,
                20f, 20f, 20,
                10, false, 0,
                "plains", "overworld");

        List<IntentCandidate> candidates = source.generateCandidates(ctx);
        assertNotNull(candidates);
        assertTrue(candidates.isEmpty(), "Without MemoryFacade, no commitment intents should be generated");
    }

    // ── createPromiseIntent factory ───────────────────────────────────────

    @Test
    void createPromiseIntent_createsValidIntent() {
        IntentCandidate candidate = CommitmentIntentSource.createPromiseIntent(
                "promise-123", "I will bring you diamonds", 0.6f, 2000L);

        assertNotNull(candidate);
        Intent intent = candidate.intent();

        assertEquals(IntentType.COMMITMENT, intent.type());
        assertTrue(intent.description().contains("I will bring you diamonds"));
        assertEquals("promise-123", intent.promiseId());
        assertEquals(GoalCategory.PROMISE, intent.goalCategory());
        assertEquals(ControlArbiter.Priority.TASK, intent.priority());
        assertEquals(2000L, intent.createdTick());
        assertEquals(14000L, intent.expirationTick()); // tick + 12000
    }

    @Test
    void createPromiseIntent_scoreReflectsUrgency() {
        IntentCandidate low = CommitmentIntentSource.createPromiseIntent("p1", "low urgency", 0.3f, 0L);
        IntentCandidate high = CommitmentIntentSource.createPromiseIntent("p2", "high urgency", 0.9f, 0L);

        assertEquals(0.3f, low.score().urgency(), 0.001f);
        assertEquals(0.9f, high.score().urgency(), 0.001f);
        assertTrue(high.aggregateScore() > low.aggregateScore(),
                "Higher urgency promise should have higher aggregate score");
    }

    @Test
    void createPromiseIntent_evidenceContainsPromiseId() {
        IntentCandidate candidate = CommitmentIntentSource.createPromiseIntent("abc", "test", 0.5f, 0L);
        assertTrue(candidate.evidence().stream().anyMatch(e -> e.contains("promise=abc")));
    }

    // ── createResumeTaskIntent factory ────────────────────────────────────

    @Test
    void createResumeTaskIntent_createsValidIntent() {
        IntentCandidate candidate = CommitmentIntentSource.createResumeTaskIntent(
                "build_house", "continue building the house", 3000L);

        assertNotNull(candidate);
        Intent intent = candidate.intent();

        assertEquals(IntentType.COMMITMENT, intent.type());
        assertEquals("build_house", intent.skillName());
        assertTrue(intent.description().contains("continue building the house"));
        assertEquals(GoalCategory.BUILD_RESUME, intent.goalCategory());
        assertEquals(ControlArbiter.Priority.TASK, intent.priority());
        assertEquals(3000L, intent.createdTick());
        assertEquals(15000L, intent.expirationTick()); // tick + 12000
    }

    @Test
    void createResumeTaskIntent_evidenceContainsSkillName() {
        IntentCandidate candidate = CommitmentIntentSource.createResumeTaskIntent(
                "mine_ore", "resume mining", 0L);
        assertTrue(candidate.evidence().stream().anyMatch(e -> e.contains("resume_skill=mine_ore")));
    }

    // ── type / name / isActive ────────────────────────────────────────────

    @Test
    void type_returnsCommitment() {
        assertEquals(IntentType.COMMITMENT, source.type());
    }

    @Test
    void name_returnsCommitmentIntentSource() {
        assertEquals("CommitmentIntentSource", source.name());
    }

    @Test
    void isActive_defaultsToTrue() {
        assertTrue(source.isActive());
    }

    @Test
    void cooldownTicks_returns40() {
        assertEquals(40, source.cooldownTicks());
    }
}
