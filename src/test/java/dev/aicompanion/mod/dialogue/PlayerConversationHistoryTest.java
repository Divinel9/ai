package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PlayerConversationHistoryTest {
    @Test
    void keepsAtMostFiveTurnsPerPlayer() {
        PlayerConversationHistory history = new PlayerConversationHistory();
        UUID playerUuid = UUID.randomUUID();
        for (int i = 0; i < 5; i++) {
            history.addTurn(playerUuid, new PlayerConversationHistory.ConversationTurn("p" + i, "c" + i, i));
        }
        assertEquals(5, history.getHistory(playerUuid).size());
    }

    @Test
    void evictsOldestTurnOnSixthInsert() {
        PlayerConversationHistory history = new PlayerConversationHistory();
        UUID playerUuid = UUID.randomUUID();
        for (int i = 0; i < 6; i++) {
            history.addTurn(playerUuid, new PlayerConversationHistory.ConversationTurn("p" + i, "c" + i, i));
        }
        assertEquals(6, history.getHistory(playerUuid).size());
        assertEquals("p0", history.getHistory(playerUuid).get(0).playerMessage());
    }

    @Test
    void testNbtSerialization() {
        PlayerConversationHistory history = new PlayerConversationHistory();
        UUID playerUuid = UUID.randomUUID();
        history.addTurn(playerUuid, new PlayerConversationHistory.ConversationTurn("hello", "reply", 10L));

        NbtCompound nbt = new NbtCompound();
        history.saveToNbt(nbt);

        PlayerConversationHistory restored = new PlayerConversationHistory();
        restored.loadFromNbt(nbt);

        assertEquals(1, restored.getHistory(playerUuid).size());
    }

    @Test
    void testRecentMessageRetrieval() {
        PlayerConversationHistory history = new PlayerConversationHistory();
        UUID playerUuid = UUID.randomUUID();
        history.addTurn(playerUuid, new PlayerConversationHistory.ConversationTurn("a", "b", 1L));
        history.addTurn(playerUuid, new PlayerConversationHistory.ConversationTurn("c", "d", 2L));

        assertEquals(2, history.getRecentMessages(2).size());
        assertEquals(2, history.getConversationSummary().totalTurns());
    }

    @Test
    void testPatternAnalysis() {
        PlayerConversationHistory history = new PlayerConversationHistory();
        for (int playerIndex = 0; playerIndex < 4; playerIndex++) {
            UUID playerUuid = UUID.randomUUID();
            for (int i = 0; i < 5; i++) {
                history.addTurn(playerUuid, new PlayerConversationHistory.ConversationTurn("msg-" + playerIndex + "-" + i, "reply-" + i, i));
            }
        }

        assertTrue(history.analyzePlayerPatterns().enoughSamples());
    }
}
