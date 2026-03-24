package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ObservationPhase47Test {
    @Test
    void forecastUsesNightThreatAndRadius() {
        assertEquals("observation:forecast:danger:radius=4:reason=night_low_light:severity=70", ObservationReportHandler.buildForecastStatus(15000L, 3, "build", false));
    }

    @Test
    void forecastEmitsOnlyWhenDangerAndIntervalReady() {
        assertTrue(ObservationReportHandler.shouldEmitForecast(15000L, 3, 120L, "explore"));
    }

    @Test
    void forecastEscalatesWhenRaidDensityAndPatrolSignalsStack() {
        assertEquals(
            "observation:forecast:danger:radius=14:reason=raid_active:severity=100",
            ObservationReportHandler.buildForecastStatus(15000L, 8, "explore", true, 4, 2, 72, 60, true, false)
        );
        assertTrue(ObservationReportHandler.shouldEmitForecast(15000L, 8, 120L, "explore", 4, 2, 72, 60, true, false, true));
    }

    @Test
    void forecastEscalatesOnUnifiedSpecialThreatSurface() {
        assertEquals(
            "observation:forecast:danger:radius=8:reason=warden_imminent:severity=100",
            ObservationReportHandler.buildForecastStatus(6000L, 10, "build", false, 0, 0, 0, 0, false, false, 82, 60, 70, 65)
        );
        assertTrue(ObservationReportHandler.shouldEmitForecast(6000L, 10, 120L, "build", 0, 0, 0, 0, false, false, false, 82, 60, 70, 65));
    }

    @Test
    void mitigationContextDecoratorAddsZoneAndCorridorFields() {
        assertEquals(
            "observation:warden_alert:level=critical:severity=80:sensors=2:shriekers=1:distance=8:retreat=6,10,6:path_len=4:path_score=91.5:zone_type=indoor:corridor=detour:corridor_len=7:zone_count=3:zone_score=0.92",
            ObservationReportHandler.appendMitigationContext(
                "observation:warden_alert:level=critical:severity=80:sensors=2:shriekers=1:distance=8:retreat=6,10,6:path_len=4:path_score=91.5",
                "indoor",
                "detour",
                7,
                3,
                0.92D
            )
        );
    }

    @Test
    void movementHazardSurfaceIncludesRetreatAndCoverage() {
        assertEquals(
            "observation:movement_hazard:level=caution:risk=42:pos=0,64,0:retreat=6,64,6:path_len=8:path_score=84.5:zone_type=indoor:corridor=detour:corridor_len=5:zone_count=3:zone_score=0.88",
            ObservationReportHandler.buildMovementHazardStatus(
                new net.minecraft.util.math.BlockPos(0, 64, 0),
                42,
                new net.minecraft.util.math.BlockPos(6, 64, 6),
                8,
                84.5D,
                "indoor",
                "detour",
                5,
                3,
                0.88D
            )
        );
    }

    @Test
    void prioritiesPreferEnemyThenPlayer() {
        assertEquals(List.of("enemy", "player", "environment"), ObservationReportHandler.prioritizeObservationTypesForTest(List.of("environment", "enemy", "player")));
    }
}
