package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class UtilitySurvivalSystemV2Test {
    @Test
    void skillBriefingAndIntegratorHelpersStayStable() {
        UtilitySurvivalSkillTracker skillTracker = new UtilitySurvivalSkillTracker();
        UtilitySurvivalBriefing briefing = new UtilitySurvivalBriefing();
        UtilitySurvivalIntegratorTick integratorTick = new UtilitySurvivalIntegratorTick();

        skillTracker.addExperience("sleep", 160);
        skillTracker.addExperience("evade", 140);

        assertEquals("survival:skill:xp=300:level=2", skillTracker.emitCode());
        assertEquals("survival:briefing:status=survival.briefing.safe:health=18:food=16:torches=24:dimension=overworld", briefing.generateBriefing(18.0F, 16, Map.of("torch", 24), "overworld"));
        assertEquals(
            "survival:integrator:run=true:food=survival:food_reserve:current=12:need=20:status=low:hostile=survival:hostile_protocol:mob=mixed:count=0:mode=engage:armor=survival:armor:critical=chestplate:percent=40",
            integratorTick.tick(20L, null, 14.0F, 12)
        );
    }

    @Test
    void preparationSelectorPrefersDimensionSpecificReadiness() {
        UtilityTaskController controller = new UtilityTaskController(new InventoryController());

        assertEquals(
            "survival:nether_kit:missing=2:fire_resist=1:blocks=96:food=12",
            controller.survivalPreparationStatusForTest(
                "the_nether",
                Map.of(
                    "fire_resistance_potion", 1,
                    "cobblestone", 64,
                    "netherrack", 32,
                    "bread", 8,
                    "cooked_beef", 4
                ),
                20.0F,
                0
            )
        );
        assertEquals(
            "survival:end_prep:pearls=16:eyes=12:pumpkin=1:status=ready",
            controller.survivalPreparationStatusForTest(
                "the_end",
                Map.of(
                    "ender_pearl", 16,
                    "eye_of_ender", 12,
                    "bread", 6,
                    "cooked_beef", 3,
                    "carved_pumpkin", 1,
                    "totem_of_undying", 1
                ),
                20.0F,
                1
            )
        );
        assertEquals(
            "survival:golden_apple:count=0:status=low",
            controller.survivalPreparationStatusForTest(
                "overworld",
                Map.of("totem_of_undying", 1),
                14.0F,
                0
            )
        );
    }
}
