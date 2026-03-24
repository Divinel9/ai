package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PersonalityRiskThresholdTest {
    @Test void braveEngagesThree() { assertTrue(new PersonalityRiskThreshold().shouldEngage(PersonalityType.BRAVE, 3, false)); }
    @Test void cautiousAvoidsTwo() { assertFalse(new PersonalityRiskThreshold().shouldEngage(PersonalityType.CAUTIOUS, 2, false)); }
    @Test void loyalDependsOnPlayer() { PersonalityRiskThreshold t = new PersonalityRiskThreshold(); assertTrue(t.shouldEngage(PersonalityType.LOYAL, 2, true)); assertFalse(t.shouldEngage(PersonalityType.LOYAL, 2, false)); }
    @Test void testBraveDangerDistance() { assertEquals(4, new PersonalityRiskThreshold().getDangerBlockDistance(PersonalityType.BRAVE)); }
    @Test void testDangerThreshold() {
        PersonalityRiskThreshold thresholds = new PersonalityRiskThreshold();
        assertEquals(0.7D, thresholds.getDangerThreshold(PersonalityType.BRAVE));
        assertEquals(0.3D, thresholds.getDangerThreshold(PersonalityType.CAUTIOUS));
    }
    @Test void testMistakeRate() {
        PersonalityRiskThreshold thresholds = new PersonalityRiskThreshold();
        assertEquals(0.01D, thresholds.getMistakeRate(PersonalityType.CAUTIOUS));
        assertEquals(0.03D, thresholds.getMistakeRate(PersonalityType.BRAVE));
    }
}
