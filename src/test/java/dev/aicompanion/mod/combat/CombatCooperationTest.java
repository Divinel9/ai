package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.relationship.RelationshipState;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class CombatCooperationTest {
    @Test
    void zombieDefeatUsesBaseCooperationGain() {
        assertEquals(2.0F, CombatController.cooperationGainForTest("zombie"));
    }

    @Test
    void creeperDefeatUsesDoubleCooperationGain() {
        assertEquals(4.0F, CombatController.cooperationGainForTest("creeper"));
    }

    @Test
    void relationshipStateCapsCooperationAtHundred() {
        RelationshipState state = stateWithCooperation(99);
        state.addCooperation(4.0F);

        assertEquals(100, state.cooperation());
    }

    private static RelationshipState stateWithCooperation(int cooperation) {
        RelationshipState state = new RelationshipState();
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("Trust", 10);
        nbt.putInt("Familiarity", 5);
        nbt.putInt("Cooperation", cooperation);
        state.readNbt(nbt);
        return state;
    }
}
