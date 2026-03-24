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
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/**
 * 상자(Chest/Barrel)에서 아이템을 꺼내 동료 인벤토리로 이동합니다.
 */
public final class TakeFromChestTool {

    private TakeFromChestTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "take_from_chest",
            "상자(chest/barrel)에서 아이템을 꺼내 동료 인벤토리로 가져옵니다.",
            List.of(
                ToolParam.required("item_id", "string", "가져올 아이템 ID (예: minecraft:diamond)"),
                ToolParam.optional("count", "integer", "가져올 개수 (-1 이면 전부, 기본값 -1)"),
                ToolParam.optional("chest_pos", "string", "특정 상자 좌표 'x,y,z' (없으면 가장 가까운 상자)")
            ),
            TakeFromChestTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String itemId = params.has("item_id") ? params.get("item_id").getAsString() : "";
        int count = params.has("count") ? params.get("count").getAsInt() : -1;

        Item targetItem;
        try {
            targetItem = Registries.ITEM.get(Identifier.of(itemId));
        } catch (Exception e) {
            return new ToolResult("", "take_from_chest", false, "알 수 없는 아이템 ID: " + itemId);
        }

        BlockPos chestPos = resolveChestPos(companion, params);
        if (chestPos == null) {
            return new ToolResult("", "take_from_chest", false, "주변에 상자(chest/barrel) 없음");
        }

        double distSq = companion.getBlockPos().getSquaredDistance(chestPos);
        if (distSq > 20.25) {
            companion.getNavigation().startMovingTo(
                chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5, 1.0);
            return new ToolResult("", "take_from_chest", true,
                "상자로 접근 중: " + chestPos.toShortString() + " (다음 턴에 다시 시도)");
        }

        BlockEntity blockEntity = companion.getWorld().getBlockEntity(chestPos);
        Inventory inventory = toInventory(blockEntity);
        if (inventory == null) {
            return new ToolResult("", "take_from_chest", false, "상자를 열 수 없음: " + chestPos.toShortString());
        }

        InventoryController inv = companion.getInventoryController();
        int remaining = count < 0 ? Integer.MAX_VALUE : count;
        int taken = 0;

        for (int i = 0; i < inventory.size() && remaining > 0; i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty() || stack.getItem() != targetItem) {
                continue;
            }
            int toTake = Math.min(stack.getCount(), remaining);
            inv.add(new ItemStack(stack.getItem(), toTake));
            stack.decrement(toTake);
            if (stack.isEmpty()) {
                inventory.setStack(i, ItemStack.EMPTY);
            }
            taken += toTake;
            if (remaining != Integer.MAX_VALUE) {
                remaining -= toTake;
            }
        }

        inventory.markDirty();

        if (taken == 0) {
            return new ToolResult("", "take_from_chest", false,
                "상자에 " + itemId + " 없음 (" + chestPos.toShortString() + ")");
        }
        return new ToolResult("", "take_from_chest", true,
            itemId + " " + taken + "개 가져옴 <- " + chestPos.toShortString());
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
                AiCompanionMod.LOGGER.debug("Failed to parse chest_pos parameter", exception);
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
            if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) {
                double d = center.getSquaredDistance(pos);
                if (d < bestDist) {
                    bestDist = d;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    private static Inventory toInventory(BlockEntity blockEntity) {
        if (blockEntity instanceof ChestBlockEntity chest) return chest;
        if (blockEntity instanceof BarrelBlockEntity barrel) return barrel;
        return null;
    }
}
