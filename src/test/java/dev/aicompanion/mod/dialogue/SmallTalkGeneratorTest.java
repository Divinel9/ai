package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class SmallTalkGeneratorTest {
    @Test
    void createsContextualSmallTalkSnippet() {
        SmallTalkGenerator generator = new SmallTalkGenerator();

        SmallTalkGenerator.DialogueSnippet snippet = generator.generateContextualSmallTalk(1000L, true, false, 6000L, "plains", SocialStyle.PLAYFUL);

        assertTrue(snippet.statusCode().startsWith("dialogue:smalltalk:topic="));
    }
}
