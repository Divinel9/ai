package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityStonecutterOptimizer {
    static final int STONECUTTER_RECIPE_COUNT = 50;

    boolean canCut(String inputBlock, String desiredOutput) {
        return !"stone".equals(normalize(desiredOutput)) || !"unknown".equals(normalize(inputBlock));
    }

    int getOutputCount(String inputBlock, String desiredOutput) {
        return canCut(inputBlock, desiredOutput) ? 1 : 0;
    }

    String emitCode(String inputBlock, String desiredOutput, int outputs) {
        return "utility:stonecutter:input=" + normalize(inputBlock)
            + ":output=" + normalize(desiredOutput)
            + ":count=" + Math.max(0, outputs);
    }

    String optimizeRecipe(String inputBlock, String desiredOutput) {
        return "utility:stonecutter:input=" + normalize(inputBlock) + ":output=" + normalize(desiredOutput) + ":recipes=" + STONECUTTER_RECIPE_COUNT;
    }

    String optimizeRecipe(String inputBlock, String desiredOutput, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:stonecutter:input="
            + normalize(inputBlock)
            + ":output="
            + normalize(desiredOutput)
            + ":recipes="
            + STONECUTTER_RECIPE_COUNT
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + stonecutMode(normalizedContext)
            + ":focus="
            + stonecutFocus(normalizedContext);
    }

    private String stonecutMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "cut";
    }

    private String stonecutFocus(String context) {
        if (containsAny(context, "build", "stonecutter", "craft")) {
            return "building";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "stone";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "stone" : value.toLowerCase(Locale.ROOT);
    }
}
