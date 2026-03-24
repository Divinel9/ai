package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class CombatAdvancedPhase3Test {
    @Test
    void soundCueDetectorFindsCreeperHiss() {
        CombatSoundCueDetector detector = new CombatSoundCueDetector();
        assertEquals("creeper_hiss", detector.detect("ssss").type());
    }

    @Test
    void aoePredictorFlagsLethalFuse() {
        CombatAoeDamagePredictor predictor = new CombatAoeDamagePredictor();
        assertTrue(predictor.predict(6.0D, 5L, 2.0D, false).lethalRisk());
    }

    @Test
    void enchantmentAnalyzerHighlightsOffense() {
        CombatEnchantmentAnalyzer analyzer = new CombatEnchantmentAnalyzer();
        assertEquals("offense", analyzer.analyze(Map.of("sharpness", 5, "protection", 2)).highlight());
    }
}
