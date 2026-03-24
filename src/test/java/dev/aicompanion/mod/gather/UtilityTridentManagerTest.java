package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityTridentManagerTest {
    @Test
    void testEvaluateTrident() {
        UtilityTridentManager manager = new UtilityTridentManager();
        assertEquals("utility:trident:durability=200:max=250:enchant=loyalty", manager.evaluateTrident(200, List.of("loyalty", "impaling")));
    }
}
