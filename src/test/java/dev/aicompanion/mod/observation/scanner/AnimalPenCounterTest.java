package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalPenCounterTest {
    @Test
    void testSheepPenCounted() {
        var pens = AnimalPenCounter.countAnimalPens(Map.of("sheep", 4), Map.of("sheep", new BlockPos(4, 64, 4)));
        assertEquals(1, pens.size());
        assertEquals(4, pens.getFirst().animalCount());
    }
}
