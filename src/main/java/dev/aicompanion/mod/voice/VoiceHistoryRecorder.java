package dev.aicompanion.mod.voice;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class VoiceHistoryRecorder {
    private static final int HISTORY_LIMIT = 24;

    private final Deque<SpokenFrame> frames = new ArrayDeque<>();

    public SpokenFrame record(String speaker, String text, long tick, TtsPriorityContext context) {
        SpokenFrame frame = new SpokenFrame(
            speaker == null || speaker.isBlank() ? "companion" : speaker,
            text == null ? "" : text.trim(),
            tick,
            context == null ? TtsPriorityContext.NORMAL : context
        );
        this.frames.addLast(frame);
        while (this.frames.size() > HISTORY_LIMIT) {
            this.frames.removeFirst();
        }
        return frame;
    }

    public List<SpokenFrame> recent() {
        return List.copyOf(this.frames);
    }

    public record SpokenFrame(String speaker, String text, long tick, TtsPriorityContext context) {
    }
}
