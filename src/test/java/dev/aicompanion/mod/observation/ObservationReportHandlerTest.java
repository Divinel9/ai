package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class ObservationReportHandlerTest {
    @Test
    void formatsInventorySummaryIntoReadableReport() {
        assertEquals(
            "도구: 없음 / 자원: coal 12, torch 8 / 음식: 없음 / 빈 슬롯 34",
            ObservationReportHandler.formatInventoryReport("8xtorch, 12xcoal")
        );
    }

    @Test
    void parsesInventorySummaryIntoCounts() {
        assertEquals(Map.of("torch", 8, "coal", 12), ObservationReportHandler.parseInventorySummary("8xtorch, 12xcoal"));
    }

    @Test
    void reportTimeWeatherMentionsDayForDaylightTicks() {
        assertTrue(ObservationReportHandler.describeTimeWeather(6000L, false, false).contains("낮"));
    }

    @Test
    void reportTimeWeatherMentionsNightForNightTicks() {
        assertTrue(ObservationReportHandler.describeTimeWeather(18000L, false, false).contains("밤"));
    }

    @Test
    void countEntitiesReturnsZeroForEmptyEntityList() {
        assertEquals(0, ObservationReportHandler.countMatchingEntityIds(List.of(), "zombie"));
    }

    @Test
    void reportsAutonomousThreatOnlyAfterInterval() {
        assertTrue(ObservationReportHandler.shouldSendAutonomousHostileReport(1200L, 2));
        assertTrue(ObservationReportHandler.formatAutonomousHostileReport(3).contains("3마리"));
    }

    @Test
    void reportsImmediateLowHealthAlert() {
        assertTrue(ObservationReportHandler.shouldReportLowHealth(5.0D, 20.0D));
        assertEquals("체력이 낮아요", ObservationReportHandler.formatLowHealthAlert());
    }

    @Test
    void reportsInventoryPressureAlertWhenNearlyFull() {
        assertTrue(ObservationReportHandler.isInventoryNearlyFull(33, 36));
        assertEquals("인벤토리가 거의 찼어요", ObservationReportHandler.formatInventoryPressureAlert());
    }

    @Test
    void buildsStructuredScanAreaStatus() {
        assertEquals(
            "observation:scan_area:filter=hostile:count=3:top=zombie",
            ObservationReportHandler.buildScanAreaStatus(List.of("zombie", "skeleton", "zombie", "cow"), "hostile")
        );
    }

    @Test
    void buildsStructuredInventoryReportStatus() {
        assertEquals(
            "observation:inventory_report:free=33:tools=1:resources=1:food=1:top=coal",
            ObservationReportHandler.buildInventoryReportStatus("3xbread, 1xiron_pickaxe, 12xcoal")
        );
    }

    @Test
    void buildsStructuredTimeWeatherStatus() {
        assertEquals("observation:time_weather:phase=night:weather=thunder", ObservationReportHandler.buildTimeWeatherStatus(18000L, true, true));
    }

    @Test
    void buildsStructuredInspectTargetStatuses() {
        assertEquals(
            "observation:inspect_target:type=entity:id=zombie:health=12.0:max_health=20.0",
            ObservationReportHandler.buildInspectTargetEntityStatus("zombie", 12.0F, 20.0F)
        );
        assertEquals(
            "observation:inspect_target:type=block:id=stone",
            ObservationReportHandler.buildInspectTargetBlockStatus("stone")
        );
        assertEquals(
            "observation:inspect_target:type=none",
            ObservationReportHandler.buildInspectTargetNoneStatus()
        );
    }

    @Test
    void autonomousObservationSilentBeforeInterval() {
        // tick 1199: shouldSendAutonomousHostileReport should be false
        boolean shouldReport = ObservationReportHandler.shouldSendAutonomousHostileReport(1199L, 3);
        assertTrue(!shouldReport, "tick 1199 should not trigger hostile report (need >= 1200)");
    }

    @Test
    void autonomousObservationReportsHostileAtInterval() {
        // tick 1200 + hostile count > 0 should trigger report
        boolean shouldReport = ObservationReportHandler.shouldSendAutonomousHostileReport(1200L, 2);
        assertTrue(shouldReport, "tick 1200 with hostile entities should trigger report");
        String report = ObservationReportHandler.formatAutonomousHostileReport(2);
        assertTrue(report.contains("2마리"), "report should contain hostile count");
    }

    @Test
    void autonomousObservationSilentAtIntervalWhenNoHostiles() {
        // tick 1200 but 0 hostiles should produce no report
        boolean shouldReport = ObservationReportHandler.shouldSendAutonomousHostileReport(1200L, 0);
        assertTrue(!shouldReport, "tick 1200 with 0 hostiles should not trigger report");
    }

    @Test
    void idleHelpOnlyStartsAfterIntervalWhenSafe() {
        assertTrue(ObservationReportHandler.shouldAttemptIdleHelp(1200L, 0));
        assertTrue(ObservationReportHandler.shouldAttemptIdleHelp(1600L, 0));
        assertTrue(!ObservationReportHandler.shouldAttemptIdleHelp(1199L, 0));
        assertTrue(!ObservationReportHandler.shouldAttemptIdleHelp(1200L, 2));
    }

    @Test
    void idleHelpPickupCompletesOnlyWithinReach() {
        assertTrue(ObservationReportHandler.shouldCompleteIdleItemPickup(4.0D));
        assertTrue(!ObservationReportHandler.shouldCompleteIdleItemPickup(4.01D));
    }

    @Test
    void idleHelpHarvestCompletesOnlyWithinCropReach() {
        assertTrue(ObservationReportHandler.shouldCompleteIdleCropHarvest(6.25D));
        assertTrue(!ObservationReportHandler.shouldCompleteIdleCropHarvest(6.26D));
    }

    @Test
    void formatsEntityCountsBySpecificTypeWhenScanningHostiles() {
        assertEquals(
            "[주의] 적: 좀비 2마리, 스켈레톤 1마리",
            ObservationReportHandler.formatEntityCountReport(List.of("zombie", "skeleton", "zombie", "cow"), "hostile")
        );
    }

    @Test
    void groupsInventoryIntoToolResourceFoodCategories() {
        assertEquals(
            "도구: iron pickaxe 1, iron sword 1 / 자원: coal 12 / 음식: bread 3",
            ObservationReportHandler.formatCategorizedInventoryReport(Map.of(
                "iron pickaxe", 1,
                "iron sword", 1,
                "coal", 12,
                "bread", 3
            ))
        );
    }

    @Test
    void usesFriendlyEntityNamesForReports() {
        assertEquals("좀비", ObservationReportHandler.displayEntityName("zombie"));
        assertEquals("석탄 광석", ObservationReportHandler.displayBlockName("coal_ore"));
    }

    @Test
    void formatsStandardizedLogsAndRateLimitsPerSubsystem() {
        ObservationReportHandler handler = new ObservationReportHandler();
        assertEquals(
            "[AI-COMPANION][OBSERVATION][WARN] detector failed",
            handler.formatLogMessage("observation", "warn", "detector failed")
        );
        for (int index = 0; index < 60; index++) {
            assertTrue(handler.recordLog("observation", "info", "message-" + index, 100L).isPresent());
        }
        assertTrue(handler.recordLog("observation", "info", "message-over", 100L).isEmpty());
    }
}
