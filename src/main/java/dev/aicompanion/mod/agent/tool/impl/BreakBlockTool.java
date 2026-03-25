package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.GatherController;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * [CODEX TASK] 지정한 좌표의 블록을 캡니다.
 * 파라미터: x(int), y(int), z(int)
 *
 * 구현 방법:
 *   1. 먼저 companion 이 블록에 충분히 가까운지 확인 (거리 <= 4.5)
 *   2. 가까우면: companion.getWorld().breakBlock(pos, true, companion) 호출
 *   3. 멀면: companion.getNavigation().startMovingTo(x, y, z, 1.2) 하고
 *            "이동 중: x,y,z 에 접근하는 중" 반환 (LLM이 다음 턴에 다시 시도)
 *   4. 블록이 공기이면 "이미 없는 블록" 반환 (success=false)
 */
public final class BreakBlockTool {

    private BreakBlockTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "break_block",
            "지정한 좌표의 블록을 캡니다. 너무 멀면 먼저 접근합니다.",
            List.of(
                ToolParam.required("x", "integer", "블록 X 좌표"),
                ToolParam.required("y", "integer", "블록 Y 좌표"),
                ToolParam.required("z", "integer", "블록 Z 좌표")
            ),
            BreakBlockTool::execute
        );
    }

    private static float computeMiningDelta(CompanionEntity companion, BlockState state, ServerWorld world, BlockPos pos) {
        float hardness = state.getHardness(world, pos);
        if (hardness < 0.0F) return 0.0F;
        if (hardness == 0.0F) return 1.0F;
        ItemStack tool = companion.getMainHandStack();
        float speed = tool.isEmpty() ? 1.0F : tool.getMiningSpeedMultiplier(state);
        boolean canHarvest = !state.isToolRequired() || (!tool.isEmpty() && tool.isSuitableFor(state));
        return speed / hardness / (canHarvest ? 30.0F : 100.0F);
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        int x = params.get("x").getAsInt();
        int y = params.get("y").getAsInt();
        int z = params.get("z").getAsInt();
        BlockPos pos = new BlockPos(x, y, z);

        if (companion.getWorld().getBlockState(pos).isAir()) {
            return new ToolResult("", "break_block", false, "이미 없는 블록: " + pos.toShortString());
        }

        double distSq = companion.getBlockPos().getSquaredDistance(pos);
        if (distSq > 20.25D) {
            companion.getNavigation().startMovingTo(x + 0.5D, y, z + 0.5D, 1.2D);
            return new ToolResult("", "break_block", true, "접근 중: " + pos.toShortString() + " (다음 턴에 다시 시도)");
        }

        // Auto-select correct tool type for this block (ported from GatherController.requiredToolForState)
        autoEquipToolForBlock(companion, companion.getWorld().getBlockState(pos));

        // Use progressive mining via GatherController (CRITICAL 1)
        GatherController gatherController = companion.getCompanionBrain().getGatherController();
        if (gatherController.isProgressiveMining()) {
            return new ToolResult("", "break_block", true, "채굴 진행 중: " + pos.toShortString() + " (다음 턴에 완료 확인)");
        }

        // Calculate if block can be broken instantly (delta >= 1.0)
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            BlockState state = serverWorld.getBlockState(pos);
            float hardness = state.getHardness(serverWorld, pos);
            boolean isInstant = hardness == 0.0F || (hardness > 0.0F && computeMiningDelta(companion, state, serverWorld, pos) >= 1.0F);
            if (isInstant) {
                // Instant break for very soft blocks - collect drops into inventory
                companion.swingHand(Hand.MAIN_HAND);
                List<ItemStack> drops = net.minecraft.block.Block.getDroppedStacks(state, serverWorld, pos, serverWorld.getBlockEntity(pos), companion, companion.getMainHandStack());
                boolean broken = serverWorld.breakBlock(pos, false, companion);
                if (broken) {
                    for (ItemStack drop : drops) {
                        companion.getInventoryController().add(drop);
                    }
                    // Tool durability (CRITICAL 2)
                    ItemStack tool = companion.getMainHandStack();
                    if (!tool.isEmpty() && tool.isDamageable()) {
                        tool.damage(1, companion, EquipmentSlot.MAINHAND);
                    }
                    return new ToolResult("", "break_block", true, "블록 채굴 완료: " + pos.toShortString());
                }
                return new ToolResult("", "break_block", false, "채굴 실패: " + pos.toShortString());
            } else {
                // Start progressive mining - GatherController will handle tick-by-tick
                gatherController.startProgressiveMiningFromAgent(companion, pos);
                return new ToolResult("", "break_block", true, "채굴 시작: " + pos.toShortString() + " (다음 턴에 완료 확인)");
            }
        }

        return new ToolResult("", "break_block", false, "채굴 실패: " + pos.toShortString());
    }

    /**
     * Auto-selects the correct tool type for the target block.
     * Ported from GatherController.requiredToolForState() and DigController logic.
     * Only switches if the current held tool is NOT suitable.
     */
    private static void autoEquipToolForBlock(CompanionEntity companion, BlockState state) {
        if (companion.getInventoryController() == null || state == null || state.isAir()) {
            return;
        }
        String requiredTool = inferRequiredTool(state);
        if (requiredTool.isEmpty()) {
            return;
        }
        // Check if current main hand already has the right tool type
        ItemStack currentTool = companion.getMainHandStack();
        if (!currentTool.isEmpty()) {
            String currentId = net.minecraft.registry.Registries.ITEM.getId(currentTool.getItem()).getPath();
            if (currentId.contains(requiredTool)) {
                return; // Already equipped correct type
            }
        }
        // Try to equip from inventory
        if (companion.getInventoryController().countMatchingTarget(requiredTool) > 0) {
            companion.getInventoryController().extractEquipment(requiredTool).ifPresent(equipped -> {
                companion.equipStack(EquipmentSlot.MAINHAND, equipped.stack());
            });
        }
    }

    /**
     * Determines the required tool type for a given block state.
     * Ported from GatherController.requiredToolForState().
     */
    private static String inferRequiredTool(BlockState state) {
        if (state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.PLANKS) || state.isIn(BlockTags.WOODEN_FENCES)) {
            return "axe";
        }
        if (state.isIn(BlockTags.PICKAXE_MINEABLE)) {
            return "pickaxe";
        }
        if (state.isIn(BlockTags.SHOVEL_MINEABLE)) {
            return "shovel";
        }
        if (state.isIn(BlockTags.HOE_MINEABLE)) {
            return "hoe";
        }
        if (state.isIn(BlockTags.AXE_MINEABLE)) {
            return "axe";
        }
        return "";
    }
}
