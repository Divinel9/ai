package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.AgentContextBuilder;
import dev.aicompanion.mod.combat.strategy.CombatAIIntegrator;
import org.junit.jupiter.api.Test;

final class CombatAIIntegratorTest {
    @Test
    void testFullIntegration() {
        CombatAIIntegrator integrator = new CombatAIIntegrator();
        assertEquals("duel", integrator.evaluateSituation(new CombatAIIntegrator.CombatContext(1, 20)));
    }

    @Test
    void testStrategySwitching() {
        CombatAIIntegrator integrator = new CombatAIIntegrator();
        integrator.evaluateSituation(new CombatAIIntegrator.CombatContext(1, 20));
        assertEquals("duel", integrator.evaluateSituation(new CombatAIIntegrator.CombatContext(5, 25)));
        assertEquals("multi_target", integrator.evaluateSituation(new CombatAIIntegrator.CombatContext(5, 31)));
    }

    @Test
    void exportsCombatAiStateAndMetrics() {
        CombatAIIntegrator integrator = new CombatAIIntegrator();
        assertEquals("retreat", integrator.evaluateSituation(new CombatAIIntegrator.CombatContext(2, 20, 0.2D, 0.2D)));

        JsonObject context = integrator.addToContext(AgentContextBuilder.context()).toJsonObject();

        assertEquals("retreat", context.get(CombatAIIntegrator.KEY_COMBAT_AI_STATE).getAsString());
        assertTrue(context.get(CombatAIIntegrator.KEY_COMBAT_AI_POSTURE).getAsString().startsWith("pressure."));
        assertEquals(1, integrator.evaluationCount());
        assertTrue(integrator.strategySwitchCount() >= 1);
    }

    @Test
    void testFullCombatAITick() {
        CombatAIIntegrator integrator = new CombatAIIntegrator();
        assertEquals("idle", integrator.tickCombatAI(null));
    }

    @Test
    void pressureAwareContextUsesReadinessAndWinChance() {
        CombatAIIntegrator integrator = new CombatAIIntegrator();
        assertEquals(
            "retreat",
            integrator.evaluateSituation(new CombatAIIntegrator.CombatContext(
                3,
                20,
                0.55D,
                0.45D,
                "creeper",
                2,
                3,
                4.0D,
                0.25D,
                88,
                0.2D,
                0.25D,
                8.0D
            ))
        );
        assertEquals(
            "focus_fire",
            integrator.evaluateSituation(new CombatAIIntegrator.CombatContext(
                3,
                31,
                0.8D,
                0.7D,
                "pillager",
                2,
                3,
                10.0D,
                0.7D,
                62,
                0.65D,
                0.8D,
                2.0D
            ))
        );
    }
}
