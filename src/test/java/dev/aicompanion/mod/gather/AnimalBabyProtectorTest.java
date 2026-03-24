package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalBabyProtectorTest {
    @Test
    void testPrioritizeBabyProtection() {
        AnimalBabyProtector protector = new AnimalBabyProtector();

        List<String> priorities = protector.prioritizeBabyProtection(
            List.of("fox", "zombie", "cow", "wolf"),
            new BlockPos(0, 64, 0)
        );

        assertEquals("animal:baby_protection:threat=zombie", priorities.get(0));
        assertEquals(3, priorities.size());
    }
}
