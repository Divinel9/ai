package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.source.IntentSource;
import dev.aicompanion.mod.skill.intent.source.IntentSourceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Edge-case tests for {@link IntentArena} — stress, null handling, rapid ticking, sequencing.
 */
class IntentArenaEdgeCaseTest {

    private IntentArena arena;

    @BeforeEach
    void setUp() {
        arena = new IntentArena();
    }

    // ── Helpers ───────────────────────────────────────────────────────────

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

    private IntentScore safetyScore() {
        return IntentScore.safetyReflex(1.0f, 0.2f);
    }

    // ── Stub IntentSource ─────────────────────────────────────────────────

    private static class StubSource implements IntentSource {
        private final String sourceName;
        private final IntentType type;
        private List<IntentCandidate> candidates = new ArrayList<>();

        StubSource(String name, IntentType type) {
            this.sourceName = name;
            this.type = type;
        }

        void setCandidates(List<IntentCandidate> c) { this.candidates = c; }

        @Override public IntentType type() { return type; }
        @Override public String name() { return sourceName; }
        @Override public boolean isActive() { return true; }

        @Override
        public List<IntentCandidate> generateCandidates(IntentSourceContext context) {
            return candidates;
        }
    }

    // ── Tests ─────────────────────────────────────────────────────────────

    @Test
    void arenaWith100Candidates_doesNotCrash() {
        StubSource src = new StubSource("bulk-src", IntentType.AUTONOMOUS);
        List<IntentCandidate> candidates = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            Intent intent = makeIntent(IntentType.AUTONOMOUS,
                    "skill-" + i, GoalCategory.EXPLORE,
                    score(0.01f * (i % 100), 0.5f, 0.5f), i);
            candidates.add(new IntentCandidate(intent, intent.score(), List.of()));
        }
        src.setCandidates(candidates);
        arena.registerSource(src);

        IntentSelectionResult result = assertDoesNotThrow(() -> arena.evaluate(ctx(100)),
                "arena with 100 candidates should not crash");
        assertNotNull(result.selected(), "should select one from 100 candidates");
    }

    @Test
    void arenaWithAllSameScoreCandidates_picksOne() {
        StubSource src = new StubSource("same-score-src", IntentType.AUTONOMOUS);
        IntentScore sameScore = score(0.5f, 0.5f, 0.5f);
        List<IntentCandidate> candidates = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            // Use different GoalCategories to avoid duplicate merging
            GoalCategory cat = GoalCategory.values()[i % GoalCategory.values().length];
            Intent intent = makeIntent(IntentType.AUTONOMOUS,
                    "skill-" + i, cat, sameScore, 0);
            candidates.add(new IntentCandidate(intent, intent.score(), List.of()));
        }
        src.setCandidates(candidates);
        arena.registerSource(src);

        IntentSelectionResult result = arena.evaluate(ctx(100));

        assertNotNull(result.selected(), "arena should pick one even when all scores are equal");
    }

    @Test
    void rapidTickCalls_doesNotCrash() {
        StubSource src = new StubSource("rapid-src", IntentType.AUTONOMOUS);
        Intent intent = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0, 100000);
        src.setCandidates(List.of(new IntentCandidate(intent, intent.score(), List.of())));
        arena.registerSource(src);

        // Evaluate every single tick for 200 ticks
        assertDoesNotThrow(() -> {
            for (int tick = 0; tick < 200; tick++) {
                arena.evaluate(ctx(tick));
            }
        }, "rapid per-tick evaluation should not crash");
    }

    @Test
    void playerIntent_preemptsAutonomous_thenResumesOnCompletion() {
        // Set up autonomous as current
        Intent auto = makeIntent(IntentType.AUTONOMOUS, "gather", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        StubSource src = new StubSource("auto-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(auto, auto.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));
        assertEquals(IntentState.SELECTED, auto.state());

        // Player command preempts
        Intent player = makeIntent(IntentType.PLAYER_COMMAND, "follow", GoalCategory.ASSIST_PLAYER,
                playerScore(), 200);
        arena.insertImmediate(player);
        src.setCandidates(List.of());
        arena.evaluate(ctx(300));
        assertEquals(IntentState.SUSPENDED, auto.state(), "autonomous should be suspended by player command");

        // Complete the player command
        arena.onIntentCompleted(player.id(), 400);
        arena.evaluate(ctx(500));

        // Resume suspended
        arena.tryResumeSuspended(600);
        assertEquals(IntentState.RESUMED, auto.state(),
                "autonomous intent should resume after player command completes");
    }

    @Test
    void multipleSafetyReflexesInSequence() {
        StubSource src = new StubSource("auto-src", IntentType.AUTONOMOUS);
        Intent auto = makeIntent(IntentType.AUTONOMOUS, "build", GoalCategory.BUILD_RESUME,
                score(0.5f, 0.5f, 0.5f), 0);
        src.setCandidates(List.of(new IntentCandidate(auto, auto.score(), List.of())));
        arena.registerSource(src);
        arena.evaluate(ctx(100));

        // First safety reflex
        Intent safety1 = makeIntent(IntentType.SURVIVAL_REFLEX, "flee-creeper", GoalCategory.SURVIVAL,
                safetyScore(), 200);
        arena.insertImmediate(safety1);
        src.setCandidates(List.of());
        arena.evaluate(ctx(300));
        assertEquals(IntentState.SUSPENDED, auto.state());

        // Complete first safety, then second safety arrives immediately
        arena.onIntentCompleted(safety1.id(), 400);
        arena.evaluate(ctx(500));

        Intent safety2 = makeIntent(IntentType.SURVIVAL_REFLEX, "flee-skeleton", GoalCategory.SURVIVAL,
                safetyScore(), 500);
        arena.insertImmediate(safety2);
        arena.evaluate(ctx(600));

        // Arena should handle sequential safety reflexes without error
        assertNotNull(arena.currentlySelected(), "arena should have a selected intent after multiple safety reflexes");
    }

    @Test
    void intentWithNullSkillName_doesNotCrashArena() {
        Intent intentNoSkill = Intent.builder(IntentType.AUTONOMOUS)
                .skillName(null)
                .goalCategory(GoalCategory.EXPLORE)
                .score(score(0.5f, 0.5f, 0.5f))
                .priority(ControlArbiter.Priority.TASK)
                .createdTick(0)
                .description("no-skill-intent")
                .build();

        StubSource src = new StubSource("null-skill-src", IntentType.AUTONOMOUS);
        src.setCandidates(List.of(new IntentCandidate(intentNoSkill, intentNoSkill.score(), List.of())));
        arena.registerSource(src);

        IntentSelectionResult result = assertDoesNotThrow(() -> arena.evaluate(ctx(100)),
                "intent with null skillName should not crash arena");
        assertNotNull(result.selected());
    }

    @Test
    void evaluateWithEmptyContext_doesNotCrash() {
        // Context with null companion and player, empty nearbyEntities
        IntentSourceContext emptyCtx = new IntentSourceContext(
                null, null, List.of(), 0,
                false, 0, false,
                0f, 0f, 0, 0,
                false, 0, null, null);

        StubSource src = new StubSource("empty-ctx-src", IntentType.AUTONOMOUS);
        Intent intent = makeIntent(IntentType.AUTONOMOUS, "idle", GoalCategory.EXPLORE,
                score(0.3f, 0.3f, 0.3f), 0);
        src.setCandidates(List.of(new IntentCandidate(intent, intent.score(), List.of())));
        arena.registerSource(src);

        IntentSelectionResult result = assertDoesNotThrow(() -> arena.evaluate(emptyCtx),
                "evaluate with empty/null context fields should not crash");
        assertNotNull(result);
    }
}
