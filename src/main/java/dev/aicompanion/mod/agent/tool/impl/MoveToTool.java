package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.ai.PathfindingEngine;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/**
 * [CODEX TASK] 지정한 좌표로 이동합니다.
 * 파라미터: x(int), y(int), z(int), speed(number, optional, 기본값 1.0)
 *
 * 구현 방법:
 *   companion.getNavigation().startMovingTo(x, y, z, speed) 를 호출합니다.
 *   이동이 시작됐으면 "이동 시작: x,y,z" 를 반환합니다.
 *   도달 여부는 다음 tick에서 확인합니다 (지금 당장 완료되지 않아도 됨).
 */
public final class MoveToTool {
    static final double ARRIVAL_DISTANCE = 2.0D;
    static final long MOVE_TIMEOUT_TICKS = 60L;
    static final long REPATH_INTERVAL_TICKS = 20L;
    private static final Map<java.util.UUID, MoveSession> ACTIVE_MOVES = new HashMap<>();

    private MoveToTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "move_to",
            "지정한 블록 좌표로 이동합니다. 이동이 시작되면 즉시 결과를 반환합니다.",
            List.of(
                ToolParam.required("x", "integer", "목표 X 좌표"),
                ToolParam.required("y", "integer", "목표 Y 좌표"),
                ToolParam.required("z", "integer", "목표 Z 좌표"),
                ToolParam.optional("speed", "number", "이동 속도 (기본값 1.0, 최대 2.0)")
            ),
            MoveToTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        int x = params.get("x").getAsInt();
        int y = params.get("y").getAsInt();
        int z = params.get("z").getAsInt();
        double speed = params.has("speed") ? params.get("speed").getAsDouble() : 1.0D;
        speed = Math.min(2.0D, Math.max(0.5D, speed));
        BlockPos target = new BlockPos(x, y, z);
        long currentTick = companion.getWorld().getTime();
        java.util.UUID key = companion.getUuid();
        MoveSession existing = ACTIVE_MOVES.get(key);

        if (isArrived(companion, target)) {
            ACTIVE_MOVES.remove(key);
            companion.getNavigation().stop();
            return new ToolResult("", "move_to", true, "move_to:arrived:pos=" + pos(target) + ":distance=0");
        }

        if (existing != null && existing.target().equals(target)) {
            return tickExistingMove(companion, target, speed, currentTick, existing);
        }

        boolean started = companion.getCompanionBrain().getPathfindingEngine().start(
            companion,
            new PathfindingEngine.NavigationRequest(target, speed, true, true, true, player != null, "move_to")
        );
        if (!started) {
            ACTIVE_MOVES.remove(key);
            return new ToolResult("", "move_to", false, "move_to:unreachable:pos=" + pos(target));
        }
        double distance = Math.sqrt(companion.getBlockPos().getSquaredDistance(target));
        ACTIVE_MOVES.put(key, new MoveSession(target.toImmutable(), speed, currentTick, currentTick, currentTick, distance));
        return new ToolResult(
            "",
            "move_to",
            true,
            "move_to:started:pos=" + pos(target) + ":distance=" + (int) Math.round(distance)
        );
    }

    static ToolResult tickExistingMove(
        CompanionEntity companion,
        BlockPos target,
        double speed,
        long currentTick,
        MoveSession session
    ) {
        java.util.UUID key = companion.getUuid();
        double distance = Math.sqrt(companion.getBlockPos().getSquaredDistance(target));
        if (distance <= ARRIVAL_DISTANCE) {
            ACTIVE_MOVES.remove(key);
            companion.getNavigation().stop();
            return new ToolResult("", "move_to", true, "move_to:arrived:pos=" + pos(target) + ":distance=" + (int) Math.round(distance));
        }
        if (currentTick - session.startTick() >= MOVE_TIMEOUT_TICKS) {
            ACTIVE_MOVES.remove(key);
            companion.getNavigation().stop();
            return new ToolResult("", "move_to", false, "move_to:timeout:pos=" + pos(target) + ":elapsed=" + (currentTick - session.startTick()));
        }

        long lastProgressTick = session.lastProgressTick();
        double lastDistance = session.lastDistance();
        if (distance + 0.25D < lastDistance) {
            lastProgressTick = currentTick;
            lastDistance = distance;
        }

        long lastRepathTick = session.lastRepathTick();
        if ((companion.getNavigation().isIdle() || currentTick - lastProgressTick >= REPATH_INTERVAL_TICKS)
            && currentTick - lastRepathTick >= REPATH_INTERVAL_TICKS) {
            boolean repathed = companion.getCompanionBrain().getPathfindingEngine().start(
                companion,
                new PathfindingEngine.NavigationRequest(target, speed, true, true, true, false, "move_to_repath")
            );
            if (!repathed) {
                ACTIVE_MOVES.remove(key);
                return new ToolResult("", "move_to", false, "move_to:blocked:pos=" + pos(target));
            }
            lastRepathTick = currentTick;
        }

        ACTIVE_MOVES.put(key, new MoveSession(target.toImmutable(), speed, session.startTick(), lastProgressTick, lastRepathTick, lastDistance));
        return new ToolResult(
            "",
            "move_to",
            true,
            "move_to:progress:pos=" + pos(target)
                + ":distance=" + (int) Math.round(distance)
                + ":elapsed=" + (currentTick - session.startTick())
        );
    }

    private static boolean isArrived(CompanionEntity companion, BlockPos target) {
        return Math.sqrt(companion.getBlockPos().getSquaredDistance(target)) <= ARRIVAL_DISTANCE;
    }

    private static String pos(BlockPos target) {
        return target.getX() + "," + target.getY() + "," + target.getZ();
    }

    record MoveSession(
        BlockPos target,
        double speed,
        long startTick,
        long lastProgressTick,
        long lastRepathTick,
        double lastDistance
    ) {
    }
}
