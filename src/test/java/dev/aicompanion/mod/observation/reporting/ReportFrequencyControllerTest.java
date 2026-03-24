package dev.aicompanion.mod.observation.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class ReportFrequencyControllerTest {
    private final ReportFrequencyController controller = new ReportFrequencyController();

    @Test
    void combatReportsQuickly() {
        assertTrue(controller.shouldReport(0L, 21L, "combat"));
    }

    @Test
    void peaceDoesNotReportTooEarly() {
        assertFalse(controller.shouldReport(0L, 100L, "peace"));
    }

    @Test
    void exploreUsesMiddleInterval() {
        assertTrue(controller.shouldReport(0L, 101L, "explore"));
    }

    @Test
    void fatigueIncreasesRequiredInterval() {
        assertFalse(controller.shouldReport(0L, 100L, "explore", 0.5F));
    }

    @Test
    void suppressesEarlyLowUrgencyDuplicateUntilIntervalRecovers() {
        String first = controller.routeReport(100L, "explore", "observation:forecast:danger:radius=12:reason=night:severity=70", 0.70D, false);
        String second = controller.routeReport(110L, "explore", "observation:forecast:danger:radius=9:reason=night:severity=70", 0.70D, false);
        String third = controller.routeReport(215L, "explore", "observation:forecast:danger:radius=9:reason=night:severity=70", 0.70D, false);

        assertEquals("observation:forecast:danger:radius=12:reason=night:severity=70", first);
        assertTrue(second.isBlank());
        assertEquals("observation:forecast:danger:radius=9:reason=night:severity=70", third);
    }

    @Test
    void immediateUrgencyBypassesIntervalAndQueuesHigherPrioritySurface() {
        String forecast = controller.routeReport(100L, "explore", "observation:forecast:danger:radius=14:reason=night:severity=62", 0.62D, false);
        String danger = controller.routeReport(105L, "explore", "observation:danger_surface:level=critical:reason=warden:severity=96", 0.96D, true);

        assertEquals("observation:forecast:danger:radius=14:reason=night:severity=62", forecast);
        assertEquals("observation:danger_surface:level=critical:reason=warden:severity=96", danger);
    }

    @Test
    void recentContextCarriesTrendChannelAndRepeatCount() {
        controller.routeReport(100L, "explore", "observation:forecast:danger:radius=14:reason=night:severity=62", 0.62D, false);
        controller.routeReport(210L, "explore", "observation:forecast:danger:radius=12:reason=night:severity=76", 0.76D, false);

        List<String> context = controller.recentReportContext(2);

        assertEquals(2, context.size());
        assertTrue(context.get(0).contains("observation:report:type=forecast"));
        assertTrue(context.get(0).contains(":trend=rising"));
        assertTrue(context.get(0).contains(":channel=advise"));
    }

    @Test
    void nbtRoundTripPreservesHistoryAndQueue() {
        controller.routeReport(100L, "explore", "observation:forecast:danger:radius=14:reason=night:severity=62", 0.62D, false);
        controller.routeReport(110L, "build", "observation:movement_hazard:level=caution:risk=58:pos=1,64,1", 0.58D, false);

        NbtCompound root = new NbtCompound();
        controller.writeNbt(root);

        ReportFrequencyController restored = new ReportFrequencyController();
        restored.readNbt(root);

        List<String> context = restored.recentReportContext(4);
        assertFalse(context.isEmpty());
        assertTrue(context.stream().anyMatch(code -> code.contains("type=forecast")));
        assertTrue(restored.routeReport(220L, "build", "observation:movement_hazard:level=caution:risk=58:pos=1,64,1", 0.58D, false)
            .contains("observation:movement_hazard:level=caution:risk=58"));
    }
}
