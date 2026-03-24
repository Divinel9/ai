package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;

/**
 * 근처에 떨어진 아이템을 주워서 동료 인벤토리에 추가합니다.
 */
public final class PickUpItemTool {
    private static final double PICKUP_RANGE = 2.0D;

    private PickUpItemTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "pick_up_item",
            "바닥에 떨어진 아이템을 줍습니다. item_id 를 지정하면 해당 아이템만 줍습니다.",
            List.of(
                ToolParam.optional("item_id", "string", "줍을 아이템 ID (예: minecraft:diamond). 없으면 가장 가까운 아이템"),
                ToolParam.optional("radius", "integer", "탐색 반경 (기본값 8)")
            ),
            PickUpItemTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String itemId = params.has("item_id") ? params.get("item_id").getAsString().trim() : "";
        int radius = params.has("radius") ? params.get("radius").getAsInt() : 8;
        radius = Math.max(1, radius);

        Box searchBox = companion.getBoundingBox().expand(radius);
        ItemEntity target = companion.getWorld().getEntitiesByClass(
                ItemEntity.class,
                searchBox,
                item -> item.isAlive()
                    && !item.getStack().isEmpty()
                    && (itemId.isBlank() || Registries.ITEM.getId(item.getStack().getItem()).toString().equals(itemId))
            ).stream()
            .min(Comparator.comparingDouble(item ->
                companion.squaredDistanceTo(item.getX(), item.getY(), item.getZ())
            ))
            .orElse(null);

        if (target == null) {
            return new ToolResult("", "pick_up_item", false,
                itemId.isBlank() ? "주변에 주울 아이템 없음" : "주변에 해당 아이템 없음: " + itemId);
        }

        if (companion.getCompanionInventory().isInventoryFull() || companion.getInventoryController().estimatedFreeCapacity() <= 0) {
            return new ToolResult("", "pick_up_item", false, "pick_up_item:inventory_full");
        }

        double distanceSq = companion.squaredDistanceTo(target.getX(), target.getY(), target.getZ());
        if (distanceSq > PICKUP_RANGE * PICKUP_RANGE) {
            companion.getNavigation().startMovingTo(target, 1.05D);
            return new ToolResult("", "pick_up_item", true, "아이템으로 접근 중: " + target.getStack().getName().getString());
        }

        ItemStack worldStack = target.getStack();
        String itemName = worldStack.getName().getString();
        int pickedUp = worldStack.getCount();

        companion.getInventoryController().add(worldStack.copy());
        target.discard();

        return new ToolResult("", "pick_up_item", true, "pick_up_item:collected=" + pickedUp + ":item=" + Registries.ITEM.getId(worldStack.getItem()).getPath() + ":name=" + itemName);
    }
}
