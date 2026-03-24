package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ResponseMetadataBuilderTest {
    @Test
    void testMetadataBuild() {
        ResponseMetadataBuilder.ResponseMetadata metadata = new ResponseMetadataBuilder().build(new DialogueContext(null, null, "안녕"));
        assertEquals(1, metadata.version());
        assertEquals(2, metadata.messageLength());
        assertTrue(metadata.emotionCode().startsWith("emotion:state="));
    }
}
