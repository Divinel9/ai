package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class AnimalTaskControllerPhase40Test {
    @Test
    void populationCooldownAndFeedHelpersRemainConsistent() {
        assertTrue(AnimalTaskController.needsBreeding(5, 10));
        assertFalse(AnimalTaskController.needsBreeding(12, 10));
        assertTrue(AnimalTaskController.isOverpopulated(25, 10));
        assertEquals("animal:population:cow:8/10", AnimalTaskController.populationStatusCode("cow", 8, 10));
        assertEquals(7000L, AnimalTaskController.computeBreedingReadyTick(1000L, 6000L));
        assertTrue(AnimalTaskController.isBreedingOnCooldown(7000L, 5000L));
        assertFalse(AnimalTaskController.isBreedingOnCooldown(7000L, 8000L));
        assertEquals("animal:breeding_cooldown:cow:3000", AnimalTaskController.breedingCooldownStatusCode("cow", 3000L));
        assertEquals(10, AnimalTaskController.computeFeedNeeded(5, 2));
        assertEquals(7, AnimalTaskController.computeFeedShortage(10, 3));
        assertEquals("animal:feed_shortage:wheat:10", AnimalTaskController.feedShortageStatusCode("wheat", 10));
    }

    @Test
    void classificationGrowthEscapeAndRecommendationHelpersWork() {
        assertTrue(AnimalTaskController.classifyAnimal("cow").contains(AnimalTaskController.AnimalPurpose.FOOD));
        assertTrue(AnimalTaskController.classifyAnimal("sheep").contains(AnimalTaskController.AnimalPurpose.RESOURCE));
        assertTrue(AnimalTaskController.isForPurpose("chicken", AnimalTaskController.AnimalPurpose.FOOD));
        assertEquals("animal:purpose:cow:FOOD,RESOURCE", AnimalTaskController.animalPurposeStatusCode(
            "cow",
            List.of(AnimalTaskController.AnimalPurpose.FOOD, AnimalTaskController.AnimalPurpose.RESOURCE)
        ));
        assertEquals(24000L, AnimalTaskController.computeGrowthDuration(1000L, 25000L));
        assertEquals("animal_growth_cow", AnimalTaskController.babyGrowthOutcomeKey("cow"));
        assertEquals("animal:baby_growth:cow:12000", AnimalTaskController.babyGrowthStatusCode("cow", 12000L));
        assertEquals(2, AnimalTaskController.detectEscaped(10, 8));
        assertEquals("animal:escaped:cow:2", AnimalTaskController.escapedStatusCode("cow", 2));
        assertTrue(AnimalTaskController.isOptimalBreedingTime(5, 10, false, 20, 2));
        assertEquals(5, AnimalTaskController.recommendedBreedingRounds(5, 10, 20, 2));
        assertEquals("animal:breed_recommend:cow:3", AnimalTaskController.breedingRecommendationStatusCode("cow", 3));
    }

    @Test
    void threatFenceAndStatsHelpersStayStable() {
        assertFalse(AnimalTaskController.isThreatNearAnimals(0));
        assertTrue(AnimalTaskController.isThreatNearAnimals(2));
        assertEquals("animal:threat_detected:zombie:15", AnimalTaskController.threatDetectedStatusCode("zombie", 15));
        assertEquals("animal:protection_mode:active", AnimalTaskController.protectionModeStatusCode());
        assertTrue(AnimalTaskController.isFenceBlock("oak_fence"));
        assertFalse(AnimalTaskController.isFenceBlock("stone"));
        assertEquals("animal:fence_gap:3", AnimalTaskController.fenceGapStatusCode(3));
        assertTrue(AnimalTaskController.hasFenceGap(20, 24));
        assertEquals("animal:stats:cow=8:sheep=12", AnimalTaskController.animalStatsStatusCode(Map.of("cow", 8, "sheep", 12)));
        assertEquals("cow=8", AnimalTaskController.formatAnimalStatsEntry("cow", 8));
    }
}
