package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilitySurvivalStatusSurfaceTest {
    @Test
    void threatAndPreparationSurfacePrefersSpecificThreatsBeforeGeneralPrep() {
        assertEquals(
            "survival:creeper:distance=6.0:safe=true",
            UtilitySurvivalStatusSurface.selectThreatAndPreparationStatus(
                "survival:creeper:distance=6.0:safe=true",
                "survival:hostile_protocol:mob=mixed:count=2:mode=retreat",
                "survival:nether_kit:missing=fire_resistance_potion",
                "survival:water_bucket:count=0:action=craft",
                "survival:thirst:biome=desert:need=2:bucket=false",
                "survival:temperature:biome=desert:profile=hot:action=shade"
            )
        );
        assertEquals(
            "survival:nether_kit:missing=fire_resistance_potion",
            UtilitySurvivalStatusSurface.selectThreatAndPreparationStatus(
                "",
                "",
                "survival:nether_kit:missing=fire_resistance_potion",
                "survival:water_bucket:count=0:action=craft",
                "survival:thirst:biome=desert:need=2:bucket=false",
                "survival:temperature:biome=desert:profile=hot:action=shade"
            )
        );
    }

    @Test
    void urgentSurfaceKeepsRecoveryAheadOfLogistics() {
        assertEquals(
            "survival:death_prevention:plan=survival.death.retreat",
            UtilitySurvivalStatusSurface.selectUrgentStatus(
                "survival:death_prevention:plan=survival.death.retreat",
                "survival:evacuate:target=shelter",
                "survival:kit:missing=torch",
                "survival:food_security:level=critical:days=0",
                "survival:creeper:distance=6.0:safe=true",
                "survival:shelter_urgency:score=92",
                "survival:night:strategy=sleep",
                "survival:respawn_ready:ready=false:missing=2",
                "survival:safe_return:distance=80:food=false", ""
            )
        );
        assertEquals(
            "survival:food_security:level=critical:days=0",
            UtilitySurvivalStatusSurface.selectUrgentStatus(
                "",
                "",
                "",
                "survival:food_security:level=critical:days=0",
                "survival:nether_kit:missing=fire_resistance_potion",
                "survival:shelter_urgency:score=92",
                "survival:night:strategy=sleep",
                "survival:respawn_ready:ready=false:missing=2",
                "survival:safe_return:distance=80:food=false", ""
            )
        );
    }
}
