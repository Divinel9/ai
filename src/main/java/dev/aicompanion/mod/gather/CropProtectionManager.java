package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class CropProtectionManager {
    static final int TORCH_SPACING = 6;
    static final int FENCE_OFFSET = 1;

    List<String> planProtection(int fieldWidth, int fieldDepth) {
        if (fieldWidth <= 0 || fieldDepth <= 0) {
            return List.of();
        }
        List<String> steps = new ArrayList<>();
        steps.add("fence_ring");
        if (needsTorches(Math.max(fieldWidth, fieldDepth))) {
            steps.add("torch_ring");
        }
        return steps;
    }

    boolean needsTorches(int fieldSize) {
        return fieldSize >= TORCH_SPACING;
    }

    String emitCode(List<String> plan) {
        if (plan == null || plan.isEmpty()) {
            return "";
        }
        return "farm:protection:plan=" + String.join(",", plan).toLowerCase(Locale.ROOT);
    }
}
