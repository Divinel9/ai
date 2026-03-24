package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class MultiPlayerRelationshipManagerTest {
    @Test
    void differentPlayersGetIndependentRelationshipStates() {
        MultiPlayerRelationshipManager manager = new MultiPlayerRelationshipManager();
        RelationshipState first = manager.getOrCreate(UUID.randomUUID());
        RelationshipState second = manager.getOrCreate(UUID.randomUUID());

        first.onCommandAccepted();

        assertEquals(6, first.familiarity());
        assertEquals(5, second.familiarity());
    }

    @Test
    void samePlayerReturnsSameInstance() {
        MultiPlayerRelationshipManager manager = new MultiPlayerRelationshipManager();
        UUID playerUuid = UUID.randomUUID();

        assertSame(manager.getOrCreate(playerUuid), manager.getOrCreate(playerUuid));
    }

    @Test
    void writeAndReadNbtRoundTripPreservesState() {
        MultiPlayerRelationshipManager manager = new MultiPlayerRelationshipManager();
        UUID playerUuid = UUID.randomUUID();
        manager.getOrCreate(playerUuid).onTeachModeEnabled();
        NbtCompound nbt = new NbtCompound();

        manager.writeNbt(nbt);

        MultiPlayerRelationshipManager restored = new MultiPlayerRelationshipManager();
        restored.readNbt(nbt);

        assertTrue(restored.get(playerUuid).isPresent());
        assertEquals(11, restored.get(playerUuid).orElseThrow().trust());
    }
}
