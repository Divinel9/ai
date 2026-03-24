package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class NicknameGeneratorTest {
    @Test
    void shortensEnglishNameToThreeLetters() {
        assertEquals("Ste", NicknameGenerator.generateNickname("Steve"));
    }

    @Test
    void shortensKoreanNameToTwoLettersPlusSuffix() {
        assertEquals("김철아", NicknameGenerator.generateNickname("김철수"));
    }

    @Test
    void usesNicknameOnlyAboveFamiliarityThreshold() {
        RelationshipState low = stateWithFamiliarity(50);
        RelationshipState high = stateWithFamiliarity(70);

        assertFalse(NicknameGenerator.shouldUseNickname(low));
        assertTrue(NicknameGenerator.shouldUseNickname(high));
    }

    private RelationshipState stateWithFamiliarity(int familiarity) {
        RelationshipState state = new RelationshipState();
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("Trust", 10);
        nbt.putInt("Familiarity", familiarity);
        nbt.putInt("Cooperation", 5);
        state.readNbt(nbt);
        return state;
    }
}
