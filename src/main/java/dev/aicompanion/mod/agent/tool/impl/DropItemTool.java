package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * 동료 인벤토리에서 아이템을 꺼내 바닥에 버립니다.
 */
public final class DropItemTool {

    private DropItemTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "drop_item",
            "동료 인벤토리에서 아이템을 바닥에 버립니다.",
            List.of(
                ToolParam.required("item_id", "string", "버릴 아이템 ID (예: minecraft:dirt)"),
                ToolParam.optional("count", "integer", "버릴 개수 (기본값 1, -1 이면 전부)")
            ),
            DropItemTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String itemId = params.get("item_id").getAsString();
        int count = params.has("count") ? params.get("count").getAsInt() : 1;
        int requestedAmount = count < 0 ? 0 : Math.max(1, count);

        // Extract the target name for InventoryController matching
        String targetName = itemId.contains(":") ? itemId.substring(itemId.indexOf(':') + 1) : itemId;

        InventoryController inv = companion.getInventoryController();
        List<ItemStack> extracted = inv.extractMatchingStacks(targetName, requestedAmount);

        int dropped = 0;
        for (ItemStack stack : extracted) {
            if (stack.isEmpty()) {
                continue;
            }
            if (companion.getWorld() instanceof ServerWorld serverWorld) {
                ItemEntity itemEntity = new ItemEntity(
                    serverWorld,
                    companion.getX(), companion.getY() + 0.5D, companion.getZ(),
                    stack
                );
                serverWorld.spawnEntity(itemEntity);
                dropped += stack.getCount();
            }
        }

        if (dropped == 0) {
            return new ToolResult("", "drop_item", false, "동료 인벤토리에 해당 아이템 없음: " + itemId);
        }
        return new ToolResult("", "drop_item", true, itemId + " " + dropped + "개 버림");
    }
}
