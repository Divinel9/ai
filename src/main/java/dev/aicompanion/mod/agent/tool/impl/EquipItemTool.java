package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.List;
import java.util.Optional;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 동료 인벤토리에서 장비를 찾아 동료에게 장착합니다.
 */
public final class EquipItemTool {

    private EquipItemTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "equip_item",
            "동료 인벤토리에서 해당 아이템을 찾아 장착합니다.",
            List.of(
                ToolParam.required("item_id", "string", "장착할 아이템 ID (예: minecraft:iron_pickaxe)")
            ),
            EquipItemTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String itemId = params.get("item_id").getAsString();

        // Extract the path portion for matching (e.g., "minecraft:iron_pickaxe" -> "iron_pickaxe")
        String targetName = itemId.contains(":") ? itemId.substring(itemId.indexOf(':') + 1) : itemId;

        InventoryController inv = companion.getInventoryController();
        Optional<InventoryController.EquippedItem> equipped = inv.extractEquipment(targetName);
        if (equipped.isEmpty()) {
            return new ToolResult("", "equip_item", false, "동료 인벤토리에 해당 장비 없음: " + itemId);
        }

        InventoryController.EquippedItem item = equipped.get();
        companion.equipStack(item.slot(), item.stack());
        return new ToolResult("", "equip_item", true, "장비 장착 완료: " + itemId);
    }
}
