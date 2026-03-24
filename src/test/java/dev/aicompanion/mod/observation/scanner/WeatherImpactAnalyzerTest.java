package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.CompanionDirective;
import org.junit.jupiter.api.Test;

final class WeatherImpactAnalyzerTest {
    @Test
    void testThunderIncreasesRisk() {
        WeatherImpactAnalyzer.WeatherImpact impact = WeatherImpactAnalyzer.analyzeImpact(true, true, CompanionDirective.BUILD_STRUCTURE);
        assertTrue(impact.riskScore() >= 90);
        assertTrue("thunder".equals(impact.weatherState()));
    }
}
