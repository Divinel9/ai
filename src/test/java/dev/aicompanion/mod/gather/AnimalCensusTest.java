package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class AnimalCensusTest {
    @Test
    void testConductCensus() {
        AnimalCensus census = new AnimalCensus();

        Map<String, Integer> result = census.conductCensus(Map.of("cow", 4, "sheep", 6));

        assertEquals(4, result.get("cow"));
        assertEquals(2, result.size());
    }
}
