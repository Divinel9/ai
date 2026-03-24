package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import org.junit.jupiter.api.Test;

final class StoryTellerEngineTest {
    @Test
    void buildsStoryBeatFromEvents() {
        StoryTellerEngine engine = new StoryTellerEngine();
        StoryTellerEngine.StoryBeat beat = engine.buildStoryBeat(List.of("combat:wither"), 7000L, SocialStyle.FAITHFUL);
        assertTrue(beat.statusCode().startsWith("dialogue:story:focus="));
    }
}
