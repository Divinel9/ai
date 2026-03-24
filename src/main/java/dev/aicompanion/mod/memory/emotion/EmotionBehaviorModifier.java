package dev.aicompanion.mod.memory.emotion;

public final class EmotionBehaviorModifier {
    public EmotionBehaviorModifier() {}

    public static String modifyBehavior(String currentMood) {
        if (currentMood == null || currentMood.isBlank()) {
            return "memory:mood:neutral:behavior=steady";
        }
        return switch (currentMood) {
            case "joy", "trust" -> "memory:mood:" + currentMood + ":behavior=aggressive_gather";
            case "fear", "sadness" -> "memory:mood:" + currentMood + ":behavior=defensive_mode";
            default -> "memory:mood:" + currentMood + ":behavior=steady";
        };
    }

    public static String modifyBehavior(String emotion, String baseAction) {
        String normalizedEmotion = emotion == null ? "" : emotion.toLowerCase(java.util.Locale.ROOT);
        String normalizedAction = baseAction == null || baseAction.isBlank() ? "idle" : baseAction.toLowerCase(java.util.Locale.ROOT);
        return switch (normalizedEmotion) {
            case "sadness", "sad" -> normalizedAction + ":slow";
            case "joy", "happy" -> normalizedAction + ":fast";
            case "fear", "afraid" -> "avoid:" + normalizedAction;
            default -> normalizedAction + ":steady";
        };
    }

    public static double getMotivationMultiplier(String emotion) {
        String normalizedEmotion = emotion == null ? "" : emotion.toLowerCase(java.util.Locale.ROOT);
        return switch (normalizedEmotion) {
            case "joy", "trust" -> 1.2D;
            case "sadness", "sad" -> 0.8D;
            case "fear", "afraid" -> 0.6D;
            default -> 1.0D;
        };
    }

    public static boolean shouldOverrideAction(String emotion, String action) {
        String normalizedEmotion = emotion == null ? "" : emotion.toLowerCase(java.util.Locale.ROOT);
        String normalizedAction = action == null ? "" : action.toLowerCase(java.util.Locale.ROOT);
        return normalizedEmotion.contains("fear") && !normalizedAction.contains("flee");
    }
}
