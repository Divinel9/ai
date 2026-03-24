package dev.aicompanion.mod.task.quality;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskStatus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;

public final class EdgeCaseDetector {
    public static final int EDGE_CASE_CHECK_COUNT = 12;
    private static final int CHUNK_EDGE_MARGIN = 1;
    private static final int CHUNK_SIZE = 16;

    public List<String> detectEdgeCases(CompanionTask task, CompanionEntity companion, ServerWorld world) {
        List<String> edgeCases = new ArrayList<>();
        if (task == null) {
            edgeCases.add("quality:edge_case:missing_task");
            return List.copyOf(edgeCases);
        }
        if (companion == null) {
            edgeCases.add("quality:edge_case:missing_companion");
        }
        if (world == null) {
            edgeCases.add("quality:edge_case:missing_world");
        }
        if (task.status() == TaskStatus.BLOCKED && task.reason().isBlank()) {
            edgeCases.add("quality:edge_case:blocked_without_reason");
        }
        if (task.goal().isBlank()) {
            edgeCases.add("quality:edge_case:empty_goal");
        }
        JsonObject params = task.params();
        if (isNearChunkBorder(params)) {
            edgeCases.add("quality:edge_case:border_chunk");
        }
        if (params.has("radius") && params.get("radius").getAsInt() <= 0) {
            edgeCases.add("quality:edge_case:invalid_radius");
        }
        if (params.has("required_resource") && params.get("required_resource").getAsInt() < 0) {
            edgeCases.add("quality:edge_case:negative_resource_requirement");
        }
        return edgeCases.size() > EDGE_CASE_CHECK_COUNT
            ? List.copyOf(edgeCases.subList(0, EDGE_CASE_CHECK_COUNT))
            : List.copyOf(edgeCases);
    }

    private static boolean isNearChunkBorder(JsonObject params) {
        if (!params.has("x") || !params.has("z")) {
            return false;
        }
        int localX = Math.floorMod(params.get("x").getAsInt(), CHUNK_SIZE);
        int localZ = Math.floorMod(params.get("z").getAsInt(), CHUNK_SIZE);
        return localX <= CHUNK_EDGE_MARGIN
            || localX >= CHUNK_SIZE - 1 - CHUNK_EDGE_MARGIN
            || localZ <= CHUNK_EDGE_MARGIN
            || localZ >= CHUNK_SIZE - 1 - CHUNK_EDGE_MARGIN;
    }
}
