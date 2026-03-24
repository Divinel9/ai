package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * [CODEX TASK] 위험에서 도망칩니다. 플레이어 방향으로 이동합니다.
 *
 * 구현 방법:
 *   플레이어가 있으면 플레이어 쪽으로 빠르게 이동
 *   없으면 현재 위치에서 반대 방향으로 이동
 *   SurvivalController.java 참고
 */
public final class FleeTool {

    private FleeTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "flee",
            "위험에서 도망쳐 플레이어 또는 안전한 곳으로 이동합니다.",
            (companion, player, params) -> execute(companion, player, params)
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        companion.setTarget(null);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);

        if (player != null) {
            companion.getNavigation().startMovingTo(player, 1.5D);
            return new ToolResult("", "flee", true, "플레이어 쪽으로 도망 중 (FOLLOW_PLAYER 전환)");
        }

        Vec3d fallbackDirection = companion.getRotationVector().multiply(-6.0D);
        Vec3d fallbackTarget = companion.getPos().add(fallbackDirection);
        companion.getNavigation().startMovingTo(fallbackTarget.x, fallbackTarget.y, fallbackTarget.z, 1.2D);
        return new ToolResult("", "flee", true, "위협에서 멀어지는 방향으로 도망 중 (FOLLOW_PLAYER 전환)");
    }
}
