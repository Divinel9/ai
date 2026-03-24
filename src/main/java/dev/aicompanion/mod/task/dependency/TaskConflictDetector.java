package dev.aicompanion.mod.task.dependency;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class TaskConflictDetector {
    public static final int CONFLICT_DISTANCE_THRESHOLD = 5;

    public List<TaskConflict> detectConflicts(List<CompanionTask> tasks) {
        if (tasks == null || tasks.size() < 2) {
            return List.of();
        }
        List<TaskConflict> conflicts = new ArrayList<>();
        for (int i = 0; i < tasks.size(); i++) {
            for (int j = i + 1; j < tasks.size(); j++) {
                CompanionTask left = tasks.get(i);
                CompanionTask right = tasks.get(j);
                if (left == null || right == null) {
                    continue;
                }
                if (sameResource(left, right) || samePosition(left, right)) {
                    conflicts.add(new TaskConflict(left.id(), right.id(), conflictType(left, right)));
                }
            }
        }
        return List.copyOf(conflicts);
    }

    private static boolean sameResource(CompanionTask left, CompanionTask right) {
        String leftTarget = readTarget(left.params());
        String rightTarget = readTarget(right.params());
        return !leftTarget.isBlank() && leftTarget.equals(rightTarget);
    }

    private static boolean samePosition(CompanionTask left, CompanionTask right) {
        BlockPos leftPos = readPos(left.params());
        BlockPos rightPos = readPos(right.params());
        return leftPos != null && rightPos != null && leftPos.isWithinDistance(rightPos, CONFLICT_DISTANCE_THRESHOLD);
    }

    private static String conflictType(CompanionTask left, CompanionTask right) {
        return sameResource(left, right) ? "resource" : "position";
    }

    private static String readTarget(JsonObject params) {
        if (params == null || !params.has("target")) {
            return "";
        }
        return params.get("target").getAsString();
    }

    private static BlockPos readPos(JsonObject params) {
        if (params == null || !params.has("x") || !params.has("y") || !params.has("z")) {
            return null;
        }
        return new BlockPos(params.get("x").getAsInt(), params.get("y").getAsInt(), params.get("z").getAsInt());
    }

    public record TaskConflict(String leftTaskId, String rightTaskId, String type) {
        public TaskConflict {
            leftTaskId = leftTaskId == null || leftTaskId.isBlank() ? "left" : leftTaskId;
            rightTaskId = rightTaskId == null || rightTaskId.isBlank() ? "right" : rightTaskId;
            type = type == null || type.isBlank() ? "resource" : type;
        }
    }
}
