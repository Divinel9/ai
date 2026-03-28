package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.skill.FailureRecoveryPolicy.RecoveryAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Edge-case tests for {@link FailureRecoveryPolicy}.
 * No Minecraft bootstrap required.
 */
final class FailureRecoveryPolicyEdgeCaseTest {

    private FailureRecoveryPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new FailureRecoveryPolicy();
    }

    // ── RETRY -> REPLAN -> clearRetries -> RETRY again ───────────────────

    @Test
    void retryIsPossibleAgainAfterEscalationAndClear() {
        String skill = "goto";

        // Exhaust retries: 2x RETRY then escalation to REPLAN
        assertEquals(RecoveryAction.RETRY, policy.decide(skill, FailureCode.STUCK));
        assertEquals(RecoveryAction.RETRY, policy.decide(skill, FailureCode.STUCK));
        assertEquals(RecoveryAction.REPLAN, policy.decide(skill, FailureCode.STUCK));

        // After escalation the counter was already cleared internally,
        // so we should be able to RETRY again
        assertEquals(RecoveryAction.RETRY, policy.decide(skill, FailureCode.STUCK),
                "Should allow RETRY again after escalation (counter auto-cleared)");
        assertEquals(RecoveryAction.RETRY, policy.decide(skill, FailureCode.STUCK));
    }

    @Test
    void manualClearRetriesThenRetryAfterReplan() {
        String skill = "mine_block";

        // Exhaust retries
        policy.decide(skill, FailureCode.TIMEOUT);
        policy.decide(skill, FailureCode.TIMEOUT);
        RecoveryAction escalated = policy.decide(skill, FailureCode.TIMEOUT);
        assertEquals(RecoveryAction.REPLAN, escalated);

        // Explicit clearRetries and verify RETRY is available
        policy.clearRetries(skill);
        assertEquals(RecoveryAction.RETRY, policy.decide(skill, FailureCode.TIMEOUT),
                "clearRetries should reset counter so RETRY is available");
    }

    // ── Cross-skill isolation ────────────────────────────────────────────

    @Test
    void differentSkillRetryCountersAreIndependent() {
        String skillA = "goto";
        String skillB = "mine_block";

        // Exhaust retries on skillA
        policy.decide(skillA, FailureCode.STUCK);
        policy.decide(skillA, FailureCode.STUCK);
        assertEquals(RecoveryAction.REPLAN, policy.decide(skillA, FailureCode.STUCK),
                "skillA should escalate after max retries");

        // skillB should still have fresh retry budget
        assertEquals(RecoveryAction.RETRY, policy.decide(skillB, FailureCode.STUCK),
                "skillB should not be affected by skillA's retry count");
        assertEquals(RecoveryAction.RETRY, policy.decide(skillB, FailureCode.STUCK));
    }

    @Test
    void clearRetriesForOneSkillDoesNotAffectAnother() {
        String skillA = "follow";
        String skillB = "scan_area";

        // Use one retry on each
        policy.decide(skillA, FailureCode.STUCK);
        policy.decide(skillB, FailureCode.STUCK);

        // Clear only skillA
        policy.clearRetries(skillA);

        // skillA gets fresh retries
        assertEquals(RecoveryAction.RETRY, policy.decide(skillA, FailureCode.STUCK));
        assertEquals(RecoveryAction.RETRY, policy.decide(skillA, FailureCode.STUCK));

        // skillB still has its accumulated count (1 already used, so 1 more then escalate)
        assertEquals(RecoveryAction.RETRY, policy.decide(skillB, FailureCode.STUCK));
        assertEquals(RecoveryAction.REPLAN, policy.decide(skillB, FailureCode.STUCK),
                "skillB counter should be unaffected by clearing skillA");
    }

    // ── All FailureCodes produce non-null RecoveryAction ─────────────────

    @Test
    void allFailureCodesReturnNonNullRecoveryAction() {
        for (FailureCode code : FailureCode.values()) {
            RecoveryAction action = policy.decide("probe_skill", code);
            assertNotNull(action,
                    "RecoveryAction should be non-null for FailureCode." + code.name());
        }
    }

    @Test
    void allFailureCodesReturnOneOfTheDefinedActions() {
        for (FailureCode code : FailureCode.values()) {
            // Use a fresh policy per code to avoid retry counter interference
            FailureRecoveryPolicy fresh = new FailureRecoveryPolicy();
            RecoveryAction action = fresh.decide("probe", code);
            assertNotNull(action);
            // Verify it is one of the four defined actions
            assertTrue(
                    action == RecoveryAction.RETRY ||
                    action == RecoveryAction.SKIP ||
                    action == RecoveryAction.REPLAN ||
                    action == RecoveryAction.ABORT,
                    "Unexpected action for " + code + ": " + action);
        }
    }
}
