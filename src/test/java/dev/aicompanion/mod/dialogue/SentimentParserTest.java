package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SentimentParserTest {
    @Test
    void testPraise() {
        assertEquals(0.1D, new SentimentParser().parsePraise("잘했어"), 1.0E-6D);
    }

    @Test
    void testCriticism() {
        assertEquals(0.15D, new SentimentParser().parseCriticism("못하네"), 1.0E-6D);
    }

    @Test
    void testGratitude() {
        assertEquals(1, new SentimentParser().parseGratitude("고마워"));
    }

    @Test
    void testApology() {
        assertTrue(new SentimentParser().parseApology("미안해"));
    }

    @Test
    void testSentimentParsing() {
        assertEquals(SentimentParser.Sentiment.COMPLAINT, new SentimentParser().parseSentiment("못하네"));
    }

    @Test
    void testReactionCodeGeneration() {
        assertEquals("reaction.grateful", new SentimentParser().getReactionCode(SentimentParser.Sentiment.PRAISE, 10.0D));
    }
}
