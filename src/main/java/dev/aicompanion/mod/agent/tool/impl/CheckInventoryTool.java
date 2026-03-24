package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 동료의 인벤토리를 확인하고 목록을 반환합니다.
 */
public final class CheckInventoryTool {

    private CheckInventoryTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "check_inventory",
            "동료의 현재 인벤토리에 있는 아이템 목록을 확인합니다.",
            (companion, player, params) -> execute(companion, player, params)
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        InventoryController inv = companion.getInventoryController();
        String summary = companion.getCompanionInventory().getInventorySummary();

        if (inv.isEmpty()) {
            return new ToolResult("", "check_inventory", true, "인벤토리가 비어 있음");
        }
        return new ToolResult("", "check_inventory", true,
            summary + ":free=" + companion.getCompanionInventory().getEmptySlotCount());
    }
}
