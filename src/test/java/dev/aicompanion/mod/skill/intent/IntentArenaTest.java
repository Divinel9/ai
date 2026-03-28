package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.source.IntentSource;
import dev.aicompanion.mod.skill.intent.source.IntentSourceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class IntentArenaTest {

    private IntentArena arena;

    @BeforeEach
    void setUp() {
        arena = new IntentArena();
    }

    // ── Helper: minimal IntentSourceContext (all null / default) ──────────

    private IntentSourceContext ctx(long tick) {
        return new IntentSourceContext(
                null, null, List.of(), tick,
                true, 5.0, true,
                20f, 20f, 20, 10,
                false, 0, "plains", "overworld");
    }

    // ── Helper: build an intent with configurable fields ─────────────────

    private Intent makeIntent(IntentType type, String skill, GoalCategory cat,
                              IntentScore score, long createdTick, long expirationTick) {
        return Intent.builder(type)
                .skillName(skill)
                .goalCategory(cat)
                .score(score)
                .priority(priorityFor(type))
                .createdTick(createdTick)
                .expirationTick(expirationTick)
                .description(skill + "-intent")
                .build();
    }

    private Intent makeIntent(IntentType type, String skill, GoalCategory cat,
                              IntentScore score, long createdTick) {
        return makeIntent(type, skill, cat, score, createdTick, createdTick + 6000);
    }

    private ControlArbiter.Priority priorityFor(IntentType type) {
        return switch (type) {
            case SURVIVAL_REFLEX -> ControlArbiter.Priority.SAFETY;
            case PLAYER_COMMAND -> ControlArbiter.Priority.PLAYER_CMD;
            case REACTIVE -> ControlArbiter.Priority.REACTIVE;
            case COMMITMENT, AUTONOMOUS -> ControlArbiter.Priority.TASK;
        };
    }

    private IntentScore score(float urgency, float utility, float feasibility) {
        return new IntentScore(urgency, utility, feasibility, 0, 0, 0, 0, 0, 0);
    }

    private IntentScore playerScore() {
        return IntentScore.playerCommand(1.0f);
    }

    private IntentScore safetyScore() {
        return IntentScore.safetyReflex(1.0f, 0.2f);
    }

    // ── Mock IntentSource ────────────────────────────────────────────────

    private static class StubSource implements IntentSource {
        private final String sourceName;
        private final IntentType type;
        private List<IntentCandidate> candidates = new ArrayList<>();
        private boolean active = true;
        private boolean shouldThrow = false;

        StubSource(String name, IntentType type) {
            this.sourceName = name;
            this.type = type;
        }

        void setCandidates(List<IntentCandidate> c) { this.candidates = c; }
        void setActive(boolean a) { this.active = a; }
        void setShouldThrow(boolean t) { this.shouldThrow = t; }

        @Override public IntentType type() { return type; }
        @Override public String name() { return sourceName; }
        @Override public boolean isActive() { return active; }

        @Override
        public List<IntentCandidate> generateCandidates(IntentSourceContext context) {
            if (shouldThrow) throw new RuntimeException("source error");
            return candidates;
        }
    }

    // ── Tests ────────────────────────────────────────────────────────────

    @Test
    void emptyArenaReturnsNullSelection() {
        IntentSelectionResult result = arena.evaluate(ctx(100));
        assertNull(result.selected(), "empty arena should select nothing");
    }

    @Test
    void singleSourceWithOneCandidateIsSelected() {
        Intent intent = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.6f, 0.8f), 0);
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(intent, intent.score(), List.of())));
        arena.registerSource(src);

        IntentSelectionResult result = arena.evaluate(ctx(100));

        assertNotNull(result.selected());
        assertEquals(intent.id(), result.selected().id());
    }

    @Test
    void multipleCandidatesHighestScoreWins() {
        Intent low = makeIntent(IntentType.AUTONOMOUS, "idle", GoalCategory.EXPLORE,
                score(0.1f, 0.1f, 0.1f), 0);
        Intent high = makeIntent(IntentType.AUTONOMOUS, "supply", GoalCategory.SUPPLY,
                score(0.9f, 0.9f, 0.9f), 0);

        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(
                new IntentCandidate(low, low.score(), List.of()),
                new IntentCandidate(high, high.score(), List.of())
        ));
        arena.registerSource(src);

        IntentSelectionResult result = arena.evaluate(ctx(100));

        assertNotNull(result.selected());
        assertEquals(high.id(), result.selected().id());
    }

    @Test
    void hysteresisBonusKeepsCurrentSelectionWhenScoresAreClose() {
        // First evaluation: select "current"
        Intent current = makeIntent(IntentType.AUTONOMOUS, "current", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(current, current.score(), List.of())));
        arena.registerSource(src);

        arena.evaluate(ctx(100));
        assertEquals(current.id(), arena.currentlySelected().id());

        // Second evaluation: a slightly better candidate appears
        // The hysteresis bonus (0.08 to urgency) should keep "current" selected
        Intent challenger = makeIntent(IntentType.AUTONOMOUS, "challenger", GoalCategory.EXPLORE,
                score(0.53f, 0.5f, 0.5f), 50);
        src.setCandidates(List.of(new IntentCandidate(challenger, challenger.score(), List.of())));

        IntentSelectionResult result = arena.evaluate(ctx(200));

        // Current should still be selected due to hysteresis bonus
        assertEquals(current.id(), result.selected().id(),
                "hysteresis bonus should keep current intent selected when challenger score is close");
    }

    @Test
    void playerIntentViInsertImmediateSuspendsAutonomous() {
        // Set up an autonomous intent as current
        Intent auto = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource src = new StubSource("auto-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(auto, auto.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));

        assertEquals(IntentState.SELECTED, auto.state());

        // Insert player command
        Intent player = makeIntent(IntentType.PLAYER_COMMAND, "come_here", GoalCategory.ASSIST_PLAYER,
                playerScore(), 200);
        arena.insertImmediate(player);

        // Next evaluate drains the queue
        src.setCandidates(List.of());
        arena.evaluate(ctx(300));

        assertEquals(IntentState.SUSPENDED, auto.state(), "autonomous should be suspended");
        // Player command should become or remain current
        assertTrue(arena.activeIntents().stream()
                        .anyMatch(i -> i.id().equals(player.id())),
                "player intent should be in active list");
    }

    @Test
    void safetyReflexViInsertImmediateSuspendsAllOtherIntents() {
        // Set up a player command and an autonomous intent
        Intent auto = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource src = new StubSource("auto-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(auto, auto.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));

        Intent player = makeIntent(IntentType.PLAYER_COMMAND, "mine", GoalCategory.ASSIST_PLAYER,
                playerScore(), 100);
        arena.insertImmediate(player);
        src.setCandidates(List.of());
        arena.evaluate(ctx(200));

        // Now insert safety reflex
        Intent safety = makeIntent(IntentType.SURVIVAL_REFLEX, "flee", GoalCategory.SURVIVAL,
                safetyScore(), 300);
        arena.insertImmediate(safety);
        arena.evaluate(ctx(400));

        // All non-safety intents should be suspended
        for (Intent i : arena.activeIntents()) {
            if (!i.id().equals(safety.id())) {
                assertEquals(IntentState.SUSPENDED, i.state(),
                        "all non-safety intents should be suspended, but " + i.skillName() + " is " + i.state());
            }
        }
    }

    @Test
    void expiredIntentsAreRemoved() {
        Intent expiring = makeIntent(IntentType.AUTONOMOUS, "short-lived", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0, 150);
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(expiring, expiring.score(), List.of())));
        arena.registerSource(src);

        arena.evaluate(ctx(100));
        assertEquals(expiring.id(), arena.currentlySelected().id());

        // Evaluate after expiration
        src.setCandidates(List.of());
        arena.evaluate(ctx(200));

        // Expired intents are terminal and removed from active list
        assertTrue(arena.activeIntents().stream()
                        .noneMatch(i -> i.id().equals(expiring.id())),
                "expired intent should be removed from active intents");
    }

    @Test
    void duplicateIntentsAreMergedHigherScoreKept() {
        // Two intents with same skillName and goalCategory = duplicates
        Intent lowDup = makeIntent(IntentType.AUTONOMOUS, "gather", GoalCategory.SUPPLY,
                score(0.3f, 0.3f, 0.3f), 0);
        Intent highDup = makeIntent(IntentType.AUTONOMOUS, "gather", GoalCategory.SUPPLY,
                score(0.8f, 0.8f, 0.8f), 0);

        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(
                new IntentCandidate(lowDup, lowDup.score(), List.of()),
                new IntentCandidate(highDup, highDup.score(), List.of())
        ));
        arena.registerSource(src);

        IntentSelectionResult result = arena.evaluate(ctx(100));

        assertNotNull(result.selected());
        assertEquals(highDup.id(), result.selected().id(),
                "higher-scored duplicate should be kept");
    }

    @Test
    void activeIntentCountIsBounded() {
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        arena.registerSource(src);

        // Insert 25 intents (more than MAX_ACTIVE_INTENTS=20)
        for (int i = 0; i < 25; i++) {
            Intent intent = makeIntent(IntentType.AUTONOMOUS,
                    "skill-" + i, GoalCategory.EXPLORE,
                    score(0.01f * i, 0.5f, 0.5f), i);
            src.setCandidates(List.of(new IntentCandidate(intent, intent.score(), List.of())));
            arena.evaluate(ctx(100 + i));
        }

        assertTrue(arena.activeCount() <= 20,
                "active intents should not exceed 20, was " + arena.activeCount());
    }

    @Test
    void starvationPreventionBoostsLongSuspendedCommitmentIntents() {
        // Create a commitment intent and get it suspended
        Intent commitment = makeIntent(IntentType.COMMITMENT, "promise", GoalCategory.PROMISE,
                score(0.3f, 0.3f, 0.3f), 0);
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(commitment, commitment.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));

        // Suspend it via player command
        Intent player = makeIntent(IntentType.PLAYER_COMMAND, "do_something", GoalCategory.ASSIST_PLAYER,
                playerScore(), 100);
        arena.insertImmediate(player);
        src.setCandidates(List.of());
        arena.evaluate(ctx(200));

        assertEquals(IntentState.SUSPENDED, commitment.state());
        float originalUrgency = commitment.score().urgency();

        // Evaluate much later (>1200 ticks after last update)
        arena.evaluate(ctx(1500));

        assertTrue(commitment.score().urgency() > originalUrgency,
                "starvation prevention should boost urgency of long-suspended commitment intent");
        assertTrue(commitment.score().commitmentPressure() > 0,
                "starvation prevention should boost commitment pressure");
    }

    @Test
    void errorInOneSourceDoesNotCrashWholeArena() {
        // Source that throws
        StubSource badSrc = new StubSource("bad-src", IntentType.AUTONOMOUS);
        badSrc.setShouldThrow(true);
        arena.registerSource(badSrc);

        // Good source
        Intent good = makeIntent(IntentType.AUTONOMOUS, "good-skill", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource goodSrc = new StubSource("good-src", IntentType.AUTONOMOUS);
        goodSrc.setCandidates(List.of(new IntentCandidate(good, good.score(), List.of())));
        arena.registerSource(goodSrc);

        // Should not throw, and should still pick the good intent
        IntentSelectionResult result = assertDoesNotThrow(() -> arena.evaluate(ctx(100)));
        assertNotNull(result.selected());
        assertEquals(good.id(), result.selected().id());
    }

    @Test
    void disabledArenaReturnsCurrentSelectionWithoutEvaluating() {
        Intent initial = makeIntent(IntentType.AUTONOMOUS, "initial", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(initial, initial.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));

        // Disable and add a better candidate
        arena.setEnabled(false);
        Intent better = makeIntent(IntentType.AUTONOMOUS, "better", GoalCategory.SUPPLY,
                score(0.9f, 0.9f, 0.9f), 200);
        src.setCandidates(List.of(new IntentCandidate(better, better.score(), List.of())));

        IntentSelectionResult result = arena.evaluate(ctx(300));

        // Should return initial, not evaluate new candidates
        assertEquals(initial.id(), result.selected().id(),
                "disabled arena should return current selection without evaluating");
    }

    @Test
    void onIntentCompletedMarksIntentAsCompleted() {
        Intent intent = makeIntent(IntentType.AUTONOMOUS, "task", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(intent, intent.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));

        arena.onIntentCompleted(intent.id(), 200);

        assertEquals(IntentState.COMPLETED, intent.state());
    }

    @Test
    void onIntentFailedMarksIntentAsDropped() {
        Intent intent = makeIntent(IntentType.AUTONOMOUS, "task", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(intent, intent.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));

        arena.onIntentFailed(intent.id(), 200, "no path found");

        assertEquals(IntentState.DROPPED, intent.state());
        assertTrue(intent.dropReason().contains("failed"));
    }

    @Test
    void tryResumeSuspendedResumesWhenNoPlayerIntentActive() {
        // Setup: autonomous selected, then player command suspends it
        Intent auto = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource src = new StubSource("test-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(auto, auto.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));

        Intent player = makeIntent(IntentType.PLAYER_COMMAND, "cmd", GoalCategory.ASSIST_PLAYER,
                playerScore(), 200);
        arena.insertImmediate(player);
        src.setCandidates(List.of());
        arena.evaluate(ctx(300));
        assertEquals(IntentState.SUSPENDED, auto.state());

        // Complete the player command
        arena.onIntentCompleted(player.id(), 400);
        // Remove terminal intents by evaluating
        arena.evaluate(ctx(500));

        // Now try resume
        arena.tryResumeSuspended(600);

        assertEquals(IntentState.RESUMED, auto.state(),
                "suspended autonomous intent should be resumed when no player command is active");
    }
}
