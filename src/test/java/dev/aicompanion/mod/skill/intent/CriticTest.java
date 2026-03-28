package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.FailureCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CriticTest {

    private Critic critic;

    @BeforeEach
    void setUp() {
        critic = new Critic();
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private Intent makeGoal(IntentType type, String skill, long createdTick) {
        Intent intent = Intent.builder(type)
                .skillName(skill)
                .goalCategory(GoalCategory.SUPPLY)
                .score(new IntentScore(0.5f, 0.5f, 0.5f, 0, 0, 0, 0, 0, 0))
                .priority(ControlArbiter.Priority.TASK)
                .createdTick(createdTick)
                .expirationTick(createdTick + 60000)
                .description(skill + "-goal")
                .build();
        intent.select(createdTick);
        return intent;
    }

    // ── Tests ────────────────────────────────────────────────────────────

    @Test
    void onSkillCompletedReturnsContinue() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "gather", 0);

        CriticVerdict verdict = critic.onSkillCompleted(goal, "gather", 100);

        assertEquals(CriticVerdict.Action.CONTINUE, verdict.action());
    }

    @Test
    void onSkillFailedTransientReturnsReplan() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "moveTo", 0);

        CriticVerdict verdict = critic.onSkillFailed(goal, "moveTo", FailureCode.NO_PATH, 100);

        assertEquals(CriticVerdict.Action.REPLAN, verdict.action(),
                "transient failure should trigger REPLAN");
    }

    @Test
    void onSkillFailedStructuralReturnsAbandon() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "craft", 0);

        CriticVerdict verdict = critic.onSkillFailed(goal, "craft", FailureCode.NO_RECIPE, 100);

        assertEquals(CriticVerdict.Action.ABANDON, verdict.action(),
                "structural failure (NO_RECIPE) should trigger ABANDON");
    }

    @Test
    void onSkillFailedRepeatedThreeTimesReturnsAbandon() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "moveTo", 0);

        // First two transient failures -> REPLAN
        CriticVerdict v1 = critic.onSkillFailed(goal, "moveTo", FailureCode.STUCK, 100);
        assertEquals(CriticVerdict.Action.REPLAN, v1.action());

        // Need to advance tick past cooldown (100 ticks) for second replan
        CriticVerdict v2 = critic.onSkillFailed(goal, "moveTo", FailureCode.STUCK, 300);
        assertEquals(CriticVerdict.Action.REPLAN, v2.action());

        // Third failure -> ABANDON due to repeated failure
        CriticVerdict v3 = critic.onSkillFailed(goal, "moveTo", FailureCode.STUCK, 500);
        assertEquals(CriticVerdict.Action.ABANDON, v3.action(),
                "third repeated failure should trigger ABANDON");
    }

    @Test
    void onStuckDetectedShortReturnsReplan() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "moveTo", 0);

        // stalledTicks below severe threshold (200*2=400) but stuck
        CriticVerdict verdict = critic.onStuckDetected(goal, "moveTo", 250, 100);

        assertEquals(CriticVerdict.Action.REPLAN, verdict.action(),
                "short stuck should trigger REPLAN");
    }

    @Test
    void onStuckDetectedSevereReturnsAbandon() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "moveTo", 0);

        // stalledTicks > STUCK_THRESHOLD_TICKS * 2 (200*2=400)
        CriticVerdict verdict = critic.onStuckDetected(goal, "moveTo", 500, 100);

        assertEquals(CriticVerdict.Action.ABANDON, verdict.action(),
                "severe stuck (500 > 400 ticks) should trigger ABANDON");
    }

    @Test
    void replanCooldownPreventsRapidReplanning() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "moveTo", 0);

        // First failure at tick 100 -> REPLAN
        CriticVerdict v1 = critic.onSkillFailed(goal, "moveTo", FailureCode.STUCK, 100);
        assertEquals(CriticVerdict.Action.REPLAN, v1.action());

        // Second failure at tick 150 (within cooldown of 100 ticks) -> CONTINUE (on cooldown)
        CriticVerdict v2 = critic.onSkillFailed(goal, "moveTo", FailureCode.STUCK, 150);
        assertEquals(CriticVerdict.Action.CONTINUE, v2.action(),
                "should return CONTINUE when replan is on cooldown");

        // Third failure at tick 250 (past cooldown) -> ABANDON (3rd failure)
        CriticVerdict v3 = critic.onSkillFailed(goal, "moveTo", FailureCode.STUCK, 250);
        assertEquals(CriticVerdict.Action.ABANDON, v3.action(),
                "third failure past cooldown should trigger ABANDON");
    }

    @Test
    void periodicEvaluateNormalReturnsContinue() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "gather", 0);

        CriticVerdict verdict = critic.periodicEvaluate(goal, null, 100);

        assertEquals(CriticVerdict.Action.CONTINUE, verdict.action());
    }

    @Test
    void onThreatEscalatedHighReturnsSuspend() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "gather", 0);

        CriticVerdict verdict = critic.onThreatEscalated(goal, "creeper", 0.9f, 100);

        assertEquals(CriticVerdict.Action.SUSPEND, verdict.action(),
                "high threat (0.9 > 0.7) should trigger SUSPEND for non-survival goal");
    }

    @Test
    void onThreatEscalatedLowReturnsContinue() {
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "gather", 0);

        CriticVerdict verdict = critic.onThreatEscalated(goal, "zombie", 0.3f, 100);

        assertEquals(CriticVerdict.Action.CONTINUE, verdict.action(),
                "low threat (0.3 <= 0.7) should return CONTINUE");
    }

    @Test
    void disabledCriticAlwaysReturnsContinue() {
        critic.setEnabled(false);
        Intent goal = makeGoal(IntentType.AUTONOMOUS, "gather", 0);

        assertEquals(CriticVerdict.Action.CONTINUE,
                critic.onSkillFailed(goal, "gather", FailureCode.STUCK, 100).action(),
                "disabled critic should return CONTINUE for skill failure");

        assertEquals(CriticVerdict.Action.CONTINUE,
                critic.onStuckDetected(goal, "gather", 500, 100).action(),
                "disabled critic should return CONTINUE for stuck detection");

        assertEquals(CriticVerdict.Action.CONTINUE,
                critic.onThreatEscalated(goal, "creeper", 0.9f, 100).action(),
                "disabled critic should return CONTINUE for threat escalation");

        assertEquals(CriticVerdict.Action.CONTINUE,
                critic.periodicEvaluate(goal, null, 100).action(),
                "disabled critic should return CONTINUE for periodic evaluate");
    }
}
