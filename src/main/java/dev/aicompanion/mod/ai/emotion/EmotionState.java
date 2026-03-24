package dev.aicompanion.mod.ai.emotion;

import java.util.Locale;

public enum EmotionState {
    CALM(0, 0),
    ALERT(200, 6),
    EXCITED(1200, 5),
    TIRED(2400, 2),
    AFRAID(600, 7),
    HAPPY(1800, 3),
    SAD(1200, 4),
    BORED(0, 1);

    private final int durationTicks;
    private final int priority;

    EmotionState(int durationTicks, int priority) {
        this.durationTicks = durationTicks;
        this.priority = priority;
    }

    public int getDurationTicks() {
        return this.durationTicks;
    }

    public int getPriority() {
        return this.priority;
    }

    public int priority() {
        return this.priority;
    }

    public String getStatusCode() {
        return "emotion:state=" + name().toLowerCase(Locale.ROOT);
    }
}
