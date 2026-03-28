package dev.aicompanion.mod.skill;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Edge-case tests for {@link ExecutionReceipt}.
 * No Minecraft bootstrap required.
 */
final class ExecutionReceiptEdgeCaseTest {

    // ── null failureCode ─────────────────────────────────────────────────

    @Test
    void canCreateReceiptWithNullFailureCode() {
        ExecutionReceipt receipt = new ExecutionReceipt(
                UUID.randomUUID(), "test_skill", SkillSource.PLAYER_FAST_PATH,
                SkillResult.Status.SUCCESS, null, "all good",
                0L, 10L, 10,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                "intent-1", "PLAYER", null);

        assertNull(receipt.failureCode());
        assertTrue(receipt.succeeded());
    }

    @Test
    void fromFactoryWithSuccessResultHasNullFailureCode() {
        SkillResult result = SkillResult.success("done");
        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "speak", SkillSource.REACTIVE,
                result, 0L, 5L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                "i-1", "REACTIVE", null);

        assertNull(receipt.failureCode());
    }

    // ── null intentId / intentType ───────────────────────────────────────

    @Test
    void canCreateReceiptWithNullIntentId() {
        ExecutionReceipt receipt = new ExecutionReceipt(
                UUID.randomUUID(), "goto", SkillSource.PLAYER_FAST_PATH,
                SkillResult.Status.SUCCESS, null, "arrived",
                0L, 20L, 20,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                null, "PLAYER", null);

        assertNull(receipt.intentId());
        assertDoesNotThrow(receipt::toLogLine);
    }

    @Test
    void canCreateReceiptWithNullIntentType() {
        ExecutionReceipt receipt = new ExecutionReceipt(
                UUID.randomUUID(), "craft", SkillSource.PLAYER_PLAN,
                SkillResult.Status.SUCCESS, null, "crafted",
                0L, 30L, 30,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                "intent-42", null, null);

        assertNull(receipt.intentType());
        assertDoesNotThrow(receipt::toLogLine);
    }

    @Test
    void canCreateReceiptWithBothIntentFieldsNull() {
        SkillResult result = SkillResult.success("ok");
        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "follow", SkillSource.AUTONOMY,
                result, 100L, 200L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                null, null, null);

        assertNull(receipt.intentId());
        assertNull(receipt.intentType());
        String logLine = assertDoesNotThrow(receipt::toLogLine);
        assertNotNull(logLine);
    }

    // ── Very long summary ────────────────────────────────────────────────

    @Test
    void veryLongSummaryDoesNotBreakToLogLine() {
        String longSummary = "A".repeat(10_000);
        SkillResult result = new SkillResult(
                SkillResult.Status.SUCCESS, null, longSummary, 1f, false);

        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "build", SkillSource.PLAYER_PLAN,
                result, 0L, 100L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                "intent-long", "PLAYER", null);

        assertEquals(longSummary, receipt.summary());
        String logLine = assertDoesNotThrow(receipt::toLogLine,
                "toLogLine() should handle very long summary without exception");
        assertNotNull(logLine);
        assertTrue(logLine.contains("build"));
        assertTrue(logLine.contains("SUCCESS"));
    }

    @Test
    void emptySummaryDoesNotBreakToLogLine() {
        SkillResult result = new SkillResult(
                SkillResult.Status.FAILED, FailureCode.STUCK, "", 0f, true);

        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "mine_block", SkillSource.AUTONOMY,
                result, 0L, 5L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                null, null,
                FailureRecoveryPolicy.RecoveryAction.RETRY);

        String logLine = assertDoesNotThrow(receipt::toLogLine);
        assertNotNull(logLine);
        assertTrue(logLine.contains("STUCK"));
    }

    @Test
    void nullSummaryDoesNotBreakToLogLine() {
        SkillResult result = new SkillResult(
                SkillResult.Status.RUNNING, null, null, 0.5f, false);

        ExecutionReceipt receipt = ExecutionReceipt.from(
                UUID.randomUUID(), "explore", SkillSource.IDLE,
                result, 0L, 1L,
                BlockPos.ORIGIN, BlockPos.ORIGIN,
                null, null, null);

        assertNull(receipt.summary());
        String logLine = assertDoesNotThrow(receipt::toLogLine);
        assertNotNull(logLine);
    }
}
