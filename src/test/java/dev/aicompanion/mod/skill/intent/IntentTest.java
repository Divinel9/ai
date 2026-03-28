package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.skill.ControlArbiter;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link Intent} — builder, state transitions, queries, and duplicate detection.
 * Pure model tests: no Minecraft bootstrap required.
 */
class IntentTest {

    // ── Helper ──────────────────────────────────────────────────────────────

    private static Intent.Builder defaultBuilder() {
        return Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName("goto")
                .goalCategory(GoalCategory.ASSIST_PLAYER)
                .description("Go to player")
                .args("{\"x\":10}")
                .priority(ControlArbiter.Priority.PLAYER_CMD)
                .createdTick(1000L)
                .expirationTick(7000L);
    }

    // ── Builder ─────────────────────────────────────────────────────────────

    @Test
    void builderCreatesValidIntentWithAllFields() {
        UUID fixedId = UUID.randomUUID();
        IntentScore score = IntentScore.playerCommand(0.9f);

        Intent intent = Intent.builder(IntentType.REACTIVE)
                .id(fixedId)
                .skillName("flee")
                .goalCategory(GoalCategory.SURVIVAL)
                .description("Flee from creeper")
                .args("{\"distance\":20}")
                .priority(ControlArbiter.Priority.SAFETY)
                .score(score)
                .createdTick(500L)
                .expirationTick(3000L)
                .originalText("run away!")
                .threatType("creeper")
                .threatLevel(0.95f)
                .promiseId("p-123")
                .generationReason("danger detected")
                .build();

        assertEquals(fixedId, intent.id());
        assertEquals(IntentType.REACTIVE, intent.type());
        assertEquals(IntentState.CREATED, intent.state());
        assertEquals("flee", intent.skillName());
        assertEquals(GoalCategory.SURVIVAL, intent.goalCategory());
        assertEquals("Flee from creeper", intent.description());
        assertEquals("{\"distance\":20}", intent.args());
        assertEquals(ControlArbiter.Priority.SAFETY, intent.priority());
        assertSame(score, intent.score());
        assertEquals(500L, intent.createdTick());
        assertEquals(500L, intent.lastUpdatedTick());
        assertEquals(3000L, intent.expirationTick());
        assertEquals("run away!", intent.originalText());
        assertEquals("creeper", intent.threatType());
        assertEquals(0.95f, intent.threatLevel(), 0.001f);
        assertEquals("p-123", intent.promiseId());
        assertEquals("danger detected", intent.generationReason());
        assertEquals(0, intent.attemptCount());
    }

    @Test
    void builderDefaultsApplyCorrectly() {
        Intent intent = Intent.builder(IntentType.AUTONOMOUS)
                .createdTick(100L)
                .build();

        assertNotNull(intent.id());
        assertEquals(IntentType.AUTONOMOUS, intent.type());
        assertEquals(IntentState.CREATED, intent.state());
        assertEquals("", intent.description());
        assertEquals(ControlArbiter.Priority.TASK, intent.priority());
        // Default score should be zero
        assertEquals(0f, intent.score().aggregate(), 0.001f);
        // Default expiration = createdTick + 6000
        assertEquals(6100L, intent.expirationTick());
    }

    @Test
    void builderRequiresType() {
        // builder(null) is allowed, but build() should throw NullPointerException
        assertThrows(NullPointerException.class, () -> Intent.builder(null).build());
    }

    // ── State transitions: CREATED -> SELECTED -> SUSPENDED -> RESUMED -> DROPPED ──

    @Test
    void stateTransition_createdToSelectedToSuspendedToResumedToDropped() {
        Intent intent = defaultBuilder().build();
        assertEquals(IntentState.CREATED, intent.state());

        intent.select(1100L);
        assertEquals(IntentState.SELECTED, intent.state());
        assertEquals(1100L, intent.lastUpdatedTick());

        intent.suspend(1200L, "higher priority");
        assertEquals(IntentState.SUSPENDED, intent.state());
        assertEquals(1200L, intent.lastUpdatedTick());
        assertEquals("higher priority", intent.dropReason());

        intent.resume(1300L);
        assertEquals(IntentState.RESUMED, intent.state());
        assertEquals(1300L, intent.lastUpdatedTick());

        intent.drop(1400L, "no longer needed");
        assertEquals(IntentState.DROPPED, intent.state());
        assertEquals(1400L, intent.lastUpdatedTick());
        assertEquals("no longer needed", intent.dropReason());
    }

    // ── State transitions: CREATED -> SELECTED -> COMPLETED ──

    @Test
    void stateTransition_createdToSelectedToCompleted() {
        Intent intent = defaultBuilder().build();

        intent.select(1100L);
        assertEquals(IntentState.SELECTED, intent.state());

        intent.complete(1500L);
        assertEquals(IntentState.COMPLETED, intent.state());
        assertEquals(1500L, intent.lastUpdatedTick());
    }

    // ── State transitions: CREATED -> EXPIRED ──

    @Test
    void stateTransition_createdToExpired() {
        Intent intent = defaultBuilder().build();

        intent.expire(8000L);
        assertEquals(IntentState.EXPIRED, intent.state());
        assertEquals(8000L, intent.lastUpdatedTick());
        assertEquals("expired", intent.dropReason());
    }

    // ── isActive() ──────────────────────────────────────────────────────────

    @Test
    void isActive_trueForCreated() {
        Intent intent = defaultBuilder().build();
        assertTrue(intent.isActive());
    }

    @Test
    void isActive_trueForSelected() {
        Intent intent = defaultBuilder().build();
        intent.select(1100L);
        assertTrue(intent.isActive());
    }

    @Test
    void isActive_trueForResumed() {
        Intent intent = defaultBuilder().build();
        intent.select(1100L);
        intent.suspend(1200L, "preempted");
        intent.resume(1300L);
        assertTrue(intent.isActive());
    }

    @Test
    void isActive_falseForSuspended() {
        Intent intent = defaultBuilder().build();
        intent.select(1100L);
        intent.suspend(1200L, "preempted");
        assertFalse(intent.isActive());
    }

    @Test
    void isActive_falseForTerminalStates() {
        Intent dropped = defaultBuilder().build();
        dropped.drop(1100L, "done");
        assertFalse(dropped.isActive());

        Intent expired = defaultBuilder().build();
        expired.expire(1100L);
        assertFalse(expired.isActive());

        Intent completed = defaultBuilder().build();
        completed.complete(1100L);
        assertFalse(completed.isActive());
    }

    // ── isTerminal() ────────────────────────────────────────────────────────

    @Test
    void isTerminal_trueForDropped() {
        Intent intent = defaultBuilder().build();
        intent.drop(1100L, "abandoned");
        assertTrue(intent.isTerminal());
    }

    @Test
    void isTerminal_trueForExpired() {
        Intent intent = defaultBuilder().build();
        intent.expire(1100L);
        assertTrue(intent.isTerminal());
    }

    @Test
    void isTerminal_trueForCompleted() {
        Intent intent = defaultBuilder().build();
        intent.complete(1100L);
        assertTrue(intent.isTerminal());
    }

    @Test
    void isTerminal_falseForNonTerminalStates() {
        Intent created = defaultBuilder().build();
        assertFalse(created.isTerminal());

        Intent selected = defaultBuilder().build();
        selected.select(1100L);
        assertFalse(selected.isTerminal());

        Intent resumed = defaultBuilder().build();
        resumed.select(1100L);
        resumed.suspend(1200L, "x");
        resumed.resume(1300L);
        assertFalse(resumed.isTerminal());
    }

    // ── isExpired() ─────────────────────────────────────────────────────────

    @Test
    void isExpired_trueWhenCurrentTickAtExpiration() {
        Intent intent = defaultBuilder().expirationTick(5000L).build();
        assertTrue(intent.isExpired(5000L));
    }

    @Test
    void isExpired_trueWhenCurrentTickPastExpiration() {
        Intent intent = defaultBuilder().expirationTick(5000L).build();
        assertTrue(intent.isExpired(6000L));
    }

    @Test
    void isExpired_falseWhenCurrentTickBeforeExpiration() {
        Intent intent = defaultBuilder().expirationTick(5000L).build();
        assertFalse(intent.isExpired(4999L));
    }

    // ── isDuplicateOf() ─────────────────────────────────────────────────────

    @Test
    void isDuplicateOf_sameSkillAndGoalCategory() {
        Intent a = Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName("goto").goalCategory(GoalCategory.ASSIST_PLAYER).build();
        Intent b = Intent.builder(IntentType.AUTONOMOUS)
                .skillName("goto").goalCategory(GoalCategory.ASSIST_PLAYER).build();
        assertTrue(a.isDuplicateOf(b));
        assertTrue(b.isDuplicateOf(a));
    }

    @Test
    void isDuplicateOf_differentSkillName() {
        Intent a = Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName("goto").goalCategory(GoalCategory.ASSIST_PLAYER).build();
        Intent b = Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName("flee").goalCategory(GoalCategory.ASSIST_PLAYER).build();
        assertFalse(a.isDuplicateOf(b));
    }

    @Test
    void isDuplicateOf_differentGoalCategory() {
        Intent a = Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName("goto").goalCategory(GoalCategory.ASSIST_PLAYER).build();
        Intent b = Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName("goto").goalCategory(GoalCategory.EXPLORE).build();
        assertFalse(a.isDuplicateOf(b));
    }

    @Test
    void isDuplicateOf_nullReturnsFalse() {
        Intent a = defaultBuilder().build();
        assertFalse(a.isDuplicateOf(null));
    }

    @Test
    void isDuplicateOf_nullSkillNameReturnsFalse() {
        Intent a = Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName(null).goalCategory(GoalCategory.SURVIVAL).build();
        Intent b = Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName(null).goalCategory(GoalCategory.SURVIVAL).build();
        assertFalse(a.isDuplicateOf(b));
    }

    // ── updateScore() ───────────────────────────────────────────────────────

    @Test
    void updateScore_updatesScoreAndLastUpdatedTick() {
        Intent intent = defaultBuilder().build();
        IntentScore newScore = IntentScore.playerCommand(0.8f);

        intent.updateScore(newScore, 2000L);
        assertSame(newScore, intent.score());
        assertEquals(2000L, intent.lastUpdatedTick());
    }

    // ── attemptCount ────────────────────────────────────────────────────────

    @Test
    void attemptCountIncrementsOnSelect() {
        Intent intent = defaultBuilder().build();
        assertEquals(0, intent.attemptCount());

        intent.select(1100L);
        assertEquals(1, intent.attemptCount());

        // Suspend and re-select increments again
        intent.suspend(1200L, "preempted");
        intent.select(1300L);
        assertEquals(2, intent.attemptCount());
    }

    // ── toString() ──────────────────────────────────────────────────────────

    @Test
    void toStringDoesNotThrow() {
        Intent intent = defaultBuilder().build();
        assertDoesNotThrow(() -> {
            String s = intent.toString();
            assertNotNull(s);
            assertFalse(s.isEmpty());
        });
    }

    @Test
    void toStringContainsKeyFields() {
        Intent intent = defaultBuilder().build();
        String s = intent.toString();
        assertTrue(s.contains("goto"), "toString should contain skillName");
        assertTrue(s.contains("CREATED"), "toString should contain state");
    }
}
