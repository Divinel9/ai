package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class EnvironmentGearRecommenderTest {

    @Test
    void netherRecommendsFireResistance() {
        List<String> recommendations = EnvironmentGearRecommender.recommend(BiomeDetector.BiomeCategory.NETHER, false, false);

        assertTrue(recommendations.contains("env:gear_recommend:fire_resistance_potion"));
    }

    @Test
    void darkCaveRecommendsTorch() {
        List<String> recommendations = EnvironmentGearRecommender.recommend(BiomeDetector.BiomeCategory.CAVE, false, true);

        assertTrue(recommendations.contains("env:gear_recommend:torch"));
    }

    @Test
    void plainsCanStayEmpty() {
        assertTrue(EnvironmentGearRecommender.recommend(BiomeDetector.BiomeCategory.PLAINS, false, false).isEmpty());
    }

    @Test
    void gearRecommendationUsesBiomeWeatherAndNight() {
        assertTrue(EnvironmentGearRecommender.recommendGear("snowy_plains", "clear", false).contains("gear.leather_armor"));
        assertTrue(EnvironmentGearRecommender.recommendGear("desert", "clear", false).contains("gear.shovel"));
        assertTrue(EnvironmentGearRecommender.recommendGear("plains", "clear", true).contains("gear.sword"));
        assertEquals(java.util.List.of("gear.shield"), EnvironmentGearRecommender.recommendGear("plains", "thunder", false));
    }
}
