package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/**
 * [CODEX TASK] 농지에 씨앗을 심습니다.
 * 파라미터: seed_id(string, 예: minecraft:wheat_seeds), x(int), z(int), radius(int)
 */
public final class PlantSeedTool {

    private PlantSeedTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "plant_seed",
            "농지(farmland) 위에 씨앗을 심습니다. 먼저 till_soil 로 농지를 만들어야 합니다.",
            List.of(
                ToolParam.required("seed_id", "string", "심을 씨앗 ID (예: minecraft:wheat_seeds, minecraft:carrot)"),
                ToolParam.required("x", "integer", "중심 X 좌표"),
                ToolParam.required("z", "integer", "중심 Z 좌표"),
                ToolParam.optional("radius", "integer", "심을 범위 반경 (기본값 3)")
            ),
            PlantSeedTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        if (player == null) {
            return new ToolResult("", "plant_seed", false, "플레이어 없음");
        }

        String seedId = params.get("seed_id").getAsString();
        int centerX = params.get("x").getAsInt();
        int centerZ = params.get("z").getAsInt();
        int radius = params.has("radius") ? Math.min(8, Math.max(0, params.get("radius").getAsInt())) : 3;
        int centerY = companion.getBlockPos().getY();

        Block cropBlock = cropBlockFor(seedId);
        if (cropBlock == null) {
            return new ToolResult("", "plant_seed", false, "지원하지 않는 씨앗: " + seedId);
        }

        Item seedItem;
        try {
            Identifier identifier = Identifier.of(seedId);
            if (!Registries.ITEM.containsId(identifier)) {
                return new ToolResult("", "plant_seed", false, "알 수 없는 씨앗 ID: " + seedId);
            }
            seedItem = Registries.ITEM.get(identifier);
        } catch (Exception e) {
            return new ToolResult("", "plant_seed", false, "알 수 없는 씨앗 ID: " + seedId);
        }

        int availableSeeds = countPlayerItem(player, seedItem);
        if (availableSeeds <= 0) {
            return new ToolResult("", "plant_seed", false, "씨앗이 없음: " + seedId);
        }

        int planted = 0;
        for (BlockPos pos : BlockPos.iterate(
            new BlockPos(centerX - radius, centerY - 1, centerZ - radius),
            new BlockPos(centerX + radius, centerY + 1, centerZ + radius)
        )) {
            if (planted >= availableSeeds) {
                break;
            }
            BlockState ground = companion.getWorld().getBlockState(pos);
            if (!ground.isOf(Blocks.FARMLAND) || !companion.getWorld().getBlockState(pos.up()).isAir()) {
                continue;
            }
            if (!removePlayerItems(player, seedItem, 1)) {
                break;
            }
            companion.getWorld().setBlockState(pos.up(), cropBlock.getDefaultState());
            planted++;
        }

        if (planted == 0) {
            return new ToolResult("", "plant_seed", false, "심을 수 있는 빈 농지가 없음");
        }
        boolean waterNearby = hasWaterNearby(companion, centerX, centerY, centerZ);
        String waterWarning = waterNearby ? "" : " | WARNING: no water within 4 blocks";
        return new ToolResult("", "plant_seed", true, "씨앗 심기 완료: " + planted + "칸" + waterWarning);
    }

    private static Block cropBlockFor(String seedId) {
        return switch (seedId) {
            case "minecraft:wheat_seeds" -> Blocks.WHEAT;
            case "minecraft:carrot" -> Blocks.CARROTS;
            case "minecraft:potato" -> Blocks.POTATOES;
            case "minecraft:beetroot_seeds" -> Blocks.BEETROOTS;
            case "minecraft:melon_seeds" -> Blocks.MELON_STEM;
            case "minecraft:pumpkin_seeds" -> Blocks.PUMPKIN_STEM;
            case "minecraft:torchflower_seeds" -> Blocks.TORCHFLOWER_CROP;
            case "minecraft:pitcher_pod" -> Blocks.PITCHER_CROP;
            default -> null;
        };
    }

    private static boolean hasWaterNearby(CompanionEntity companion, int cx, int cy, int cz) {
        for (BlockPos pos : BlockPos.iterate(
            new BlockPos(cx - 4, cy - 1, cz - 4),
            new BlockPos(cx + 4, cy + 1, cz + 4)
        )) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.WATER)) {
                return true;
            }
        }
        return false;
    }

    private static int countPlayerItem(ServerPlayerEntity player, Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            if (player.getInventory().getStack(slot).isOf(item)) {
                total += player.getInventory().getStack(slot).getCount();
            }
        }
        return total;
    }

    private static boolean removePlayerItems(ServerPlayerEntity player, Item item, int amount) {
        int remaining = amount;
        for (int slot = 0; slot < player.getInventory().size() && remaining > 0; slot++) {
            if (!player.getInventory().getStack(slot).isOf(item)) {
                continue;
            }
            int removed = Math.min(remaining, player.getInventory().getStack(slot).getCount());
            player.getInventory().removeStack(slot, removed);
            remaining -= removed;
        }
        player.getInventory().markDirty();
        return remaining == 0;
    }
}
