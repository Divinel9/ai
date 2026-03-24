package dev.aicompanion.mod.ai.personality;

public final class PersonalityDialogueFilter {
    public FilteredDialogue filter(String dialogueCode, PersonalityType type, SocialStyle style) {
        String base = dialogueCode == null || dialogueCode.isBlank() ? "dialogue:generic" : dialogueCode.trim();
        PersonalityType personality = type == null ? PersonalityType.CURIOUS : type;
        SocialStyle socialStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String tone = switch (personality) {
            case BRAVE -> "bold";
            case CAUTIOUS -> "careful";
            case CURIOUS -> "inquisitive";
            case LOYAL -> "steady";
        };
        String brevity = socialStyle == SocialStyle.QUIET ? "brief" : "full";
        return new FilteredDialogue(base + "|tone=" + tone + "|brevity=" + brevity, tone, brevity);
    }

    public record FilteredDialogue(String message, String tone, String brevity) {
    }
}
