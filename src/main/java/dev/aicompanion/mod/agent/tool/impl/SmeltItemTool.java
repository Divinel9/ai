package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/**
 * 동료 인벤토리의 재료와 연료를 사용하여 용광로에서 제련합니다.
 * 연료로 석탄, 숯, 석탄 블록, 판자류, 원목류 등을 인식합니다.
 */
public final class SmeltItemTool {
    private static final int SMELT_DURATION_TICKS = 200;
    private static final Map<UUID, PendingSmelt> PENDING_SMELTS = new ConcurrentHashMap<>();

    private static final List<Item> FUEL_ITEMS = List.of(
        Items.COAL,
        Items.CHARCOAL,
        Items.COAL_BLOCK,
        Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS, Items.JUNGLE_PLANKS,
        Items.ACACIA_PLANKS, Items.DARK_OAK_PLANKS, Items.MANGROVE_PLANKS, Items.CHERRY_PLANKS,
        Items.BAMBOO_PLANKS, Items.CRIMSON_PLANKS, Items.WARPED_PLANKS,
        Items.OAK_LOG, Items.SPRUCE_LOG, Items.BIRCH_LOG, Items.JUNGLE_LOG,
        Items.ACACIA_LOG, Items.DARK_OAK_LOG, Items.MANGROVE_LOG, Items.CHERRY_LOG,
        Items.STICK, Items.BAMBOO,
        Items.BLAZE_ROD, Items.DRIED_KELP_BLOCK, Items.LAVA_BUCKET
    );

    private SmeltItemTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "smelt_item",
            "가장 가까운 용광로에 아이템을 넣어 제련합니다. 연료(석탄, 숯, 판자 등)도 필요합니다.",
            List.of(
                ToolParam.required("item_id", "string", "제련할 아이템 ID (예: minecraft:raw_iron)"),
                ToolParam.optional("count", "integer", "제련할 개수 (기본값 1)")
            ),
            SmeltItemTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        ToolResult pendingResult = resolvePending(companion);
        if (pendingResult != null) {
            return pendingResult;
        }

        String itemId = params.get("item_id").getAsString();
        int count = params.has("count") ? Math.max(1, params.get("count").getAsInt()) : 1;

        Item inputItem;
        try {
            Identifier identifier = Identifier.of(itemId);
            if (!Registries.ITEM.containsId(identifier)) {
                return new ToolResult("", "smelt_item", false, "알 수 없는 아이템: " + itemId);
            }
            inputItem = Registries.ITEM.get(identifier);
        } catch (Exception e) {
            return new ToolResult("", "smelt_item", false, "알 수 없는 아이템: " + itemId);
        }

        BlockPos furnacePos = findNearestFurnace(companion, 16);
        if (furnacePos == null) {
            return new ToolResult("", "smelt_item", false, "주변에 용광로가 없음");
        }

        double distSq = companion.getBlockPos().getSquaredDistance(furnacePos);
        if (distSq > 20.25D) {
            companion.getNavigation().startMovingTo(
                furnacePos.getX() + 0.5D,
                furnacePos.getY(),
                furnacePos.getZ() + 0.5D,
                1.0D
            );
            return new ToolResult("", "smelt_item", true, "smelt:approach:pos=" + furnacePos.getX() + "," + furnacePos.getY() + "," + furnacePos.getZ());
        }

        BlockEntity blockEntity = companion.getWorld().getBlockEntity(furnacePos);
        if (!(blockEntity instanceof AbstractFurnaceBlockEntity furnace)) {
            return new ToolResult("", "smelt_item", false, "용광로 상태를 읽을 수 없음");
        }

        InventoryController inv = companion.getInventoryController();
        int availableInput = inv.getCount(inputItem);
        if (availableInput <= 0) {
            return new ToolResult("", "smelt_item", false, "제련할 아이템이 없음: " + itemId);
        }

        ItemStack currentInput = furnace.getStack(0);
        if (!currentInput.isEmpty() && !currentInput.isOf(inputItem)) {
            return new ToolResult("", "smelt_item", false, "용광로 입력 슬롯이 이미 사용 중");
        }

        int insertable = Math.min(count, availableInput);
        if (!currentInput.isEmpty()) {
            insertable = Math.min(insertable, currentInput.getMaxCount() - currentInput.getCount());
        }
        if (insertable <= 0) {
            return new ToolResult("", "smelt_item", false, "용광로 입력 슬롯이 가득 참");
        }

        // Check and consume fuel from companion inventory if furnace needs it
        boolean needsFuel = furnace.getStack(1).isEmpty();
        Item fuelItem = null;
        if (needsFuel) {
            fuelItem = findAvailableFuel(inv);
            if (fuelItem == null) {
                return new ToolResult("", "smelt_item", false, "연료 부족 (석탄, 숯, 판자 등 필요)");
            }
        }

        // Consume input from companion inventory
        if (!inv.consume(inputItem, insertable)) {
            return new ToolResult("", "smelt_item", false, "제련 재료 이동 실패");
        }

        // Consume fuel from companion inventory
        if (needsFuel) {
            if (!inv.consume(fuelItem, 1)) {
                // Return input items
                inv.add(new ItemStack(inputItem, insertable));
                return new ToolResult("", "smelt_item", false, "연료 이동 실패");
            }
        }

        // Place items in furnace
        ItemStack queuedInput = currentInput.isEmpty()
            ? new ItemStack(inputItem, insertable)
            : currentInput.copy();
        if (!currentInput.isEmpty()) {
            queuedInput.increment(insertable);
        }
        furnace.setStack(0, queuedInput);
        if (needsFuel && fuelItem != null) {
            furnace.setStack(1, new ItemStack(fuelItem, 1));
        }
        furnace.markDirty();
        Item resultItem = smeltResultFor(inputItem);
        if (resultItem == null) {
            return new ToolResult("", "smelt_item", true, "smelt:queued:item=" + itemId + ":count=" + insertable);
        }
        PENDING_SMELTS.put(companion.getUuid(), new PendingSmelt(
            inputItem,
            resultItem,
            insertable,
            furnacePos.toImmutable(),
            companion.getWorld().getTime(),
            companion.getWorld().getTime() + SMELT_DURATION_TICKS
        ));
        String startMessage = ResponseTemplateLoader.get("smelt_start", "smelt_start");
        return new ToolResult("", "smelt_item", true, startMessage + ":item=" + itemId + ":count=" + insertable);
    }

    private static Item findAvailableFuel(InventoryController inv) {
        for (Item fuel : FUEL_ITEMS) {
            if (inv.getCount(fuel) > 0) {
                return fuel;
            }
        }
        return null;
    }

    private static BlockPos findNearestFurnace(CompanionEntity companion, int radius) {
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
            center.add(-radius, -radius, -radius),
            center.add(radius, radius, radius)
        )) {
            BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
            if (!(blockEntity instanceof AbstractFurnaceBlockEntity)) {
                continue;
            }
            double distSq = center.getSquaredDistance(pos);
            if (distSq < bestDist) {
                bestDist = distSq;
                nearest = pos.toImmutable();
            }
        }
        return nearest;
    }

    private static ToolResult resolvePending(CompanionEntity companion) {
        PendingSmelt pending = PENDING_SMELTS.get(companion.getUuid());
        if (pending == null) {
            return null;
        }
        long currentTick = companion.getWorld().getTime();
        if (currentTick < pending.completeTick()) {
            long remaining = pending.completeTick() - currentTick;
            return new ToolResult("", "smelt_item", true, "smelt:in_progress:item=" + Registries.ITEM.getId(pending.input()).getPath() + ":remaining=" + remaining);
        }
        companion.getInventoryController().add(new ItemStack(pending.output(), pending.count()));
        PENDING_SMELTS.remove(companion.getUuid());
        String completeMessage = ResponseTemplateLoader.get("smelt_complete", "smelt_complete");
        return new ToolResult("", "smelt_item", true, completeMessage + ":item=" + Registries.ITEM.getId(pending.output()).getPath() + ":count=" + pending.count());
    }

    private static Item smeltResultFor(Item inputItem) {
        if (inputItem == Items.RAW_IRON) return Items.IRON_INGOT;
        if (inputItem == Items.RAW_GOLD) return Items.GOLD_INGOT;
        if (inputItem == Items.SAND || inputItem == Items.RED_SAND) return Items.GLASS;
        if (inputItem == Items.BEEF) return Items.COOKED_BEEF;
        if (inputItem == Items.PORKCHOP) return Items.COOKED_PORKCHOP;
        if (inputItem == Items.CHICKEN) return Items.COOKED_CHICKEN;
        if (inputItem == Items.MUTTON) return Items.COOKED_MUTTON;
        if (inputItem == Items.RABBIT) return Items.COOKED_RABBIT;
        return null;
    }

    private record PendingSmelt(Item input, Item output, int count, BlockPos furnacePos, long startTick, long completeTick) {
    }
}
