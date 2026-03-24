package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class RandomThoughtGenerator {
    private static final List<String> THOUGHTS = List.of(
        "thought:paths",
        "thought:weather",
        "thought:crafting",
        "thought:adventure"
    );

    public ThoughtLine generate(long tick) {
        String message = THOUGHTS.get(Math.floorMod((int) tick, THOUGHTS.size()));
        return new ThoughtLine(message, "idle");
    }

    public record ThoughtLine(String message, String mood) {
    }
}
