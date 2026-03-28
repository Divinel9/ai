package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.skill.ControlArbiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GoalDeliberatorTest {

    private GoalDeliberator deliberator;

    @BeforeEach
    void setUp() {
        deliberator = new GoalDeliberator();
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private Intent makeIntent(IntentType type, String skill, GoalCategory cat,
                              IntentScore score, long createdTick) {
        return Intent.builder(type)
                .skillName(skill)
                .goalCategory(cat)
                .score(score)
                .priority(priorityFor(type))
                .createdTick(createdTick)
                .expirationTick(createdTick + 6000)
                .description(skill + "-intent")
                .build();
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

    private IntentSelectionResult selectionOf(Intent selected, long tick) {
        return new IntentSelectionResult(selected, List.of(), Map.of(), tick);
    }

    // ── Tests ────────────────────────────────────────────────────────────

    @Test
    void noCurrentGoalPlusArenaSelectionSelectsNewGoal() {
        Intent candidate = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        candidate.select(100); // simulate arena selecting it

        GoalDecision decision = deliberator.deliberate(selectionOf(candidate, 100), 100);

        assertTrue(decision.hasGoal());
        assertEquals(candidate.id(), decision.selectedGoal().id());
        assertTrue(decision.reason().contains("new goal selected"));
    }

    @Test
    void sameIntentReselectedIsMaintainedHysteresis() {
        Intent intent = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        intent.select(100);
        deliberator.deliberate(selectionOf(intent, 100), 100);

        // Deliberate again with same intent
        GoalDecision decision = deliberator.deliberate(selectionOf(intent, 200), 200);

        assertEquals(intent.id(), decision.selectedGoal().id());
        assertTrue(decision.reason().contains("maintaining"));
    }

    @Test
    void playerCommandAlwaysOverridesCurrentGoal() {
        Intent auto = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        auto.select(100);
        deliberator.deliberate(selectionOf(auto, 100), 100);

        Intent player = makeIntent(IntentType.PLAYER_COMMAND, "come_here", GoalCategory.ASSIST_PLAYER,
                IntentScore.playerCommand(1.0f), 200);
        player.select(200);

        GoalDecision decision = deliberator.deliberate(selectionOf(player, 200), 200);

        assertEquals(player.id(), decision.selectedGoal().id());
        assertTrue(decision.reason().contains("player command"));
    }

    @Test
    void safetyReflexAlwaysOverridesCurrentGoal() {
        Intent auto = makeIntent(IntentType.AUTONOMOUS, "explore", GoalCategory.EXPLORE,
                score(0.5f, 0.5f, 0.5f), 0);
        auto.select(100);
        deliberator.deliberate(selectionOf(auto, 100), 100);

        Intent safety = makeIntent(IntentType.SURVIVAL_REFLEX, "flee", GoalCategory.SURVIVAL,
                IntentScore.safetyReflex(1.0f, 0.5f), 200);
        safety.select(200);

        GoalDecision decision = deliberator.deliberate(selectionOf(safety, 200), 200);

        assertEquals(safety.id(), decision.selectedGoal().id());
        assertTrue(decision.reason().contains("safety reflex"));
    }

    @Test
    void betterScoreOnlySwitchesIfImprovementAboveThreshold() {
        // Current goal with moderate score
        Intent current = makeIntent(IntentType.AUTONOMOUS, "current", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        current.select(100);
        current.updateScore(score(0.5f, 0.5f, 0.5f), 100);
        deliberator.deliberate(selectionOf(current, 100), 100);

        // Challenger with only slightly better score (below 0.05 threshold)
        Intent slightlyBetter = makeIntent(IntentType.AUTONOMOUS, "slightly", GoalCategory.EXPLORE,
                score(0.52f, 0.5f, 0.5f), 150);
        slightlyBetter.select(200);
        slightlyBetter.updateScore(score(0.52f, 0.5f, 0.5f), 200);

        GoalDecision decision = deliberator.deliberate(selectionOf(slightlyBetter, 200), 200);

        assertEquals(current.id(), decision.selectedGoal().id(),
                "should maintain current goal when improvement is below threshold");
        assertTrue(decision.reason().contains("maintaining"));
    }

    @Test
    void repeatedUnproductiveGoalIsSuppressed() {
        // To trigger suppression, we need recordGoalSwitch("looping:EXPLORE") >= 5 times.
        // recordGoalSwitch is called by selectNew (when no current goal) and switchGoal.
        // Strategy: alternate between player commands (which always override)
        // and looping intents (which also always override as player commands).
        // We use player commands to switch away, then player-typed "looping"
        // to switch back, building the count.

        // Actually simpler: use applyCriticVerdict(ABANDON) to clear goal, then
        // selectNew picks up the next "looping", incrementing the count each time.
        for (int i = 0; i < 5; i++) {
            Intent looping = makeIntent(IntentType.AUTONOMOUS, "looping", GoalCategory.EXPLORE,
                    score(0.8f, 0.8f, 0.8f), i * 100);
            looping.select(i * 100);
            looping.updateScore(score(0.8f, 0.8f, 0.8f), i * 100);
            deliberator.deliberate(selectionOf(looping, i * 100), i * 100);
            // Abandon the current goal to clear it so next iteration hits selectNew
            deliberator.applyCriticVerdict(CriticVerdict.abandon("test reset", "test"), i * 100 + 50);
        }
        // At this point, recentGoalCounts["looping:EXPLORE"] should be >= 5
        // (5 from selectNew + 5 from abandon's recordGoalSwitch = 10, but
        //  abandon only records if it calls recordGoalSwitch... let me check)
        // Actually abandon calls recordGoalSwitch(currentGoal) then clears it.
        // So "looping:EXPLORE" count = 5 (selectNew) + 5 (abandon) = 10. >= 5.

        // Now set "stable" as current goal (currentGoal is null after last abandon)
        Intent stable = makeIntent(IntentType.AUTONOMOUS, "stable", GoalCategory.SUPPLY,
                score(0.4f, 0.4f, 0.4f), 600);
        stable.select(600);
        stable.updateScore(score(0.4f, 0.4f, 0.4f), 600);
        deliberator.deliberate(selectionOf(stable, 600), 600);

        // Now "looping" tries to come back with higher score
        Intent looping = makeIntent(IntentType.AUTONOMOUS, "looping", GoalCategory.EXPLORE,
                score(0.9f, 0.9f, 0.9f), 700);
        looping.select(700);
        looping.updateScore(score(0.9f, 0.9f, 0.9f), 700);

        GoalDecision decision = deliberator.deliberate(selectionOf(looping, 700), 700);

        assertEquals(stable.id(), decision.selectedGoal().id(),
                "repeated unproductive goal should be suppressed");
        assertTrue(decision.reason().contains("suppressed") || decision.reason().contains("maintaining"),
                "reason should mention suppression");
    }

    @Test
    void applyCriticVerdictContinueNoChange() {
        Intent goal = makeIntent(IntentType.AUTONOMOUS, "task", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        goal.select(100);
        deliberator.deliberate(selectionOf(goal, 100), 100);

        deliberator.applyCriticVerdict(CriticVerdict.continueAs("all good"), 200);

        assertEquals(goal.id(), deliberator.currentGoal().id(),
                "CONTINUE verdict should not change current goal");
    }

    @Test
    void applyCriticVerdictReplanGoalMaintained() {
        Intent goal = makeIntent(IntentType.AUTONOMOUS, "task", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        goal.select(100);
        deliberator.deliberate(selectionOf(goal, 100), 100);

        deliberator.applyCriticVerdict(CriticVerdict.replan("need new approach", "transient"), 200);

        assertNotNull(deliberator.currentGoal());
        assertEquals(goal.id(), deliberator.currentGoal().id(),
                "REPLAN verdict should keep goal but signal replanning");
    }

    @Test
    void applyCriticVerdictSuspendGoalCleared() {
        Intent goal = makeIntent(IntentType.AUTONOMOUS, "task", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        goal.select(100);
        deliberator.deliberate(selectionOf(goal, 100), 100);

        deliberator.applyCriticVerdict(CriticVerdict.suspend("threat detected", "threat"), 200);

        assertNull(deliberator.currentGoal(), "SUSPEND verdict should clear current goal");
        assertEquals(IntentState.SUSPENDED, goal.state());
    }

    @Test
    void applyCriticVerdictAbandonGoalDropped() {
        Intent goal = makeIntent(IntentType.AUTONOMOUS, "task", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        goal.select(100);
        deliberator.deliberate(selectionOf(goal, 100), 100);

        deliberator.applyCriticVerdict(CriticVerdict.abandon("too many failures", "repeated_failure"), 200);

        assertNull(deliberator.currentGoal(), "ABANDON verdict should clear current goal");
        assertEquals(IntentState.DROPPED, goal.state());
    }

    @Test
    void applyCriticVerdictOverrideGoalReplaced() {
        Intent goal = makeIntent(IntentType.AUTONOMOUS, "task", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        goal.select(100);
        deliberator.deliberate(selectionOf(goal, 100), 100);

        Intent replacement = makeIntent(IntentType.AUTONOMOUS, "new-task", GoalCategory.EXPLORE,
                score(0.8f, 0.8f, 0.8f), 200);

        deliberator.applyCriticVerdict(CriticVerdict.override("better approach", replacement), 200);

        assertNotNull(deliberator.currentGoal());
        assertEquals(replacement.id(), deliberator.currentGoal().id(),
                "OVERRIDE verdict should replace goal with suggested intent");
    }

    @Test
    void statusSummaryDoesNotThrow() {
        assertDoesNotThrow(() -> deliberator.statusSummary());

        // Also test with a current goal
        Intent goal = makeIntent(IntentType.AUTONOMOUS, "task", GoalCategory.SUPPLY,
                score(0.5f, 0.5f, 0.5f), 0);
        goal.select(100);
        deliberator.deliberate(selectionOf(goal, 100), 100);

        String summary = assertDoesNotThrow(() -> deliberator.statusSummary());
        assertNotNull(summary);
        assertFalse(summary.isEmpty());
    }
}
