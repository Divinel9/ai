package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

final class ResponseVariantTest {
    @Test void testSuccessVariants() { assertNotEquals(new ResponseVariant().getSuccessVariant(0), new ResponseVariant().getSuccessVariant(1)); }
    @Test void testFailureVariants() { assertNotEquals(new ResponseVariant().getFailureVariant(0), new ResponseVariant().getFailureVariant(1)); }
    @Test void testDangerVariants() { assertNotEquals(new ResponseVariant().getDangerVariant(0), new ResponseVariant().getDangerVariant(1)); }
    @Test void testDiscoveryVariants() { assertNotEquals(new ResponseVariant().getDiscoveryVariant(0), new ResponseVariant().getDiscoveryVariant(1)); }
    @Test void testPraiseResponses() { assertEquals("dialogue:praise_response:v1", new ResponseVariant().getPraiseResponse(0)); }
    @Test void testCriticismResponses() { assertEquals("dialogue:criticism_response:v1", new ResponseVariant().getCriticismResponse(0)); }
}
