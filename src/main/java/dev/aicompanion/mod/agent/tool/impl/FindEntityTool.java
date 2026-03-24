package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * [CODEX TASK] 주변에서 특정 엔티티를 탐색합니다.
 * 파라미터: entity_type(string, 예: "zombie", "cow", "player"), radius(integer, 기본값 16)
 *
 * 구현 방법:
 *   companion.getWorld().getEntitiesByClass(LivingEntity.class, box, predicate)
 *   entity.getType().getId().toString() 으로 타입 비교
 *   가장 가까운 엔티티 좌표와 타입 반환
 */
public final class FindEntityTool {

    private FindEntityTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "find_entity",
            "주변에서 특정 종류의 엔티티(몬스터, 동물, 플레이어 등)를 찾아 좌표를 반환합니다.",
            List.of(
                ToolParam.required("entity_type", "string", "찾을 엔티티 종류 (예: zombie, cow, sheep, player, villager)"),
                ToolParam.optional("radius", "integer", "탐색 반경 (기본값 16)")
            ),
            FindEntityTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String entityType = params.get("entity_type").getAsString().toLowerCase();
        int radius = params.has("radius") ? Math.min(32, params.get("radius").getAsInt()) : 16;

        Box searchBox = Box.of(companion.getPos(), radius * 2.0D, radius * 2.0D, radius * 2.0D);
        List<LivingEntity> found = companion.getWorld().getEntitiesByClass(
            LivingEntity.class,
            searchBox,
            entity -> entity != companion
                && entity.isAlive()
                && matchesEntityType(Registries.ENTITY_TYPE.getId(entity.getType()).getPath(), entityType)
        );

        if (found.isEmpty()) {
            return new ToolResult("", "find_entity", false, "범위 내 " + entityType + " 없음");
        }

        LivingEntity nearest = found.stream()
            .min(Comparator.comparingDouble(entity -> entity.squaredDistanceTo(companion)))
            .orElseThrow();
        BlockPos pos = nearest.getBlockPos();
        return new ToolResult(
            "",
            "find_entity",
            true,
            entityType + " 발견: " + pos.toShortString()
                + " (거리: " + (int) companion.distanceTo(nearest) + "블록)"
                + " | 총 " + found.size() + "마리"
        );
    }

    private static boolean matchesEntityType(String path, String query) {
        if (path.equals(query)) {
            return true;
        }
        if (path.startsWith(query + "_") || path.endsWith("_" + query)) {
            return true;
        }
        return false;
    }
}
