package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class FarmingTaskControllerPhase44Test {
    @Test
    void foodPredictionAndAutoFarmThresholdsHold() {
        assertEquals(2.0D, FarmingTaskController.predictDaysRemaining(12, 6.0D));
        assertEquals("food:supply_low:days=0", FarmingTaskController.foodSupplyStatusCode(3, 6.0D));
        assertTrue(FarmingTaskController.shouldAutoStartFarming(12, 6.0D, false));
        assertFalse(FarmingTaskController.shouldAutoStartFarming(24, 6.0D, false));
        assertFalse(FarmingTaskController.shouldAutoStartFarming(12, 6.0D, true));
    }

    @Test
    void foodDiversityEmergencyAndRestockStatusesStayStable() {
        Map<String, Integer> variedFood = Map.of("bread", 10, "carrot", 4, "cooked_beef", 3);

        assertEquals(1.0D, FarmingTaskController.analyzeFoodDiversity(variedFood));
        assertEquals("bread", FarmingTaskController.mostNeededFood(Map.of("carrot", 8, "potato", 7)));
        assertTrue(FarmingTaskController.isEmergencyFoodState(1));
        assertEquals("food:emergency:action=hunt", FarmingTaskController.determineEmergencyFoodAction(false, true));
        assertTrue(FarmingTaskController.needsFoodRestocking(5));
        assertEquals(15, FarmingTaskController.foodRestockAmount(5));
        assertEquals("food:restock_needed:amount=15", FarmingTaskController.foodRestockStatusCode(15));
    }

    @Test
    void planningStatusPrioritizesEmergencyThenSupplyThenVariety() {
        assertEquals(
            "food:emergency:action=harvest",
            FarmingTaskController.foodPlanningStatus(Map.of("bread", 1), 6.0D, true, false, false)
        );
        assertEquals(
            "food:supply_low:days=0",
            FarmingTaskController.foodPlanningStatus(Map.of("bread", 3), 6.0D, false, false, false)
        );
        assertEquals(
            "food:diversity:needed=wheat",
            FarmingTaskController.foodPlanningStatus(Map.of("bread", 20, "carrot", 0, "potato", 0), 6.0D, false, false, true)
        );
    }
}
