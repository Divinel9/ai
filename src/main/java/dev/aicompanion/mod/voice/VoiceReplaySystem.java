package dev.aicompanion.mod.voice;

import java.util.ArrayList;
import java.util.List;

public final class VoiceReplaySystem {
    public ReplayBundle replay(List<VoiceHistoryRecorder.SpokenFrame> history, int maxLines) {
        if (history == null || history.isEmpty() || maxLines <= 0) {
            return new ReplayBundle(List.of(), "", false);
        }
        int fromIndex = Math.max(0, history.size() - maxLines);
        List<VoiceHistoryRecorder.SpokenFrame> frames = List.copyOf(history.subList(fromIndex, history.size()));
        List<String> transcriptLines = new ArrayList<>();
        for (VoiceHistoryRecorder.SpokenFrame frame : frames) {
            transcriptLines.add(frame.speaker() + ":" + frame.text());
        }
        boolean truncated = fromIndex > 0;
        return new ReplayBundle(frames, String.join(" | ", transcriptLines), truncated);
    }

    public record ReplayBundle(List<VoiceHistoryRecorder.SpokenFrame> frames, String transcript, boolean truncated) {
    }
}
