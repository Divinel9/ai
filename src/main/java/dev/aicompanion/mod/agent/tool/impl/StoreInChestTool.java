package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.List;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * 동료 인벤토리에서 아이템을 꺼내 가장 가까운 상자에 저장합니다.
 */
public final class StoreInChestTool {

    private StoreInChestTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "store_in_chest",
            "동료 인벤토리의 아이템을 가장 가까운 상자(chest/barrel)에 저장합니다.",
            List.of(
                ToolParam.required("item_id", "string", "저장할 아이템 ID"),
                ToolParam.optional("count", "integer", "저장할 개수 (-1 이면 전부)"),
                ToolParam.optional("chest_pos", "string", "특정 상자 좌표 'x,y,z' (없으면 가장 가까운 상자)")
            ),
            StoreInChestTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String itemId = params.get("item_id").getAsString();
        int count = params.has("count") ? params.get("count").getAsInt() : -1;
        BlockPos chestPos = resolveChestPos(companion, params);
        if (chestPos == null) {
            return new ToolResult("", "store_in_chest", false, "주변에 상자(chest/barrel) 없음");
        }

        double distSq = companion.getBlockPos().getSquaredDistance(chestPos);
        if (distSq > 20.25D) {
            companion.getNavigation().startMovingTo(chestPos.getX() + 0.5D, chestPos.getY(), chestPos.getZ() + 0.5D, 1.0D);
            return new ToolResult("", "store_in_chest", true,
                "상자로 접근 중: " + chestPos.toShortString() + " (다음 턴에 다시 시도)");
        }

        Inventory inventory = toInventory(companion.getWorld().getBlockEntity(chestPos));
        if (inventory == null) {
            return new ToolResult("", "store_in_chest", false, "상자를 열 수 없음: " + chestPos.toShortString());
        }

        // Extract the target name for InventoryController matching
        String targetName = itemId.contains(":") ? itemId.substring(itemId.indexOf(':') + 1) : itemId;
        int requestedAmount = count < 0 ? 0 : Math.max(1, count);

        InventoryController inv = companion.getInventoryController();
        boolean stored = inv.storeMatchingInInventory(inventory, targetName, requestedAmount);

        if (!stored) {
            return new ToolResult("", "store_in_chest", false,
                "상자에 넣을 수 있는 " + itemId + " 없음 또는 상자가 가득 참");
        }
        return new ToolResult("", "store_in_chest", true,
            itemId + " 보관 완료 -> " + chestPos.toShortString());
    }

    private static BlockPos resolveChestPos(CompanionEntity companion, JsonObject params) {
        if (params.has("chest_pos")) {
            try {
                String[] parts = params.get("chest_pos").getAsString().split(",");
                int x = Integer.parseInt(parts[0].trim());
                int y = Integer.parseInt(parts[1].trim());
                int z = Integer.parseInt(parts[2].trim());
                return new BlockPos(x, y, z);
            } catch (Exception exception) {
                AiCompanionMod.LOGGER.debug("Failed to parse chest_pos parameter for store", exception);
            }
        }

        return companion.getPerceptionSnapshot().nearestContainerPos().orElseGet(() ->
            findNearestChestInRange(companion, 16)
        );
    }

    private static BlockPos findNearestChestInRange(CompanionEntity companion, int radius) {
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.iterate(
            center.add(-radius, -radius, -radius),
            center.add(radius, radius, radius)
        )) {
            BlockEntity be = companion.getWorld().getBlockEntity(pos);
            if (!(be instanceof ChestBlockEntity) && !(be instanceof BarrelBlockEntity)) {
                continue;
            }
            double distance = center.getSquaredDistance(pos);
            if (distance < bestDist) {
                bestDist = distance;
                best = pos.toImmutable();
            }
        }
        return best;
    }

    private static Inventory toInventory(BlockEntity blockEntity) {
        if (blockEntity instanceof ChestBlockEntity chest) {
            return chest;
        }
        if (blockEntity instanceof BarrelBlockEntity barrel) {
            return barrel;
        }
        return null;
    }
}
