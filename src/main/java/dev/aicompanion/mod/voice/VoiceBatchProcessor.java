package dev.aicompanion.mod.voice;

import java.util.ArrayList;
import java.util.List;

public final class VoiceBatchProcessor {
    private final VoiceContextualSpeed voiceContextualSpeed = new VoiceContextualSpeed();

    public BatchPlan batch(List<String> lines, TtsPriorityContext context, int batchSize) {
        if (lines == null || lines.isEmpty()) {
            return new BatchPlan(List.of(), 0.0D, false);
        }
        int resolvedBatchSize = Math.max(1, batchSize);
        List<String> batches = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int count = 0;
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            if (count >= resolvedBatchSize) {
                batches.add(current.toString());
                current.setLength(0);
                count = 0;
            }
            if (!current.isEmpty()) {
                current.append(' ');
            }
            current.append(line.trim());
            count++;
        }
        if (!current.isEmpty()) {
            batches.add(current.toString());
        }
        int longest = batches.stream().mapToInt(String::length).max().orElse(0);
        VoiceContextualSpeed.SpeedPlan speedPlan = this.voiceContextualSpeed.resolve(context, longest, false, context == TtsPriorityContext.CASUAL);
        return new BatchPlan(List.copyOf(batches), speedPlan.speed(), speedPlan.lowLatencyPreferred());
    }

    public record BatchPlan(List<String> batches, double speed, boolean lowLatencyPreferred) {
    }
}
