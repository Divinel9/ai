package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class FarmingPhase52Test {
    @Test
    void reserveDiversityAndForecastHelpersStayStable() {
        EmergencyFoodReserve reserve = new EmergencyFoodReserve();
        FoodDiversityManager diversityManager = new FoodDiversityManager();
        FoodConsumptionPredictor predictor = new FoodConsumptionPredictor();
        FoodSecurityReporter reporter = new FoodSecurityReporter();

        assertTrue(reserve.isLow(20));
        assertEquals(12, reserve.getDeficit(20));
        assertEquals("food:reserve_low:deficit=12", reserve.emitCode(12));

        assertEquals(3, diversityManager.countFoodTypes(List.of("bread", "steak", "apple")));
        assertTrue(diversityManager.isDiverse(List.of("bread", "steak", "apple")));
        assertFalse(diversityManager.isDiverse(List.of("bread")));

        assertEquals(3200L, predictor.predict(32, 0.01D));
        assertTrue(predictor.isUrgent(3000L));
        assertEquals("food:forecast:remaining_minutes=2", predictor.emitCode(3200L));

        assertEquals(FoodSecurityReporter.SecurityLevel.SAFE, reporter.assess(50, 3, 10000L));
        assertEquals(FoodSecurityReporter.SecurityLevel.CRITICAL, reporter.assess(10, 1, 3000L));
        assertEquals("food:security:level=critical:reserve=10:diversity=1", reporter.emitCode(FoodSecurityReporter.SecurityLevel.CRITICAL, 10, 1));
    }

    @Test
    void cookingAndSupplyChainHelpersStayStable() {
        AutoCookingController cookingController = new AutoCookingController();
        FoodSupplyChain supplyChain = new FoodSupplyChain();

        List<AutoCookingController.CookingRecipe> recipes = cookingController.planCooking(Map.of("wheat", 3, "raw_beef", 2));
        assertEquals(2, recipes.size());
        assertTrue(cookingController.canCook("bread", Map.of("wheat", 3)));
        assertEquals("food:cooking:input=wheat:output=bread:method=craft", cookingController.emitCode(recipes.getFirst()));

        FoodSupplyChain.SupplyChainReport seedsMissing = supplyChain.getChainStatus(0, 5, 4, 2);
        assertEquals("seeds", supplyChain.identifyBottleneck(seedsMissing));
        assertEquals("food:supply_chain:bottleneck=seeds", supplyChain.emitCode(seedsMissing));

        FoodSupplyChain.SupplyChainReport cookingMissing = supplyChain.getChainStatus(10, 5, 4, 0);
        assertEquals("cooking", supplyChain.identifyBottleneck(cookingMissing));
    }

    @Test
    void protectionReplantAndHarvestTimingHelpersStayStable() {
        CropProtectionManager protectionManager = new CropProtectionManager();
        AutoReplantController replantController = new AutoReplantController();
        HarvestTimingOptimizer timingOptimizer = new HarvestTimingOptimizer();

        assertEquals(List.of("fence_ring", "torch_ring"), protectionManager.planProtection(9, 9));
        assertTrue(protectionManager.needsTorches(9));
        assertEquals("farm:protection:plan=fence_ring,torch_ring", protectionManager.emitCode(protectionManager.planProtection(9, 9)));

        assertTrue(replantController.canReplant("wheat", Map.of("wheat_seeds", 10)));
        assertEquals("potato", replantController.getSeedForCrop("potato"));
        assertEquals("farm:replant:crop=wheat:count=1", replantController.emitCode("wheat", 1));

        assertTrue(timingOptimizer.isReady("wheat", 7));
        assertEquals(3, timingOptimizer.getMaxAge("beetroot"));
        assertEquals("farm:harvest_timing:crop=wheat:age=3/7:est_ticks=80", timingOptimizer.emitCode("wheat", 3, 80L));
    }
}
