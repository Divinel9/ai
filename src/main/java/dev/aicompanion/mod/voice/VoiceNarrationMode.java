package dev.aicompanion.mod.voice;

public final class VoiceNarrationMode {
    public NarrationPlan apply(String text, boolean storyBeat) {
        String instruction = storyBeat ? "narrative_highlight" : "narrative_steady";
        String formatted = (text == null ? "" : text.trim()) + "|voice:instruction=" + instruction;
        return new NarrationPlan(formatted, instruction);
    }

    public record NarrationPlan(String text, String instruction) {
    }
}
