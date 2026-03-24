package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class CompetencySelfAssessorTest {
    @Test
    void testOverallCompetencyCalculated() {
        CompetencySelfAssessor.CompetencyReport report =
            new CompetencySelfAssessor().selfAssess(Map.of("mining", 80, "building", 60, "combat", 40));

        assertEquals(60, report.averageLevel());
        assertEquals("learning:competency:overall=competent:avg=60", report.statusCode());
    }
}
