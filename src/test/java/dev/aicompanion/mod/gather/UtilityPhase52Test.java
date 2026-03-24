package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class UtilityPhase52Test {
    @Test
    void nightKitAndSelfSufficiencyHelpersStayStable() {
        NightRoutineController nightController = new NightRoutineController();
        EmergencyKitPreparer kitPreparer = new EmergencyKitPreparer();
        SelfSufficiencyReporter reporter = new SelfSufficiencyReporter();

        assertEquals("sleep", nightController.planNightActivity(true, true, 0));
        assertEquals("indoor_work", nightController.planNightActivity(false, true, 0));
        assertEquals("guard", nightController.planNightActivity(true, true, 2));
        assertEquals("utility:night_plan:action=sleep", nightController.emitCode("sleep"));

        EmergencyKitPreparer.KitReport report = kitPreparer.prepareKit(Map.of("food", 4, "pickaxe", 1, "sword", 0, "torches", 8));
        assertFalse(report.missing().isEmpty());
        assertEquals("utility:kit:missing=food,tools,torches", kitPreparer.emitCode(report));

        SelfSufficiencyReporter.SelfSufficiencyReport sufficiency = reporter.generate(40, 3, 20);
        assertTrue(sufficiency.overall() > 0.0D);
        assertEquals("utility:self_sufficiency:food=80.0:tools=60.0:materials=40.0:overall=62.0", reporter.toStatusCode(sufficiency));
    }

    @Test
    void completeKitIsReportedAsReady() {
        EmergencyKitPreparer kitPreparer = new EmergencyKitPreparer();
        EmergencyKitPreparer.KitReport report = kitPreparer.prepareKit(Map.of("food", 8, "pickaxe", 1, "sword", 1, "torches", 16));

        assertTrue(report.missing().isEmpty());
        assertEquals("utility:kit:missing=none", kitPreparer.emitCode(report));
    }

    @Test
    void weatherAutoSleepAndInventoryHelpersStayStable() {
        WeatherResponseController weatherResponseController = new WeatherResponseController();
        AutoSleepController autoSleepController = new AutoSleepController();
        InventoryOrganizer inventoryOrganizer = new InventoryOrganizer();

        assertEquals("shelter", weatherResponseController.respond("thunder", true));
        assertEquals("continue", weatherResponseController.respond("rain", true));
        assertEquals("utility:weather:action=shelter:weather=thunder", weatherResponseController.emitCode("thunder", "shelter"));

        assertTrue(autoSleepController.shouldSleep(true, true, 0.7D));
        assertFalse(autoSleepController.shouldSleep(false, true, 0.7D));
        assertEquals("utility:auto_sleep:ready", autoSleepController.emitCode());

        assertEquals(InventoryOrganizer.ItemCategory.TOOL, inventoryOrganizer.categorize("iron_pickaxe"));
        assertEquals(java.util.List.of("glass_bottle", "rotten_flesh"), inventoryOrganizer.getJunkItems(java.util.List.of("glass_bottle", "bread", "rotten_flesh")));
        assertEquals("utility:inventory:junk=2", inventoryOrganizer.emitCode(2));
    }
}
