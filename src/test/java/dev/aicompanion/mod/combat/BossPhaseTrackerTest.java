package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.combat.strategy.BossPhaseTracker;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import org.junit.jupiter.api.Test;

final class BossPhaseTrackerTest {
    @Test
    void tracksWitherPhaseTransitions() {
        BossPhaseTracker tracker = new BossPhaseTracker();

        BossPhaseTracker.BossPhaseSnapshot phaseOne = tracker.trackWither(0.8D, 10L);
        BossPhaseTracker.BossPhaseSnapshot phaseTwo = tracker.trackWither(0.4D, 20L);

        assertEquals("boss.wither.phase1", phaseOne.currentPhase());
        assertEquals("boss.wither.phase2", phaseTwo.currentPhase());
        assertEquals("boss.wither.phase1", phaseTwo.previousPhase());
        assertEquals(1, phaseTwo.transitionCount());
    }

    @Test
    void tracksDragonLandingWindow() {
        BossPhaseTracker tracker = new BossPhaseTracker();

        BossPhaseTracker.BossPhaseSnapshot flight = tracker.trackDragon(PhaseType.HOLDING_PATTERN, false, 40L);
        BossPhaseTracker.BossPhaseSnapshot landing = tracker.trackDragon(PhaseType.LANDING, true, 60L);

        assertEquals("boss.dragon.flight", flight.currentPhase());
        assertEquals("boss.dragon.landing", landing.currentPhase());
        assertEquals(1, landing.transitionCount());
    }

    @Test
    void tracksWardenAndElderGuardianPressurePhases() {
        BossPhaseTracker tracker = new BossPhaseTracker();

        BossPhaseTracker.BossPhaseSnapshot warden = tracker.trackWarden(95, true, false, 80L);
        BossPhaseTracker.BossPhaseSnapshot guardian = tracker.trackElderGuardian(true, true, false, 100L);

        assertEquals("boss.warden.sonic", warden.currentPhase());
        assertEquals("boss.elder_guardian.fatigue", guardian.currentPhase());
    }
}
