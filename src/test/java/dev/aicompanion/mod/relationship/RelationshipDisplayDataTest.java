package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class RelationshipDisplayDataTest {
    @Test
    void testDisplayDataBuild() {
        RelationshipState state = new RelationshipState();
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("Trust", 60);
        nbt.putInt("Familiarity", 5);
        nbt.putInt("Cooperation", 5);
        state.readNbt(nbt);
        RelationshipDisplayData.DisplayData data = new RelationshipDisplayData().buildDisplayData(state);
        assertTrue(data.levelCode().contains("friend"));
    }
}
