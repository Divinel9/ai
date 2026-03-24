package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;

/**
 * [CODEX TASK] 가장 가까운 지정 타입 엔티티를 공격합니다.
 * 파라미터: entity_type(string), radius(integer, 기본값 8)
 *
 * 구현 방법:
 *   companion.setTarget(target) 으로 공격 대상 설정
 *   CombatController.java 참고
 */
public final class AttackTool {

    private AttackTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "attack",
            "가장 가까운 지정 종류의 엔티티를 공격합니다.",
            List.of(
                ToolParam.required("entity_type", "string", "공격할 엔티티 종류 (예: zombie, skeleton, creeper)"),
                ToolParam.optional("radius", "integer", "탐색 반경 (기본값 8)")
            ),
            AttackTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String entityType = params.get("entity_type").getAsString().toLowerCase();
        int radius = params.has("radius") ? Math.min(20, params.get("radius").getAsInt()) : 8;

        Box searchBox = Box.of(companion.getPos(), radius * 2.0D, radius * 2.0D, radius * 2.0D);
        List<LivingEntity> targets = companion.getWorld().getEntitiesByClass(
            LivingEntity.class,
            searchBox,
            entity -> entity != companion
                && entity.isAlive()
                && matchesEntityType(Registries.ENTITY_TYPE.getId(entity.getType()).getPath(), entityType)
        );

        if (targets.isEmpty()) {
            return new ToolResult("", "attack", false, "범위 내 " + entityType + " 없음");
        }

        LivingEntity target = targets.stream()
            .min(Comparator.comparingDouble(entity -> entity.squaredDistanceTo(companion)))
            .orElseThrow();

        companion.setTarget(target);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        companion.getBehaviorSettings().setRequestedCombatTarget(entityType);
        companion.getNavigation().startMovingTo(target, 1.3D);

        // If already within melee range, attack immediately
        if (companion.distanceTo(target) <= 3.5D && companion.getWorld() instanceof ServerWorld serverWorld) {
            companion.swingHand(Hand.MAIN_HAND);
            companion.tryAttack(serverWorld, target);
        }

        return new ToolResult(
            "",
            "attack",
            true,
            entityType + " 공격 시작 (위치: " + target.getBlockPos().toShortString() + ")"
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
