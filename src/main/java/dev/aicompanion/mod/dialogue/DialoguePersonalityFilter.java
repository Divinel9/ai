package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.PersonalityType;

public final class DialoguePersonalityFilter {
    public FilteredResponse filter(String response, PersonalityType type) {
        PersonalityType resolved = type == null ? PersonalityType.LOYAL : type;
        String prefix = switch (resolved) {
            case BRAVE -> "tone:bold|";
            case CAUTIOUS -> "tone:careful|";
            case CURIOUS -> "tone:curious|";
            case LOYAL -> "tone:supportive|";
        };
        return new FilteredResponse(prefix + (response == null ? "" : response.trim()), resolved);
    }

    public record FilteredResponse(String response, PersonalityType type) {
    }
}
