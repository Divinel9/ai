package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalDefenseFormationTest {
    @Test
    void testFormDefensivePosition() {
        AnimalDefenseFormation formation = new AnimalDefenseFormation();

        List<BlockPos> plan = formation.formDefensivePosition(List.of(new BlockPos(8, 64, 8)), new BlockPos(4, 64, 4));

        assertEquals(List.of(new BlockPos(9, 64, 9)), plan);
    }
}
