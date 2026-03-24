package dev.aicompanion.mod.dialogue;

public final class IntentResolver {
    private final UrgencyParser urgencyParser = new UrgencyParser();
    private final SentimentParser sentimentParser = new SentimentParser();
    private final CompoundCommandParserFacade compoundFacade = new CompoundCommandParserFacade();

    public ResolvedIntent resolveIntent(String input) {
        String normalized = input == null ? "" : input.trim();
        UrgencyParser.Priority priority = this.urgencyParser.parseUrgency(normalized);
        float speedMultiplier = this.urgencyParser.parseSlowDown(normalized);
        if (priority == UrgencyParser.Priority.HIGH) {
            speedMultiplier = 1.0F;
        }
        String task = this.compoundFacade.primaryTask(normalized);
        boolean impliedFood = RegistryLexicon.matchesImpliedFood(normalized);
        boolean joke = RegistryLexicon.matchesJokeKill(normalized) && RegistryLexicon.matchesJokeLaugh(normalized);
        double confidenceDelta = this.sentimentParser.parsePraise(normalized) - this.sentimentParser.parseCriticism(normalized);
        return new ResolvedIntent(task, priority, speedMultiplier, impliedFood, joke, confidenceDelta);
    }

    private static final class CompoundCommandParserFacade {
        String primaryTask(String input) {
            return CompoundCommandParser.parseCompound(input).stream().findFirst().orElse(input == null ? "" : input);
        }
    }

    public record ResolvedIntent(
        String task,
        UrgencyParser.Priority priority,
        float speedMultiplier,
        boolean impliedSuggestion,
        boolean joke,
        double confidenceDelta
    ) {
    }
}
