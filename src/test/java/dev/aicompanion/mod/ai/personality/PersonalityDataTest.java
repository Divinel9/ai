package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PersonalityDataTest {
    @Test void roundTrip() { PersonalityData d = new PersonalityData(PersonalityType.CURIOUS, 123L); NbtCompound n = new NbtCompound(); d.writeNbt(n); PersonalityData r = PersonalityData.readNbt(n); assertEquals(PersonalityType.CURIOUS, r.type()); assertEquals(123L, r.assignedTick()); }
    @Test void emptyDefaults() { PersonalityData r = PersonalityData.readNbt(new NbtCompound()); assertEquals(PersonalityType.BRAVE, r.type()); }
    @Test void invalidTypeDefaults() { NbtCompound n = new NbtCompound(); n.putString("personality_type","???"); assertEquals(PersonalityType.BRAVE, PersonalityData.readNbt(n).type()); }
    @Test void testNbtRoundTrip() {
        PersonalityData data = new PersonalityData(PersonalityType.LOYAL, 45L);
        NbtCompound nbt = new NbtCompound();
        data.writeNbt(nbt);
        assertEquals(PersonalityType.LOYAL, PersonalityData.readNbt(nbt).type());
    }
}
