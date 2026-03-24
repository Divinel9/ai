package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * [CODEX TASK] 주변에서 특정 블록을 탐색하고 좌표를 반환합니다.
 * 파라미터: block_id(string, 예: "minecraft:diamond_ore"), radius(integer, 기본값 16)
 *
 * 구현 방법:
 *   companion 위치를 중심으로 radius 범위 내 BlockPos 를 순회합니다.
 *   world.getBlockState(pos).getBlock() 으로 비교합니다.
 *   가장 가까운 블록을 찾으면 "블록 발견: x,y,z" 반환.
 *   없으면 "범위 내에 block_id 없음" 반환 (success=false).
 */
public final class FindBlockTool {
    static final int MAX_SEARCH_RADIUS = 16;
    static final long CACHE_DURATION_TICKS = 1L;
    private static final Map<String, CachedResult> RESULT_CACHE = new HashMap<>();

    private FindBlockTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "find_block",
            "주변에서 특정 블록을 찾아 좌표를 반환합니다. 예: 'minecraft:diamond_ore'",
            List.of(
                ToolParam.required("block_id", "string", "찾을 블록 ID (예: minecraft:oak_log, minecraft:diamond_ore)"),
                ToolParam.optional("radius", "integer", "탐색 반경 블록 수 (기본값 16, 최대 16)")
            ),
            FindBlockTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String blockId = params.get("block_id").getAsString();
        int radius = params.has("radius") ? Math.min(MAX_SEARCH_RADIUS, Math.max(1, params.get("radius").getAsInt())) : MAX_SEARCH_RADIUS;

        Block target;
        try {
            Identifier identifier = Identifier.of(blockId);
            if (!Registries.BLOCK.containsId(identifier)) {
                return new ToolResult("", "find_block", false, "find_block:unknown_block:id=" + blockId);
            }
            target = Registries.BLOCK.get(identifier);
        } catch (Exception e) {
            return new ToolResult("", "find_block", false, "find_block:unknown_block:id=" + blockId);
        }

        long currentTick = companion.getWorld().getTime();
        BlockPos center = companion.getBlockPos();
        String cacheKey = cacheKey(companion, blockId, radius, center);
        CachedResult cached = RESULT_CACHE.get(cacheKey);
        if (cached != null && currentTick - cached.tick() <= CACHE_DURATION_TICKS) {
            return new ToolResult("", "find_block", cached.success(), cached.output());
        }

        SearchResult result = findNearestBlock(companion.getWorld(), center, target, radius);
        ToolResult toolResult;
        if (result.foundPos() == null) {
            toolResult = new ToolResult("", "find_block", false, "find_block:not_found:id=" + blockId + ":radius=" + radius);
        } else {
            BlockPos found = result.foundPos();
            toolResult = new ToolResult(
                "",
                "find_block",
                true,
                "find_block:found:id=" + blockId
                    + ":pos=" + found.getX() + "," + found.getY() + "," + found.getZ()
                    + ":distance=" + (int) Math.round(Math.sqrt(result.bestDistance()))
                    + ":radius=" + radius
            );
        }
        RESULT_CACHE.put(cacheKey, new CachedResult(currentTick, toolResult.success(), toolResult.output()));
        pruneExpiredEntries(currentTick);
        return toolResult;
    }

    static SearchResult findNearestBlock(World world, BlockPos center, Block target, int radius) {
        BlockPos found = null;
        double bestDist = Double.MAX_VALUE;
        Set<Long> skippedChunks = new HashSet<>();
        Set<Long> loadedChunks = new HashSet<>();
        int minY = Math.max(world.getBottomY(), center.getY() - radius);
        int maxY = Math.min(world.getTopYInclusive(), center.getY() + radius);
        for (BlockPos pos : BlockPos.iterateOutwards(center, radius, radius, radius)) {
            if (pos.getY() < minY || pos.getY() > maxY) {
                continue;
            }
            long chunkKey = chunkKey(pos);
            if (skippedChunks.contains(chunkKey)) {
                continue;
            }
            if (!loadedChunks.contains(chunkKey)) {
                int chunkX = pos.getX() >> 4;
                int chunkZ = pos.getZ() >> 4;
                if (!world.isChunkLoaded(chunkX, chunkZ)) {
                    skippedChunks.add(chunkKey);
                    continue;
                }
                loadedChunks.add(chunkKey);
            }
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() != target) {
                continue;
            }
            double distance = center.getSquaredDistance(pos);
            if (distance < bestDist) {
                bestDist = distance;
                found = pos.toImmutable();
            }
        }
        return new SearchResult(found, bestDist);
    }

    private static String cacheKey(CompanionEntity companion, String blockId, int radius, BlockPos center) {
        return companion.getUuid() + "|" + blockId + "|" + radius + "|"
            + center.getX() + "," + center.getY() + "," + center.getZ();
    }

    private static long chunkKey(BlockPos pos) {
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        return (((long) chunkX) << 32) ^ (chunkZ & 0xffffffffL);
    }

    private static void pruneExpiredEntries(long currentTick) {
        RESULT_CACHE.entrySet().removeIf(entry -> currentTick - entry.getValue().tick() > CACHE_DURATION_TICKS);
    }

    record CachedResult(long tick, boolean success, String output) {
    }

    record SearchResult(BlockPos foundPos, double bestDistance) {
    }
}
