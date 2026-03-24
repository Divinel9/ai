package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityGrindstoneEvaluatorTest {
    @Test
    void testEvaluateDisenchant() {
        UtilityGrindstoneEvaluator evaluator = new UtilityGrindstoneEvaluator();

        assertEquals("utility:grindstone:item=iron_sword:xp=11:action=disenchant", evaluator.evaluateDisenchant("iron_sword", List.of("sharpness", "knockback")));
    }
}
