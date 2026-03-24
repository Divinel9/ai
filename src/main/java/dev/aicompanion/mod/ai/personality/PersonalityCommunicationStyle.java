package dev.aicompanion.mod.ai.personality;

public final class PersonalityCommunicationStyle {
    public CommunicationProfile style(PersonalityType type, SocialStyle socialStyle, boolean urgent) {
        PersonalityType resolvedType = type == null ? PersonalityType.LOYAL : type;
        SocialStyle resolvedStyle = socialStyle == null ? SocialStyle.ADAPTIVE : socialStyle;
        String tone = urgent
            ? "brief"
            : switch (resolvedType) {
                case BRAVE -> "direct";
                case CAUTIOUS -> "careful";
                case CURIOUS -> "inquisitive";
                case LOYAL -> "supportive";
            };
        return new CommunicationProfile(tone, resolvedStyle.dialogueFrequencyMultiplier());
    }

    public record CommunicationProfile(String tone, double frequencyMultiplier) {
    }
}
