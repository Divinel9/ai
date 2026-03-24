package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class SituationalGreeting {
    private final GreetingGenerator greetingGenerator = new GreetingGenerator();

    public GreetingLine greet(
        Situation situation,
        long worldTimeTicks,
        boolean safe,
        boolean carryingLoot,
        SocialStyle style
    ) {
        Situation resolvedSituation = situation == null ? Situation.GENERAL : situation;
        String message = switch (resolvedSituation) {
            case POST_COMBAT -> this.greetingGenerator.generateGreeting(
                worldTimeTicks,
                true,
                0L,
                safe ? EmotionState.CALM : EmotionState.ALERT,
                safe ? 0.4D : 0.8D,
                style,
                carryingLoot ? 75 : 55,
                carryingLoot,
                carryingLoot ? "ace" : ""
            );
            case EXPLORATION -> "greeting:exploration:" + (safe ? "steady" : "cautious");
            case BUILDING -> "greeting:building:" + (carryingLoot ? "progress" : "plan");
            case GENERAL -> this.greetingGenerator.generateGreeting(
                worldTimeTicks,
                false,
                0L,
                EmotionState.CALM,
                0.2D,
                style,
                40,
                false,
                ""
            );
        };
        boolean followUp = resolvedSituation != Situation.GENERAL;
        return new GreetingLine(message, resolvedSituation.name().toLowerCase(), followUp);
    }

    public enum Situation {
        POST_COMBAT,
        EXPLORATION,
        BUILDING,
        GENERAL
    }

    public record GreetingLine(String message, String context, boolean followUp) {
    }
}
