package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.relationship.PlayerNameRegistry;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class PlayerMentionDetectorTest {
    @Test
    void detectsMentionedPlayerByRegisteredName() {
        PlayerNameRegistry registry = new PlayerNameRegistry();
        UUID playerUuid = UUID.randomUUID();
        registry.register(playerUuid, "Steve");

        assertEquals(1, PlayerMentionDetector.detectMentionedPlayers("Steve는 어디 있어?", registry).size());
    }

    @Test
    void extractsMentionedPlayerNames() {
        PlayerNameRegistry registry = new PlayerNameRegistry();
        UUID playerUuid = UUID.randomUUID();
        registry.register(playerUuid, "Alex");

        assertEquals("Alex", PlayerMentionDetector.extractMentionedNames("Alex한테 말해줘", registry).get(0));
    }

    @Test
    void returnsEmptyWhenNoKnownPlayerMentioned() {
        assertEquals(0, PlayerMentionDetector.detectMentionedPlayers("아무도 없어", new PlayerNameRegistry()).size());
    }
}
