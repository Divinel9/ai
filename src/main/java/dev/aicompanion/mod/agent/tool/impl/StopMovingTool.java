package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * [CODEX TASK] 이동을 멈추고 제자리에 섭니다.
 *
 * 구현 방법:
 *   companion.getNavigation().stop() 호출
 *   companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.WAIT) 호출
 */
public final class StopMovingTool {

    private StopMovingTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "stop_moving",
            "이동을 멈추고 현재 위치에 멈춥니다.",
            (companion, player, params) -> execute(companion, player, params)
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.WAIT);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.WAIT);
        return new ToolResult("", "stop_moving", true, "이동 정지");
    }
}
