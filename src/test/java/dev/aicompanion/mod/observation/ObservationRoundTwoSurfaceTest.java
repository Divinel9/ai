package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.report.EnvironmentReport;
import dev.aicompanion.mod.observation.report.ExplorationReport;
import dev.aicompanion.mod.observation.report.SummaryReport;
import dev.aicompanion.mod.observation.scanner.BiomeScanner;
import dev.aicompanion.mod.observation.scanner.BlockScanner;
import dev.aicompanion.mod.observation.scanner.EntityScanner;
import dev.aicompanion.mod.observation.scanner.StructureScanner;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ObservationRoundTwoSurfaceTest {
    @Test
    void scannersAndReportsProduceStableStructuredCodes() {
        assertEquals(
            "observation:scanner:block:scanned=5:unique=4:dominant=stone:coverage=20",
            BlockScanner.scan(List.of("stone", "stone", "glass", "torch", "oak_planks")).statusCode()
        );
        assertEquals(
            "observation:scanner:entity:entities=4:hostiles=2:passives=2:dominant=zombie",
            EntityScanner.scan(List.of("zombie", "cow", "sheep", "zombie")).statusCode()
        );
        assertEquals(
            "observation:scanner:structure:detected=2:unique=2:primary=village",
            StructureScanner.scan(List.of("bell", "bed", "composter"), List.of("villager", "villager")).statusCode()
        );
        assertEquals(
            "observation:report:exploration:focus=village:discoveries=4:risk=38:outlook=promising",
            ExplorationReport.compile("village", 4, 38, List.of("structure", "loot")).statusCode()
        );
        assertEquals(
            "observation:report:environment:biome=plains:weather=clear:visibility=82:climate=clear",
            EnvironmentReport.compile("plains", "clear", 82).statusCode()
        );
        assertEquals(
            "observation:report:summary:headline=surroundings:sections=3:highlights=stone,zombie,village:overall=promising",
            SummaryReport.compile("surroundings", List.of("stone", "zombie", "village"), "promising").statusCode()
        );
    }

    @Test
    void observationSystemRoundTwoFormattersRemainReadable() {
        String details = ObservationSystem.formatAdvancedObservationDetails(
            BlockScanner.scan(List.of("stone", "stone", "glass")),
            EntityScanner.scan(List.of("zombie", "cow")),
            StructureScanner.scan(List.of("bell", "bed", "composter"), List.of("villager", "villager")),
            ExplorationReport.compile("village", 3, 25, List.of("structure")),
            SummaryReport.compile("surroundings", List.of("stone", "zombie", "village"), "promising")
        );
        String biome = ObservationSystem.formatBiomeAdvancedDetails(
            BiomeScanner.scan(List.of("plains", "plains", "forest")),
            EnvironmentReport.compile("plains", "clear", 70)
        );

        assertTrue(details.contains("blocks=blocks=3,dominant=stone,coverage=12"));
        assertTrue(details.contains("structures=detected=2,primary=village"));
        assertTrue(biome.contains("biome=biome=plains,unique=2,transition=mixed"));
        assertTrue(biome.contains("environment=biome=plains,weather=clear,climate=clear"));
    }
}
