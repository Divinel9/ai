package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class EntityBreakdownTest {
    @Test
    void zombieIsHostile() {
        assertEquals("hostile", ObservationReportHandler.categorizeEntityType("minecraft:zombie"));
    }

    @Test
    void cowIsPassive() {
        assertEquals("passive", ObservationReportHandler.categorizeEntityType("minecraft:cow"));
    }

    @Test
    void witherIsBoss() {
        assertEquals("boss", ObservationReportHandler.categorizeEntityType("minecraft:wither"));
    }

    @Test
    void wolfIsNeutral() {
        assertEquals("neutral", ObservationReportHandler.categorizeEntityType("minecraft:wolf"));
    }

    @Test
    void nullIsPassive() {
        assertEquals("passive", ObservationReportHandler.categorizeEntityType(null));
    }

    @Test
    void breakdownGroupsByCategory() {
        List<String> entities = List.of(
            "minecraft:zombie", "minecraft:zombie", "minecraft:creeper", "minecraft:cow"
        );
        String result = ObservationReportHandler.formatEntityBreakdown(entities);

        assertTrue(result.contains("hostile:3"), result);
        assertTrue(result.contains("passive:1"), result);
    }

    @Test
    void emptyListReturnsNone() {
        assertEquals("nearby:none", ObservationReportHandler.formatEntityBreakdown(List.of()));
    }
}
