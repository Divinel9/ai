package dev.aicompanion.mod.voice;

import java.util.ArrayList;
import java.util.List;

public final class VoiceCountdownMode {
    public CountdownPlan create(int from) {
        int start = Math.max(1, from);
        List<String> lines = new ArrayList<>();
        for (int i = start; i >= 1; i--) {
            lines.add("countdown:" + i);
        }
        return new CountdownPlan(List.copyOf(lines), start);
    }

    public record CountdownPlan(List<String> lines, int from) {
    }
}
