package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.intent.source.CommitmentIntentSource;
import dev.aicompanion.mod.skill.intent.source.IntentSource;
import dev.aicompanion.mod.skill.intent.source.IntentSourceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Replay-style integration fixtures that drive intents through the full
 * IntentArena / GoalDeliberator / Critic lifecycle.
 * <p>
 * Each test simulates a multi-tick scenario with deterministic inputs
 * and verifies the expected state transitions.
 * Pure JUnit 5 — no Minecraft bootstrap required.
 */
class IntentReplayFixtureTest {

    private IntentArena arena;
    private GoalDeliberator deliberator;
    private Critic critic;

    @BeforeEach
    void setUp() {
        arena = new IntentArena();
        deliberator = new GoalDeliberator();
        critic = new Critic();
    }

    // ── Helpers (same pattern as IntentArenaTest) ─────────────────────────

    private IntentSourceContext ctx(long tick) {
        return new IntentSourceContext(
                null, null, List.of(), tick,
                true, 5.0, true,
                20f, 20f, 20, 10,
                false, 0, "plains", "overworld");
    }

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

    private IntentScore reactiveScore(float urgency) {
        return IntentScore.safetyReflex(urgency, 0.2f);
    }

    /** Stub source that lets us control candidates per-tick. */
    private static class StubSource implements IntentSource {
        private final String sourceName;
        private final IntentType type;
        private List<IntentCandidate> candidates = new ArrayList<>();
        private boolean active = true;

        StubSource(String name, IntentType type) {
            this.sourceName = name;
            this.type = type;
        }

        void setCandidates(List<IntentCandidate> c) { this.candidates = c; }
        void setActive(boolean a) { this.active = a; }

        @Override public IntentType type() { return type; }
        @Override public String name() { return sourceName; }
        @Override public boolean isActive() { return active; }

        @Override
        public List<IntentCandidate> generateCandidates(IntentSourceContext context) {
            return candidates;
        }
    }

    // ── Scenario 1: follow_then_autonomous ────────────────────────────────

    @Test
    @DisplayName("follow_then_autonomous: player command suspends autonomous, " +
            "completion resumes it")
    void followThenAutonomous() {
        // Tick 0: autonomous explore intent is active
        Intent explore = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.6f, 0.8f), 0);
        StubSource autoSrc = new StubSource("auto-src", IntentType.AUTONOMOUS);
        autoSrc.setCandidates(List.of(
                new IntentCandidate(explore, explore.score(), List.of())));
        arena.registerSource(autoSrc);

        IntentSelectionResult r0 = arena.evaluate(ctx(0));
        GoalDecision d0 = deliberator.deliberate(r0, 0);
        assertNotNull(d0.selectedGoal(), "explore should be selected at tick 0");
        assertEquals(explore.id(), d0.selectedGoal().id());
        assertEquals(IntentState.SELECTED, explore.state());

        // Tick 50: Player says "따라와" → PlayerIntent created and inserted
        Intent follow = makeIntent(IntentType.PLAYER_COMMAND, "follow_player",
                GoalCategory.ASSIST_PLAYER, playerScore(), 50);
        arena.insertImmediate(follow);
        autoSrc.setCandidates(List.of()); // no new autonomous candidates

        IntentSelectionResult r1 = arena.evaluate(ctx(50));
        GoalDecision d1 = deliberator.deliberate(r1, 50);

        // Player command should be selected; explore should be suspended
        assertEquals(IntentState.SUSPENDED, explore.state(),
                "explore must be suspended when player command arrives");
        assertTrue(arena.activeIntents().stream()
                        .anyMatch(i -> i.id().equals(follow.id())),
                "follow intent should be in active list");

        // Tick 150: player intent completes after ~100 ticks
        arena.onIntentCompleted(follow.id(), 150);
        assertEquals(IntentState.COMPLETED, follow.state());

        // Tick 160: evaluate clears terminal, then try resume
        arena.evaluate(ctx(160));
        arena.tryResumeSuspended(160);

        assertEquals(IntentState.RESUMED, explore.state(),
                "explore should resume after player command completes");
    }

    // ── Scenario 2: reactive_preempts_autonomous ──────────────────────────

    @Test
    @DisplayName("reactive_preempts_autonomous: flee preempts explore, " +
            "explore may resume after flee completes")
    void reactivePreemptsAutonomous() {
        // Tick 0: autonomous explore is active
        Intent explore = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.6f, 0.8f), 0);
        StubSource autoSrc = new StubSource("auto-src", IntentType.AUTONOMOUS);
        autoSrc.setCandidates(List.of(
                new IntentCandidate(explore, explore.score(), List.of())));
        arena.registerSource(autoSrc);

        arena.evaluate(ctx(0));
        deliberator.deliberate(arena.evaluate(ctx(0)), 0);
        assertEquals(IntentState.SELECTED, explore.state());

        // Tick 80: hostile mob appears → ReactiveIntent(flee) inserted as SURVIVAL_REFLEX
        Intent flee = makeIntent(IntentType.SURVIVAL_REFLEX, "flee", GoalCategory.SURVIVAL,
                reactiveScore(1.0f), 80);
        arena.insertImmediate(flee);
        autoSrc.setCandidates(List.of());

        IntentSelectionResult r1 = arena.evaluate(ctx(80));

        // Explore must be suspended by safety reflex
        assertEquals(IntentState.SUSPENDED, explore.state(),
                "explore must be suspended when safety reflex fires");
        // Flee should be currently selected
        assertEquals(flee.id(), arena.currentlySelected().id(),
                "flee should be selected");

        // Tick 200: flee completes
        arena.onIntentCompleted(flee.id(), 200);
        assertEquals(IntentState.COMPLETED, flee.state());

        // Tick 210: cleanup + resume
        arena.evaluate(ctx(210));
        arena.tryResumeSuspended(210);

        assertEquals(IntentState.RESUMED, explore.state(),
                "explore should resume after flee completes");
    }

    // ── Scenario 3: commitment_from_promise ───────────────────────────────

    @Test
    @DisplayName("commitment_from_promise: promise recorded → " +
            "CommitmentIntentSource generates promise intent → selected by arena")
    void commitmentFromPromise() {
        // Use CommitmentIntentSource.createPromiseIntent factory directly
        // (no MemoryFacade needed for this factory path)
        IntentCandidate promiseCandidate = CommitmentIntentSource.createPromiseIntent(
                "promise-diamonds", "I will bring you diamonds", 0.7f, 100);

        // Wire it through a stub source that returns this candidate
        StubSource commitSrc = new StubSource("commit-src", IntentType.COMMITMENT);
        commitSrc.setCandidates(List.of(promiseCandidate));
        arena.registerSource(commitSrc);

        // Evaluate
        IntentSelectionResult r0 = arena.evaluate(ctx(100));
        GoalDecision d0 = deliberator.deliberate(r0, 100);

        // Verify: the promise intent was selected
        assertNotNull(d0.selectedGoal(), "promise intent should be selected");
        Intent selected = d0.selectedGoal();
        assertEquals(IntentType.COMMITMENT, selected.type());
        assertEquals(GoalCategory.PROMISE, selected.goalCategory());
        assertEquals("promise-diamonds", selected.promiseId());
        assertTrue(selected.description().contains("diamonds"));
        assertEquals(IntentState.SELECTED, selected.state());

        // Verify score reflects urgency
        assertTrue(selected.score().urgency() >= 0.7f,
                "promise urgency should be at least 0.7");
        assertTrue(selected.score().commitmentPressure() > 0,
                "commitment pressure should be positive for a promise");
    }

    // ── Scenario 4: critic_abandons_stuck ─────────────────────────────────

    @Test
    @DisplayName("critic_abandons_stuck: autonomous goal stuck 400+ ticks → " +
            "Critic ABANDON → goal dropped")
    void criticAbandonsStuck() {
        // Tick 0: autonomous goal selected
        Intent gather = makeIntent(IntentType.AUTONOMOUS, "gather_wood",
                GoalCategory.SUPPLY, score(0.6f, 0.7f, 0.8f), 0);
        StubSource autoSrc = new StubSource("auto-src", IntentType.AUTONOMOUS);
        autoSrc.setCandidates(List.of(
                new IntentCandidate(gather, gather.score(), List.of())));
        arena.registerSource(autoSrc);

        IntentSelectionResult r0 = arena.evaluate(ctx(0));
        GoalDecision d0 = deliberator.deliberate(r0, 0);
        assertEquals(gather.id(), d0.selectedGoal().id());
        assertEquals(IntentState.SELECTED, gather.state());

        // Tick 400: stuck detected for 400+ ticks (> STUCK_THRESHOLD_TICKS * 2 = 400)
        // stalledTicks = 410 → exceeds severe threshold
        CriticVerdict verdict = critic.onStuckDetected(gather, "gather_wood", 410, 400);

        assertEquals(CriticVerdict.Action.ABANDON, verdict.action(),
                "stuck for 410 ticks (> 400 threshold) should produce ABANDON");
        assertTrue(verdict.reason().contains("stuck"),
                "reason should mention stuck");

        // Apply critic verdict to deliberator
        deliberator.applyCriticVerdict(verdict, 400);

        // Goal should now be DROPPED
        assertEquals(IntentState.DROPPED, gather.state(),
                "gather_wood should be dropped after critic ABANDON");
        assertTrue(gather.dropReason().contains("critic"),
                "drop reason should reference critic");
        assertNull(deliberator.currentGoal(),
                "deliberator should have no current goal after abandon");
    }

    // ── Scenario 5: oscillation_detected ──────────────────────────────────

    @Test
    @DisplayName("oscillation_detected: A→B→A→B pattern → Critic detects oscillation")
    void oscillationDetected() {
        // Build two alternating goals
        Intent goalA = makeIntent(IntentType.AUTONOMOUS, "mine_ore", GoalCategory.SUPPLY,
                score(0.6f, 0.6f, 0.6f), 0);
        Intent goalB = makeIntent(IntentType.AUTONOMOUS, "explore_cave", GoalCategory.EXPLORE,
                score(0.6f, 0.6f, 0.6f), 0);

        // Feed the oscillation pattern into the Critic via periodicEvaluate.
        // The Critic's detectOscillation() requires recentGoalNames.size() >= OSCILLATION_WINDOW (6)
        // and recordGoalName happens AFTER the oscillation check in periodicEvaluate.
        // So we need to record enough entries first, then create the A-B-A-B tail.

        // Build a third "filler" goal to pre-populate the deque
        Intent filler1 = makeIntent(IntentType.AUTONOMOUS, "idle", GoalCategory.REGROUP,
                score(0.3f, 0.3f, 0.3f), 0);
        Intent filler2 = makeIntent(IntentType.AUTONOMOUS, "craft", GoalCategory.SUPPLY,
                score(0.3f, 0.3f, 0.3f), 0);

        // Pre-populate: 2 filler entries + A, B, A → 5 entries recorded.
        // On the 6th call (B), detectOscillation will see 5 entries (>= 6 is needed).
        // Actually we need 6+ entries in the deque WHEN detectOscillation fires.
        // After 5 periodicEvaluate calls, 5 entries are recorded.
        // On the 6th call, detectOscillation sees 5 entries (< 6) → still CONTINUE, then records 6th.
        // On the 7th call, detectOscillation sees 6 entries with last 4 = A-B-A-B → ABANDON.

        // Calls: filler1, filler2, A, B, A, B, A  →  at call 7 the deque has 6 entries and
        //        last 4 are B-A-B-A which does NOT match. Let me recalculate.

        // detectOscillation checks: recent[last] == recent[last-2] && recent[last-1] == recent[last-3]
        //   && recent[last] != recent[last-1]
        // So we need the deque's last 4 entries to be X-Y-X-Y where X != Y.
        // After recording: [filler1, filler2, A, B, A, B] → 6 entries
        // On 7th call with goal A, detectOscillation sees [filler1, filler2, A, B, A, B]
        //   last=5: recent[5]=B, recent[3]=B ✓, recent[4]=A, recent[2]=A ✓, B!=A ✓ → ABANDON!
        // Wait, but recordGoalName is called at END of periodicEvaluate, AFTER detectOscillation.
        // So on the 7th call (goalA), deque already has [f1, f2, A, B, A, B] = 6 entries.
        // detectOscillation sees those 6, checks last 4: A, B, A, B → match → ABANDON.

        filler1.select(50);
        critic.periodicEvaluate(filler1, null, 50); // records filler1
        filler2.select(100);
        critic.periodicEvaluate(filler2, null, 100); // records filler2

        goalA.select(150);
        CriticVerdict v1 = critic.periodicEvaluate(goalA, null, 150); // records A, deque=[f1,f2,A]
        assertEquals(CriticVerdict.Action.CONTINUE, v1.action());

        goalB.select(200);
        CriticVerdict v2 = critic.periodicEvaluate(goalB, null, 200); // records B, deque=[f1,f2,A,B]
        assertEquals(CriticVerdict.Action.CONTINUE, v2.action());

        CriticVerdict v3 = critic.periodicEvaluate(goalA, null, 300); // records A, deque=[f1,f2,A,B,A]
        assertEquals(CriticVerdict.Action.CONTINUE, v3.action());

        CriticVerdict v4 = critic.periodicEvaluate(goalB, null, 400); // records B, deque=[f1,f2,A,B,A,B]
        assertEquals(CriticVerdict.Action.CONTINUE, v4.action());

        // 7th call: detectOscillation sees [f1,f2,A,B,A,B] (6 entries)
        // last=5: B==B(idx3) ✓, A(idx4)==A(idx2) ✓, B!=A ✓ → ABANDON
        CriticVerdict v5 = critic.periodicEvaluate(goalA, null, 500);
        assertEquals(CriticVerdict.Action.ABANDON, v5.action(),
                "A-B-A-B pattern should trigger oscillation ABANDON");
        assertTrue(v5.reason().contains("oscillation"),
                "reason should mention oscillation");

        // Apply verdict: current goal (A, the one passed to periodicEvaluate) should be dropped
        deliberator.deliberate(
                new IntentSelectionResult(goalA, List.of(), Map.of(), 500), 500);
        deliberator.applyCriticVerdict(v5, 500);

        assertEquals(IntentState.DROPPED, goalA.state(),
                "goal A should be dropped after oscillation abandon");
        assertNull(deliberator.currentGoal(),
                "deliberator should have no current goal after oscillation abandon");
    }
}
