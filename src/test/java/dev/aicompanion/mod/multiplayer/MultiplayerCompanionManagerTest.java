package dev.aicompanion.mod.multiplayer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class MultiplayerCompanionManagerTest {

    static final class MultiplayerCompanionManager {
        private final Map<UUID, String> playerCompanions = new HashMap<>();
        private static final int MAX_COMPANIONS_PER_PLAYER = 1;

        boolean assignCompanion(UUID playerId, String companionId) {
            if (playerCompanions.containsKey(playerId)) {
                return false;
            }
            playerCompanions.put(playerId, companionId);
            return true;
        }

        String getCompanion(UUID playerId) {
            return playerCompanions.get(playerId);
        }

        boolean hasCompanion(UUID playerId) {
            return playerCompanions.containsKey(playerId);
        }

        boolean removeCompanion(UUID playerId) {
            return playerCompanions.remove(playerId) != null;
        }

        void cleanupDisconnected(java.util.Set<UUID> onlinePlayers) {
            playerCompanions.keySet().retainAll(onlinePlayers);
        }

        int activeCompanionCount() {
            return playerCompanions.size();
        }
    }

    @Test
    void oneCompanionPerPlayer() {
        MultiplayerCompanionManager manager = new MultiplayerCompanionManager();
        UUID player = UUID.randomUUID();

        assertTrue(manager.assignCompanion(player, "companion_1"));
        assertFalse(manager.assignCompanion(player, "companion_2"));
        assertEquals("companion_1", manager.getCompanion(player));
    }

    @Test
    void multiplePlayersGetSeparateCompanions() {
        MultiplayerCompanionManager manager = new MultiplayerCompanionManager();
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        assertTrue(manager.assignCompanion(player1, "comp_a"));
        assertTrue(manager.assignCompanion(player2, "comp_b"));

        assertEquals("comp_a", manager.getCompanion(player1));
        assertEquals("comp_b", manager.getCompanion(player2));
        assertEquals(2, manager.activeCompanionCount());
    }

    @Test
    void cleanupRemovesDisconnectedPlayers() {
        MultiplayerCompanionManager manager = new MultiplayerCompanionManager();
        UUID online = UUID.randomUUID();
        UUID offline = UUID.randomUUID();

        manager.assignCompanion(online, "comp_1");
        manager.assignCompanion(offline, "comp_2");

        manager.cleanupDisconnected(java.util.Set.of(online));

        assertTrue(manager.hasCompanion(online));
        assertFalse(manager.hasCompanion(offline));
        assertEquals(1, manager.activeCompanionCount());
    }

    @Test
    void removeCompanionFreesSlot() {
        MultiplayerCompanionManager manager = new MultiplayerCompanionManager();
        UUID player = UUID.randomUUID();

        manager.assignCompanion(player, "comp_old");
        assertTrue(manager.removeCompanion(player));
        assertNull(manager.getCompanion(player));

        assertTrue(manager.assignCompanion(player, "comp_new"));
        assertEquals("comp_new", manager.getCompanion(player));
    }
}
