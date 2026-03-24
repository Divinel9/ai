package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class QuantityParserTest {
    @Test void testQuantityWords() {
        QuantityParser parser = new QuantityParser();
        assertEquals(5, parser.parseQuantity("조금"));
        assertEquals(32, parser.parseQuantity("많이"));
        assertEquals(Integer.MAX_VALUE, parser.parseQuantity("전부"));
    }

    @Test void testHalfRatio() {
        assertEquals(32, new QuantityParser().parseRatio("반", 64));
    }

    @Test
    void testRelativeQuantityParsing() {
        QuantityParser parser = new QuantityParser();
        assertEquals(QuantityParser.QUANTITY_MORE, parser.parseRelativeQuantity("좀 더"));
        assertEquals(QuantityParser.QUANTITY_LESS, parser.parseRelativeQuantity("덜"));
    }

    @Test
    void testRelativeToAbsoluteConversion() {
        assertEquals(5, new QuantityParser().resolveToAbsolute(QuantityParser.QUANTITY_MORE, 10, "coal"));
    }
}
