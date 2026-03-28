package dev.aicompanion.mod.skill;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ExecutionReceipt}.
 */
class ExecutionReceiptTest {

    // ── from() ───────────────────────────────────────────────────────────

    @Test
    void from_createsValidReceipt() {
        UUID execId = UUID.randomUUID();
        SkillResult result = SkillResult.success("gathered 3 oak logs");

        ExecutionReceipt receipt = ExecutionReceipt.from(
                execId, "gather_wood", SkillSource.AUTONOMY,
                result, 100L, 150L,
                new BlockPos(10, 64, 20), new BlockPos(15, 64, 25),
                "intent-abc", "AUTONOMOUS",
                FailureRecoveryPolicy.RecoveryAction.SKIP);

        assertEquals(execId, receipt.executionId());
        assertEquals("gather_wood", receipt.skillName());
        assertEquals(SkillSource.AUTONOMY, receipt.source());
        assertEquals(SkillResult.Status.SUCCESS, receipt.status());
        assertNull(receipt.failureCode());
        assertEquals("gathered 3 oak logs", receipt.summary());
        assertEquals(100L, receipt.startTick());
        assertEquals(150L, receipt.endTick());
        assertEquals(50, receipt.durationTicks());
        assertEquals(new BlockPos(10, 64, 20), receipt.startPos());
        assertEquals(new BlockPos(15, 64, 25), receipt.endPos());
        assertEquals("intent-abc", receipt.intentId());
        assertEquals("AUTONOMOUS", receipt.intentType());
        assertEquals(FailureRecoveryPolicy.RecoveryAction.SKIP, receipt.recoveryAction());
    }

    // ── succeeded() / failed() ──────────────────────────────────────────

    @Test
    void succeeded_returnsTrueForSuccess() {
        SkillResult result = SkillResult.success("done");
        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "test_skill", SkillSource.PLAYER_FAST_PATH,
                result, 0L, 10L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                null, null, null);

        assertTrue(receipt.succeeded(), "succeeded() should return true for SUCCESS status");
        assertFalse(receipt.failed(), "failed() should return false for SUCCESS status");
    }

    @Test
    void failed_returnsTrueForFailure() {
        SkillResult result = SkillResult.failed(FailureCode.NO_PATH, "could not find path", false);
        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "move_to", SkillSource.AUTONOMY,
                result, 0L, 20L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                null, null, FailureRecoveryPolicy.RecoveryAction.REPLAN);

        assertTrue(receipt.failed(), "failed() should return true for FAILED status");
        assertFalse(receipt.succeeded(), "succeeded() should return false for FAILED status");
        assertEquals(FailureCode.NO_PATH, receipt.failureCode());
    }

    @Test
    void running_isNeitherSucceededNorFailed() {
        SkillResult result = SkillResult.running("still working");
        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "build", SkillSource.PLAYER_PLAN,
                result, 0L, 5L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                null, null, null);

        assertFalse(receipt.succeeded());
        assertFalse(receipt.failed());
    }

    // ── toLogLine() ─────────────────────────────────────────────────────

    @Test
    void toLogLine_doesNotThrow_andContainsKeyInfo() {
        SkillResult result = SkillResult.success("mined 5 stone");
        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "mine_block", SkillSource.AUTONOMY,
                result, 200L, 250L,
                new BlockPos(0, 60, 0), new BlockPos(5, 60, 5),
                "intent-xyz", "AUTONOMOUS",
                FailureRecoveryPolicy.RecoveryAction.SKIP);

        String logLine = assertDoesNotThrow(receipt::toLogLine,
                "toLogLine() should not throw");

        assertTrue(logLine.contains("mine_block"), "log line should contain skill name");
        assertTrue(logLine.contains("SUCCESS"), "log line should contain status");
        assertTrue(logLine.contains("AUTONOMOUS"), "log line should contain intent type");
        assertTrue(logLine.contains("50"), "log line should contain duration ticks");
    }

    @Test
    void toLogLine_withNullFailureCode_showsOK() {
        SkillResult result = SkillResult.success("done");
        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "speak", SkillSource.REACTIVE,
                result, 0L, 1L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                null, "REACTIVE", null);

        String logLine = receipt.toLogLine();
        assertTrue(logLine.contains("OK"), "log line should show OK when failureCode is null");
    }
}
