package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilitySignManagerTest {
    @Test
    void testPlanSignContent() {
        UtilitySignManager manager = new UtilitySignManager();
        assertEquals("utility:sign_plan:pos=3,64,3:lines=2:first=base", manager.planSignContent(new BlockPos(3, 64, 3), List.of("base", "storage")));
    }
}
