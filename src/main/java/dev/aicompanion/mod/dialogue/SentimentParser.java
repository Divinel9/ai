package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class SentimentParser {
    static final double PRAISE_CONFIDENCE_BOOST = 0.1D;
    static final List<String> PRAISE_MARKERS = RegistryLexicon.getPraiseMarkers();
    static final double CRITICISM_CONFIDENCE_PENALTY = 0.15D;
    static final List<String> CRITICISM_MARKERS = RegistryLexicon.getCriticismMarkers();
    static final int GRATITUDE_COOP_BOOST = 1;
    static final List<String> GRATITUDE_MARKERS = RegistryLexicon.getGratitudeMarkers();
    static final List<String> APOLOGY_MARKERS = RegistryLexicon.getApologyMarkers();
    public static final double SENTIMENT_CONFIDENCE_MIN = 0.4D;
    public static final String REACTION_APOLOGIZE = "reaction.apologize";
    public static final String REACTION_GRATEFUL = "reaction.grateful";
    public static final String REACTION_HURT = "reaction.hurt";

    public double parsePraise(String input) {
        return contains(input, PRAISE_MARKERS) ? PRAISE_CONFIDENCE_BOOST : 0.0D;
    }

    public double parseCriticism(String input) {
        return contains(input, CRITICISM_MARKERS) ? CRITICISM_CONFIDENCE_PENALTY : 0.0D;
    }

    public int parseGratitude(String input) {
        return contains(input, GRATITUDE_MARKERS) ? GRATITUDE_COOP_BOOST : 0;
    }

    public boolean parseApology(String input) {
        return contains(input, APOLOGY_MARKERS);
    }

    public Sentiment parseSentiment(String playerMessage) {
        if (parseCriticism(playerMessage) > 0.0D) {
            return Sentiment.COMPLAINT;
        }
        if (parsePraise(playerMessage) > 0.0D || parseGratitude(playerMessage) > 0) {
            return Sentiment.PRAISE;
        }
        return Sentiment.NEUTRAL;
    }

    public String getReactionCode(Sentiment sentiment, double trustLevel) {
        Sentiment resolved = sentiment == null ? Sentiment.NEUTRAL : sentiment;
        return switch (resolved) {
            case COMPLAINT -> trustLevel >= 50.0D ? REACTION_APOLOGIZE : REACTION_HURT;
            case PRAISE -> REACTION_GRATEFUL;
            case NEUTRAL -> "";
        };
    }

    private boolean contains(String input, List<String> markers) {
        String normalized = input == null ? "" : input.trim();
        return markers.stream().anyMatch(normalized::contains);
    }

    public enum Sentiment {
        COMPLAINT,
        PRAISE,
        NEUTRAL
    }
}
