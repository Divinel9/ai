package dev.aicompanion.mod.task.learning;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class InstructionLearner {
    public static final int INSTRUCTION_HISTORY_SIZE = 50;
    public static final int REPEAT_DETECT_THRESHOLD = 3;
    public static final double ROUTINE_CONFIDENCE_MIN = 0.8D;
    public static final double INSTRUCTION_LEARNING_RATE = 0.08D;
    private final ArrayDeque<String> instructionHistory = new ArrayDeque<>();
    private final Map<String, Integer> routineCounts = new LinkedHashMap<>();

    public float learnFromInstruction(String skillName, String instructionType) {
        String routineKey = routineKey(skillName, instructionType);
        if (routineKey.isBlank()) {
            return (float) 0.0D;
        }
        rememberInstruction(routineKey);
        double multiplier = instructionType.equalsIgnoreCase("direct_teach") ? 1.25D : 1.0D;
        if (this.routineCounts.getOrDefault(routineKey, 0) >= REPEAT_DETECT_THRESHOLD) {
            multiplier += 0.2D;
        }
        return (float) Math.min(0.25D, INSTRUCTION_LEARNING_RATE * multiplier);
    }

    public boolean shouldSuggestRoutine(String skillName, String instructionType) {
        String routineKey = routineKey(skillName, instructionType);
        int count = this.routineCounts.getOrDefault(routineKey, 0);
        return count >= REPEAT_DETECT_THRESHOLD && routineConfidence(skillName, instructionType) >= ROUTINE_CONFIDENCE_MIN;
    }

    public double routineConfidence(String skillName, String instructionType) {
        String routineKey = routineKey(skillName, instructionType);
        if (routineKey.isBlank() || this.instructionHistory.isEmpty()) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, this.routineCounts.getOrDefault(routineKey, 0) / (double) this.instructionHistory.size()));
    }

    public String suggestRoutine() {
        return this.routineCounts.entrySet().stream()
            .filter(entry -> entry.getValue() >= REPEAT_DETECT_THRESHOLD)
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private void rememberInstruction(String routineKey) {
        this.instructionHistory.addLast(routineKey);
        this.routineCounts.merge(routineKey, 1, Integer::sum);
        while (this.instructionHistory.size() > INSTRUCTION_HISTORY_SIZE) {
            String removed = this.instructionHistory.removeFirst();
            this.routineCounts.computeIfPresent(removed, (ignored, count) -> count <= 1 ? null : count - 1);
        }
    }

    private String routineKey(String skillName, String instructionType) {
        String normalizedSkill = normalize(skillName);
        String normalizedInstruction = normalize(instructionType);
        if (normalizedSkill.isBlank() || normalizedInstruction.isBlank()) {
            return "";
        }
        return normalizedSkill + ":" + normalizedInstruction;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
