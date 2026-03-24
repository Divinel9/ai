package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * 다 자란 작물을 수확하여 동료 인벤토리에 추가합니다.
 * breakBlock(pos, false) 로 아이템 월드 드롭을 방지하고,
 * Block.getDroppedStacks 로 드롭 목록을 계산하여 동료 인벤토리에 직접 넣습니다.
 */
public final class HarvestCropTool {

    private HarvestCropTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "harvest_crop",
            "다 자란 작물을 수확합니다. 아직 안 자란 작물은 건드리지 않습니다.",
            List.of(
                ToolParam.required("x", "integer", "수확 중심 X 좌표"),
                ToolParam.required("z", "integer", "수확 중심 Z 좌표"),
                ToolParam.optional("radius", "integer", "수확 범위 반경 (기본값 8)")
            ),
            HarvestCropTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        int centerX = params.get("x").getAsInt();
        int centerZ = params.get("z").getAsInt();
        int radius = params.has("radius") ? Math.min(16, Math.max(0, params.get("radius").getAsInt())) : 8;
        int centerY = companion.getBlockPos().getY();

        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return new ToolResult("", "harvest_crop", false, "서버 월드가 아님");
        }

        InventoryController inv = companion.getInventoryController();
        int harvested = 0;

        for (BlockPos pos : BlockPos.iterate(
            new BlockPos(centerX - radius, centerY - 1, centerZ - radius),
            new BlockPos(centerX + radius, centerY + 2, centerZ + radius)
        )) {
            BlockState state = serverWorld.getBlockState(pos);
            if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMature(state)) {
                continue;
            }

            // Calculate drops before breaking
            List<ItemStack> drops = Block.getDroppedStacks(state, serverWorld, pos, null, companion, ItemStack.EMPTY);

            // Break without dropping items into the world
            if (serverWorld.breakBlock(pos, false, companion)) {
                for (ItemStack drop : drops) {
                    inv.add(drop);
                }
                harvested++;
            }
        }

        if (harvested == 0) {
            return new ToolResult("", "harvest_crop", false, "수확할 다 자란 작물이 없음");
        }
        return new ToolResult("", "harvest_crop", true, "작물 수확 완료: " + harvested + "개");
    }
}
