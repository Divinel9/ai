package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalPenExpanderTest {
    @Test
    void testPlanGrazingExpansion() {
        AnimalPenExpander expander = new AnimalPenExpander();

        AnimalPenExpander.ExpansionPlan plan = expander.planGrazingExpansion(new BlockPos(2, 64, 3), 3, null);

        assertEquals(18, plan.blocks());
    }
}
