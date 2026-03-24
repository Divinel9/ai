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
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * [CODEX TASK] 지정한 좌표에 블록을 놓습니다.
 * 파라미터: x(int), y(int), z(int), block_id(string)
 *
 * 구현 방법:
 *   1. 인벤토리에 해당 블록이 있는지 확인 (없으면 fail)
 *   2. 위치가 공기 블록인지 확인 (이미 블록 있으면 fail)
 *   3. companion 이 충분히 가까운지 확인
 *   4. world.setBlockState(pos, blockState) 로 블록 설치
 */
public final class PlaceBlockTool {

    private PlaceBlockTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "place_block",
            "지정한 좌표에 블록을 놓습니다. 인벤토리에 해당 블록이 있어야 합니다.",
            List.of(
                ToolParam.required("x", "integer", "배치할 X 좌표"),
                ToolParam.required("y", "integer", "배치할 Y 좌표"),
                ToolParam.required("z", "integer", "배치할 Z 좌표"),
                ToolParam.required("block_id", "string", "놓을 블록 ID (예: minecraft:oak_planks)")
            ),
            PlaceBlockTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        int x = params.get("x").getAsInt();
        int y = params.get("y").getAsInt();
        int z = params.get("z").getAsInt();
        String blockId = params.get("block_id").getAsString();
        BlockPos pos = new BlockPos(x, y, z);

        Block block;
        try {
            Identifier identifier = Identifier.of(blockId);
            if (!Registries.BLOCK.containsId(identifier)) {
                return new ToolResult("", "place_block", false, "알 수 없는 블록: " + blockId);
            }
            block = Registries.BLOCK.get(identifier);
        } catch (Exception e) {
            return new ToolResult("", "place_block", false, "알 수 없는 블록: " + blockId);
        }

        if (!companion.getWorld().getBlockState(pos).isAir()) {
            return new ToolResult("", "place_block", false, "이미 블록이 있음: " + pos.toShortString());
        }

        // R-H6: Check for adjacent solid block support (no floating blocks)
        boolean hasSupport = false;
        for (Direction dir : Direction.values()) {
            BlockState neighbor = companion.getWorld().getBlockState(pos.offset(dir));
            if (!neighbor.isAir()) {
                hasSupport = true;
                break;
            }
        }
        if (!hasSupport) {
            return new ToolResult("", "place_block", false, "지지면 없음 (공중 설치 불가): " + pos.toShortString());
        }

        // Check if companion has the block in inventory (CRITICAL 3)
        InventoryController inv = companion.getInventoryController();
        String blockName = Registries.BLOCK.getId(block).getPath();
        List<ItemStack> extracted = inv.extractMatchingStacks(blockName, 1);
        int extractedCount = extracted.stream().mapToInt(ItemStack::getCount).sum();
        if (extractedCount <= 0) {
            return new ToolResult("", "place_block", false, "인벤토리에 블록이 없음: " + blockId);
        }

        double distSq = companion.getBlockPos().getSquaredDistance(pos);
        if (distSq > 20.25D) {
            // Return the block to inventory since we can't place it yet
            for (ItemStack stack : extracted) {
                inv.returnStack(stack);
            }
            companion.getNavigation().startMovingTo(x + 0.5D, y, z + 0.5D, 1.0D);
            return new ToolResult("", "place_block", true, "접근 중 (다음 턴에 다시 시도)");
        }

        companion.swingHand(Hand.MAIN_HAND);
        BlockState placementState = block.getDefaultState();
        try {
            if (placementState.contains(Properties.HORIZONTAL_FACING)) {
                Direction facing = companion.getHorizontalFacing();
                placementState = placementState.with(Properties.HORIZONTAL_FACING, facing);
            } else if (placementState.contains(Properties.FACING)) {
                Direction facing = companion.getHorizontalFacing();
                placementState = placementState.with(Properties.FACING, facing);
            } else if (placementState.contains(Properties.AXIS)) {
                placementState = placementState.with(Properties.AXIS, Direction.Axis.Y);
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.debug("Failed to set block state properties for placement, using default", exception);
        }
        companion.getWorld().setBlockState(pos, placementState);
        companion.getWorld().playSound(null, pos, placementState.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 1.0F);
        return new ToolResult("", "place_block", true, blockId + " 설치 완료: " + pos.toShortString());
    }
}
