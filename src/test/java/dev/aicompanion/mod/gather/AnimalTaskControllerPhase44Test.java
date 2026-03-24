package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class AnimalTaskControllerPhase44Test {
    @Test
    void overcrowdingAndCullingThresholdsHold() {
        assertTrue(AnimalTaskController.checkOvercrowding(12).isPresent());
        assertFalse(AnimalTaskController.checkOvercrowding(8).isPresent());
        assertTrue(AnimalTaskController.shouldCull("cow", 8, 4));
        assertFalse(AnimalTaskController.shouldCull("cow", 5, 4));
        assertEquals(4, AnimalTaskController.getCullCount(8, 4));
        assertEquals("animal:cull_recommended:cow:4", AnimalTaskController.cullRecommendationStatusCode("cow", 4));
    }

    @Test
    void breedingFeedAndPopulationPlanningHelpersStayStable() {
        assertEquals("wheat", AnimalTaskController.feedItemForAnimal("cow"));
        assertEquals(3, AnimalTaskController.calculateBreedCount("cow", Map.of("wheat", 6)));
        assertEquals(0, AnimalTaskController.calculateBreedCount("llama", Map.of("hay_block", 8)));
        assertEquals("animal:population_plan:cow:under", AnimalTaskController.populationPlannerStatus("cow", 2, 4));
        assertEquals("animal:population_plan:cow:optimal", AnimalTaskController.populationPlannerStatus("cow", 4, 4));
        assertEquals("animal:population_plan:cow:over", AnimalTaskController.populationPlannerStatus("cow", 8, 4));
    }

    @Test
    void managementReportIncludesGrade() {
        List<String> report = AnimalTaskController.animalManagementReport(
            Map.of("cow", 4, "sheep", 2),
            Map.of("cow", 4, "sheep", 4)
        );

        assertTrue(report.contains("animal:report:cow=4/4"));
        assertTrue(report.contains("animal:report:sheep=2/4"));
        assertEquals("WARNING", AnimalTaskController.overallAnimalGrade(Map.of("cow", 4, "sheep", 2), Map.of("cow", 4, "sheep", 4)));
    }
}
