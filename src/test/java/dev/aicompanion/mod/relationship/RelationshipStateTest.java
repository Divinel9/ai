package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class RelationshipStateTest {
    @Test
    void testCooperationFromTask() {
        RelationshipState state = new RelationshipState();
        state.addCooperationFromTask("combat", true);
        assertTrue(state.cooperation() > 5);
    }

    @Test
    void testExtendedNbtSerialization() {
        RelationshipState state = new RelationshipState();
        state.incrementBetrayalCount();
        state.recordGiftPreference("bread", 3.0D);
        NbtCompound nbt = new NbtCompound();
        state.writeExtendedNbt(nbt);
        assertTrue(nbt.contains("betrayal_count"));
    }

    @Test
    void testExtendedNbtDeserialization() {
        RelationshipState state = new RelationshipState();
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("betrayal_count", 2);
        NbtCompound giftHistory = new NbtCompound();
        giftHistory.putDouble("bread", 3.0D);
        nbt.put("gift_history", giftHistory);
        state.readExtendedNbt(nbt);
        assertEquals(2, state.betrayalCount());
        assertEquals(3.0D, state.giftPreferences().get("bread"), 1.0E-9D);
    }

    @Test
    void testRelationshipTitle() {
        assertEquals("title.friend", new RelationshipState().getRelationshipTitle(60.0D));
    }

    @Test
    void testFullNbtSerialization() {
        RelationshipState state = new RelationshipState();
        NbtCompound nbt = new NbtCompound();
        state.writeFullRelationshipNbt(nbt);
        assertEquals(2, nbt.getInt("rel_version"));
    }
}
