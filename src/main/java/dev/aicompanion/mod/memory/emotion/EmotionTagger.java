package dev.aicompanion.mod.memory.emotion;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.Locale;
import java.util.Map;

public final class EmotionTagger {
    private static final Map<String, String> EMOTION_MAP = Map.of(
        "danger", "fear",
        "build_complete", "joy",
        "item_lost", "sadness",
        "shared", "trust"
    );

    private EmotionTagger() {
    }

    public static String tagEmotion(MemoryEvent event) {
        if (event == null) {
            return "neutral";
        }
        String summary = event.summary().toLowerCase(Locale.ROOT);
        if (event.type() == MemoryEventType.HAZARD || summary.contains("danger")) {
            return "fear";
        }
        if (summary.contains("build:complete") || summary.contains("celebrate")) {
            return "joy";
        }
        if (summary.contains("lost") || summary.contains("fail")) {
            return "sadness";
        }
        for (Map.Entry<String, String> entry : EMOTION_MAP.entrySet()) {
            if (summary.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return "neutral";
    }
}
