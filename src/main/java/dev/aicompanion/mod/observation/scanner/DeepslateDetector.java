package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;

public final class DeepslateDetector {
    public static final int DEEPSLATE_THRESHOLD = -41;
    private static final int TRANSITION_THRESHOLD = 8;

    public boolean isDeepslateLayer(int y) {
        return y <= DEEPSLATE_THRESHOLD;
    }

    public Optional<String> checkTransition(int prevY, int currentY) {
        return !isDeepslateLayer(prevY) && isDeepslateLayer(currentY)
            ? Optional.of("observation:deepslate_layer:y=" + currentY)
            : Optional.empty();
    }

    public String getLayerType(int y) {
        if (y <= DEEPSLATE_THRESHOLD) {
            return "deepslate";
        }
        if (y <= TRANSITION_THRESHOLD) {
            return "transition";
        }
        return "stone";
    }

    public boolean shouldSwitchTool(String currentTool, int y) {
        String safeTool = currentTool == null ? "" : currentTool.toLowerCase(java.util.Locale.ROOT);
        return isDeepslateLayer(y) && !safeTool.contains("diamond") && !safeTool.contains("netherite");
    }

    public double getMiningSpeedModifier(int y) {
        return isDeepslateLayer(y) ? 0.7D : 1.0D;
    }
}
