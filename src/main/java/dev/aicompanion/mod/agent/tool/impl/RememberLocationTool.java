package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 특정 위치를 기억에 저장합니다.
 * 이 도구는 뼈대 구현이 이미 포함되어 있습니다.
 */
public final class RememberLocationTool {

    private RememberLocationTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "remember_location",
            "특정 좌표를 이름과 함께 기억에 저장합니다. 나중에 recall_memory 로 찾을 수 있습니다.",
            List.of(
                ToolParam.required("label", "string", "기억할 위치 이름 (예: '집', '광산 입구', '상자 창고')"),
                ToolParam.required("x", "integer", "기억할 X 좌표"),
                ToolParam.required("y", "integer", "기억할 Y 좌표"),
                ToolParam.required("z", "integer", "기억할 Z 좌표")
            ),
            RememberLocationTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String label = params.has("label") ? params.get("label").getAsString() : "위치";
        int x = params.has("x") ? params.get("x").getAsInt() : (int) companion.getX();
        int y = params.has("y") ? params.get("y").getAsInt() : (int) companion.getY();
        int z = params.has("z") ? params.get("z").getAsInt() : (int) companion.getZ();
        BlockPos pos = new BlockPos(x, y, z);
        companion.getMemorySystem().rememberPointOfInterest("location", label, pos, companion.getWorld().getTime());
        return new ToolResult("", "remember_location", true, "위치 기억 완료: " + label + " at " + pos.toShortString());
    }
}
