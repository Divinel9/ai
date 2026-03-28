package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.skill.FailureRecoveryPolicy.RecoveryAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pure-logic tests for FailureRecoveryPolicy.
 * No Minecraft bootstrap required.
 */
final class FailureRecoveryPolicyTest {

    private FailureRecoveryPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new FailureRecoveryPolicy();
    }

    // ── Default action mappings ──────────────────────────────────────────

    @Test
    void stuckReturnsRetry() {
        assertEquals(RecoveryAction.RETRY, policy.decide("test_skill", FailureCode.STUCK));
    }

    @Test
    void noItemReturnsReplan() {
        assertEquals(RecoveryAction.REPLAN, policy.decide("test_skill", FailureCode.NO_ITEM));
    }

    @Test
    void targetGoneReturnsSkip() {
        assertEquals(RecoveryAction.SKIP, policy.decide("test_skill", FailureCode.TARGET_GONE));
    }

    @Test
    void protectedBlockReturnsAbort() {
        assertEquals(RecoveryAction.ABORT, policy.decide("test_skill", FailureCode.PROTECTED_BLOCK));
    }

    @Test
    void cancelledReturnsSkip() {
        assertEquals(RecoveryAction.SKIP, policy.decide("test_skill", FailureCode.CANCELLED));
    }

    @Test
    void preconditionFailedReturnsReplan() {
        assertEquals(RecoveryAction.REPLAN, policy.decide("test_skill", FailureCode.PRECONDITION_FAILED));
    }

    // ── Retry escalation ─────────────────────────────────────────────────

    @Test
    void retryEscalatesToReplanAfterMaxRetries() {
        String skill = "goto";

        // MAX_RETRIES is 2, so first two calls return RETRY, third escalates
        RecoveryAction first = policy.decide(skill, FailureCode.STUCK);
        assertEquals(RecoveryAction.RETRY, first);

        RecoveryAction second = policy.decide(skill, FailureCode.STUCK);
        assertEquals(RecoveryAction.RETRY, second);

        RecoveryAction third = policy.decide(skill, FailureCode.STUCK);
        assertEquals(RecoveryAction.REPLAN, third, "Should escalate to REPLAN after exceeding max retries");
    }

    // ── clearRetries ─────────────────────────────────────────────────────

    @Test
    void clearRetriesResetsCounterForSkill() {
        String skill = "mine_block";

        // Use up one retry
        policy.decide(skill, FailureCode.STUCK);
        policy.decide(skill, FailureCode.STUCK);

        // Clear and verify counter is reset
        policy.clearRetries(skill);

        // Should get RETRY again (counter was reset)
        assertEquals(RecoveryAction.RETRY, policy.decide(skill, FailureCode.STUCK));
        assertEquals(RecoveryAction.RETRY, policy.decide(skill, FailureCode.STUCK));
    }

    // ── clearAll ─────────────────────────────────────────────────────────

    @Test
    void clearAllResetsAllCounters() {
        // Accumulate retries on multiple skills
        policy.decide("skill_a", FailureCode.STUCK);
        policy.decide("skill_a", FailureCode.STUCK);
        policy.decide("skill_b", FailureCode.STUCK);

        policy.clearAll();

        // Both should be reset
        assertEquals(RecoveryAction.RETRY, policy.decide("skill_a", FailureCode.STUCK));
        assertEquals(RecoveryAction.RETRY, policy.decide("skill_b", FailureCode.STUCK));
    }

    // ── statusSummary ────────────────────────────────────────────────────

    @Test
    void statusSummaryDoesNotThrow() {
        String summary = policy.statusSummary();
        assertNotNull(summary);
        assertFalse(summary.isEmpty());

        // Also check after some activity
        policy.decide("skill_x", FailureCode.STUCK);
        String summaryAfter = policy.statusSummary();
        assertNotNull(summaryAfter);
    }
}
