package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/**
 * [CODEX TASK] 지정 범위의 흙을 갈아서 농지로 만듭니다.
 * 파라미터: x(int), z(int), radius(integer, 기본값 3) - y는 companion 위치 자동
 *
 * 구현 방법:
 *   FarmingTaskController.java 참고
 *   Blocks.DIRT, GRASS_BLOCK → Blocks.FARMLAND 로 변환
 *   world.setBlockState(pos, Blocks.FARMLAND.getDefaultState())
 */
public final class TillSoilTool {

    private TillSoilTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "till_soil",
            "지정한 위치 주변의 흙을 갈아 농지(farmland)로 만듭니다.",
            List.of(
                ToolParam.required("x", "integer", "중심 X 좌표"),
                ToolParam.required("z", "integer", "중심 Z 좌표"),
                ToolParam.optional("radius", "integer", "갈 범위 반경 (기본값 3)")
            ),
            TillSoilTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        int centerX = params.get("x").getAsInt();
        int centerZ = params.get("z").getAsInt();
        int radius = params.has("radius") ? Math.min(8, Math.max(0, params.get("radius").getAsInt())) : 3;
        int centerY = companion.getBlockPos().getY();

        int tilled = 0;
        for (BlockPos pos : BlockPos.iterate(
            new BlockPos(centerX - radius, centerY - 1, centerZ - radius),
            new BlockPos(centerX + radius, centerY + 1, centerZ + radius)
        )) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!(state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK))) {
                continue;
            }
            if (!companion.getWorld().getBlockState(pos.up()).isAir()) {
                continue;
            }
            companion.getWorld().setBlockState(pos, Blocks.FARMLAND.getDefaultState());
            tilled++;
        }

        if (tilled == 0) {
            return new ToolResult("", "till_soil", false, "갈 수 있는 흙/잔디가 없음");
        }
        return new ToolResult("", "till_soil", true, "농지로 변환 완료: " + tilled + "블록");
    }
}
