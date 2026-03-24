package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationReportHandlerPhase11Test {
    @Test
    void formatsEntityBreakdownByType() {
        String report = ObservationReportHandler.formatEntityBreakdown(List.of("zombie", "zombie", "skeleton"));

        assertTrue(report.contains("hostile:3"), report);
        assertTrue(report.contains("좀비x2"), report);
        assertTrue(report.contains("스켈레톤x1"), report);
    }

    @Test
    void marksCreeperThreatAsDanger() {
        CompanionPerceptionSnapshot snapshot = new CompanionPerceptionSnapshot(
            List.of("entity.minecraft.creeper", "entity.minecraft.zombie"),
            List.of(),
            2,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            "clear",
            false,
            20.0F,
            20,
            0.0D,
            true,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            BlockPos.ORIGIN
        );

        String report = ObservationReportHandler.generateThreatReport(snapshot, 3.5D);
        assertTrue(report.contains("[긴박]"));
        assertTrue(report.contains("[위험]"));
    }

    @Test
    void fallsBackWhenNoThreatsExist() {
        assertEquals("주변에 적은 안 보여요", ObservationReportHandler.generateThreatReport(CompanionPerceptionSnapshot.empty()));
    }
}
