package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class IntentPatternSocial {
    public List<IntentPatternEntry> patterns() {
        return List.of(
            new IntentPatternEntry("say hello", "social:greet", 0.95D),
            new IntentPatternEntry("tell me a joke", "social:joke", 0.92D),
            new IntentPatternEntry("what do you think", "social:opinion", 0.88D),
            new IntentPatternEntry("remember my name", "social:name_memory", 0.86D),
            new IntentPatternEntry("compliment me", "social:compliment", 0.90D),
            new IntentPatternEntry("apologize", "social:apology", 0.85D),
            new IntentPatternEntry("give advice", "social:advice", 0.91D),
            new IntentPatternEntry("tell a story", "social:story", 0.89D),
            new IntentPatternEntry("react to this weather", "social:weather_chat", 0.83D),
            new IntentPatternEntry("how are you feeling", "social:emotion_check", 0.84D),
            new IntentPatternEntry("call me something nice", "social:nickname", 0.82D),
            new IntentPatternEntry("what happened last time", "social:memory_reference", 0.81D),
            new IntentPatternEntry("celebrate with me", "social:celebrate", 0.87D),
            new IntentPatternEntry("comfort me", "social:comfort", 0.88D),
            new IntentPatternEntry("talk about the biome", "social:biome_chat", 0.79D),
            new IntentPatternEntry("what is the rumor", "social:rumor", 0.76D),
            new IntentPatternEntry("teach me something", "social:teaching", 0.86D),
            new IntentPatternEntry("debate with me", "social:debate", 0.80D),
            new IntentPatternEntry("give your thoughts", "social:thought", 0.78D),
            new IntentPatternEntry("check on me", "social:care", 0.85D)
        );
    }
}
