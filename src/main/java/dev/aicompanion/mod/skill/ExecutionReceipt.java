package dev.aicompanion.mod.skill;

import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * 스킬 실행 결과의 구조화된 영수증.
 * <p>
 * SharedTruth, MemoryFacade, DialogueGeneratorV2에서 결과 보고에 사용.
 * 기존 SkillResult보다 더 상세한 실행 컨텍스트를 포함.
 */
public record ExecutionReceipt(
        UUID executionId,
        String skillName,
        SkillSource source,
        SkillResult.Status status,
        FailureCode failureCode,
        String summary,
        long startTick,
        long endTick,
        int durationTicks,
        BlockPos startPos,
        BlockPos endPos,
        String intentId,
        String intentType,
        FailureRecoveryPolicy.RecoveryAction recoveryAction
) {
    public boolean succeeded() { return status == SkillResult.Status.SUCCESS; }
    public boolean failed() { return status == SkillResult.Status.FAILED; }

    public static ExecutionReceipt from(
            UUID executionId, String skillName, SkillSource source,
            SkillResult result, long startTick, long endTick,
            BlockPos startPos, BlockPos endPos,
            String intentId, String intentType,
            FailureRecoveryPolicy.RecoveryAction recoveryAction) {
        return new ExecutionReceipt(
                executionId, skillName, source,
                result.status(), result.failureCode(), result.summary(),
                startTick, endTick, (int)(endTick - startTick),
                startPos, endPos,
                intentId, intentType, recoveryAction);
    }

    public String toLogLine() {
        return String.format("[RECEIPT] %s %s/%s duration=%dticks intent=%s recovery=%s",
                skillName, status, failureCode != null ? failureCode : "OK",
                durationTicks, intentType, recoveryAction);
    }
}
