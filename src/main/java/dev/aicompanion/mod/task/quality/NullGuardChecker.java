package dev.aicompanion.mod.task.quality;

import java.util.ArrayList;
import java.util.List;

public final class NullGuardChecker {
    public static final int NULL_CHECK_MAX_DEPTH = 3;

    public List<String> checkNullRisks(Object... objects) {
        if (objects == null) {
            return List.of("quality:null_guard:null_array");
        }
        List<String> risks = new ArrayList<>();
        int depth = Math.min(objects.length, NULL_CHECK_MAX_DEPTH);
        for (int index = 0; index < depth; index++) {
            if (objects[index] == null) {
                risks.add("quality:null_guard:index=" + index);
            }
        }
        return List.copyOf(risks);
    }
}
