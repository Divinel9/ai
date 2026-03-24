package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class SurvivalPhase48Test {
    @Test
    void foodEquipmentAndNightRoutineHelpersRemainStable() {
        FoodSelfSufficiency sufficiency = new FoodSelfSufficiency();
        EquipmentManager equipmentManager = new EquipmentManager();
        NightRoutine nightRoutine = new NightRoutine();

        assertEquals(2, sufficiency.evaluateSupply(10, 5));
        assertEquals("critical", sufficiency.getSupplyStatus(1));
        assertTrue(sufficiency.needsEmergencyGathering(0));
        assertEquals(EquipmentManager.EquipmentStatus.REPLACE, equipmentManager.checkEquipment(5, 100));
        assertEquals(EquipmentManager.EquipmentStatus.REPAIR, equipmentManager.checkEquipment(25, 100));
        assertTrue(nightRoutine.shouldReturnHome(12500L));
        assertEquals("sleep", nightRoutine.getCurrentAction(13500L));
    }

    @Test
    void emergencyKitAndSelfSufficiencyReportSummariesWorkTogether() {
        EmergencyKit kit = new EmergencyKit();
        SelfSufficiencyReport reportBuilder = new SelfSufficiencyReport();
        SurvivalReport report = reportBuilder.generateReport(80, 60, 70);

        assertTrue(kit.checkKit(Map.of("food", 5, "torch", 10, "pickaxe", 1, "sword", 1, "golden_apple", 1)).isEmpty());
        assertEquals(List.of("torch"), kit.checkKit(Map.of("food", 5, "torch", 3, "pickaxe", 1, "sword", 1, "golden_apple", 1)));
        assertFalse(kit.isKitComplete(Map.of("food", 5, "torch", 3, "pickaxe", 1, "sword", 1, "golden_apple", 1)));
        assertEquals("survival:kit:missing=torch", kit.emitKitCode(List.of("torch")));
        assertEquals(71, report.overallScore());
        assertEquals("survival:report:score=71:food=80:equip=60:resource=70", reportBuilder.toStatusCode(report));
    }

    @Test
    void recoveryEvacuationAndResourceCycleHelpersStayStable() {
        HealthRecoveryRoutine recoveryRoutine = new HealthRecoveryRoutine();
        AutoEvacuation autoEvacuation = new AutoEvacuation();
        ResourceCycleManager resourceCycleManager = new ResourceCycleManager();

        assertEquals(java.util.Optional.of("golden_apple"), recoveryRoutine.getRecoveryAction(0.2D, List.of("golden_apple")));
        assertEquals(java.util.Optional.of("bread"), recoveryRoutine.getRecoveryAction(0.5D, List.of("bread")));
        assertEquals("survival:recovery:action=bread", recoveryRoutine.recoveryStatusCode("bread"));

        assertTrue(autoEvacuation.shouldEvacuate(0.1D, 1, true));
        assertTrue(autoEvacuation.shouldEvacuate(0.8D, 6, false));
        assertFalse(autoEvacuation.shouldEvacuate(0.8D, 1, false));
        autoEvacuation.setHomeBase(net.minecraft.util.math.BlockPos.ORIGIN);
        assertEquals("survival:evacuation:target=home", autoEvacuation.emitEvacuationCode(autoEvacuation.getEvacuationTarget()));

        ResourceCycleManager.CycleBalance balance = resourceCycleManager.trackCycle("fuel", 1, 3);
        assertEquals("deficit", balance.status());
        assertFalse(resourceCycleManager.isSustainable(balance));
        assertEquals("economy:cycle:resource=fuel:balance=deficit", resourceCycleManager.emitCycleCode(balance));
    }
}
