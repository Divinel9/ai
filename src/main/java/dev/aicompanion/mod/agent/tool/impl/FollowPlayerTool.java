package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * [CODEX TASK] 플레이어를 따라다닙니다.
 * 파라미터: distance(number, optional, 기본값 3.0 - 이 거리 이내면 멈춤)
 *
 * 구현 방법:
 *   companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER) 호출
 *   또는 companion.getNavigation().startMovingTo(player, speed) 호출
 */
public final class FollowPlayerTool {

    private FollowPlayerTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "follow_player",
            "플레이어를 따라다닙니다. 플레이어가 이동하면 함께 이동합니다.",
            (companion, player, params) -> execute(companion, player, params)
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        if (player == null) {
            return new ToolResult("", "follow_player", false, "따라갈 플레이어 없음");
        }

        double followDistance = params.has("distance") ? params.get("distance").getAsDouble() : 3.0D;
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setRequestedFollowDistanceOverride(followDistance);
        companion.getNavigation().startMovingTo(player, 1.2D);
        return new ToolResult("", "follow_player", true, "플레이어 따라가기 시작");
    }
}
