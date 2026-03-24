package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalLureSystemTest {
    @Test
    void testLureAnimal() {
        AnimalLureSystem lureSystem = new AnimalLureSystem();

        AnimalLureSystem.LurePlan plan = lureSystem.lureAnimal("pig", new BlockPos(3, 64, 4));

        assertEquals("animal:lure:type=pig:food=carrot:target=3,64,4:radius=10", lureSystem.emitCode(plan));
    }
}
