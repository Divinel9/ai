package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilitySurvivalPlanningSurfaceTest {
    @Test
    void actionSurfacePrefersExplorationAndPotionPlanningBeforeXpBanking() {
        assertEquals(
            "survival:explore:missing=bed,torch",
            UtilitySurvivalPlanningSurface.selectActionStatus(
                "survival:explore:missing=bed,torch",
                "survival:potion_stock:healing=0:regeneration=0:plan=brew",
                "survival:auto_brew:potion=healing:count=2",
                "survival:phantom:count=1:awake=72000:action=sleep_or_cover",
                "survival:xp_bank:level=18:reserve=10",
                "survival:cull:type=livestock:surplus=4"
            )
        );
        assertEquals(
            "survival:xp_bank:level=18:reserve=10",
            UtilitySurvivalPlanningSurface.selectActionStatus(
                "",
                "",
                "",
                "",
                "survival:xp_bank:level=18:reserve=10",
                "survival:cull:type=livestock:surplus=4"
            )
        );
    }

    @Test
    void recoverySurfacePrefersStorageAndRespawnBeforeLongTailReports() {
        assertEquals(
            "survival:food_storage:current=36:target=48",
            UtilitySurvivalPlanningSurface.selectRecoveryStatus(
                "survival:food_storage:current=36:target=48",
                "survival:food_share:allies=1:portion=6",
                "survival:food_quality:item=golden_apple:score=100",
                "survival:respawn:ready=false:missing=2",
                "survival:daily_routine:phase=work:tasks=5",
                "survival:weekly:day=3:focus=farm",
                "survival:season:biome=plains:strategy=normal",
                "survival:base:mode=survival:name=home",
                "survival:learner:entries=4",
                "survival:score:overall=78",
                "survival:skill:xp=300:level=2",
                "survival:briefing:status=survival.briefing.safe:health=18:food=16:torches=24:dimension=overworld",
                "survival:integrator:run=true:food=x:hostile=y:armor=z",
                "survival:self_sufficiency:food=70:equip=80:resources=90",
                "survival:manager:score=survival:score:overall=78"
            )
        );
    }
}
