package dev.aicompanion.mod.ai.personality;

public final class PersonalityHumorStyle {
    public HumorProfile style(PersonalityType type, SocialStyle socialStyle) {
        PersonalityType resolvedType = type == null ? PersonalityType.CURIOUS : type;
        SocialStyle resolvedStyle = socialStyle == null ? SocialStyle.ADAPTIVE : socialStyle;
        String humor = switch (resolvedType) {
            case BRAVE -> "bold";
            case CAUTIOUS -> "dry";
            case CURIOUS -> "observational";
            case LOYAL -> "warm";
        };
        return new HumorProfile(humor, resolvedStyle.isTalkative());
    }

    public record HumorProfile(String style, boolean frequent) {
    }
}
