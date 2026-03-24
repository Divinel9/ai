package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalPenCapacityCalculatorTest {
    @Test
    void testCalculateCapacity() {
        AnimalPenCapacityCalculator calculator = new AnimalPenCapacityCalculator();

        AnimalPenCapacityCalculator.PenCapacity capacity = calculator.calculateCapacity(new BlockPos(0, 64, 0), new BlockPos(7, 64, 7));

        assertEquals(16, capacity.optimalCapacity());
        assertEquals(24, capacity.maxCapacity());
    }
}
