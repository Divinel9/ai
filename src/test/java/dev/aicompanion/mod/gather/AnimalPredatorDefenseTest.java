package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalPredatorDefenseTest {
    @Test
    void testActivateDefense() {
        AnimalPredatorDefense defense = new AnimalPredatorDefense();

        String status = defense.activateDefense("wolf", new BlockPos(2, 64, 2), new BlockPos(5, 64, 5));

        assertEquals("animal:predator_defense:type=wolf:mode=engage", status);
    }
}
