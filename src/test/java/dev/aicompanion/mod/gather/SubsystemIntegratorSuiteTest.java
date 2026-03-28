package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class SubsystemIntegratorSuiteTest {
    @Test
    void subsystemIntegratorsTrackExpectedOrphanCounts() throws Exception {
        assertEquals(111, slotCount("/home/hyebi/aip/src/main/java/dev/aicompanion/mod/gather/FarmingSubsystemIntegrator.java"));
        assertEquals(89, slotCount("/home/hyebi/aip/src/main/java/dev/aicompanion/mod/gather/AnimalSubsystemIntegrator.java"));
        assertEquals(73, slotCount("/home/hyebi/aip/src/main/java/dev/aicompanion/mod/gather/TradeSubsystemIntegrator.java"));
        assertEquals(105, slotCount("/home/hyebi/aip/src/main/java/dev/aicompanion/mod/gather/UtilitySubsystemIntegrator.java"));
        assertEquals(114, slotCount("/home/hyebi/aip/src/main/java/dev/aicompanion/mod/gather/GatherSubsystemIntegrator.java"));
    }

    @Test
    void nullCompanionTicksStaySafe() {
        assertDoesNotThrow(() -> new FarmingSubsystemIntegrator().tick(null, 0L));
        assertDoesNotThrow(() -> new AnimalSubsystemIntegrator().tick(null, 0L));
        assertDoesNotThrow(() -> new TradeSubsystemIntegrator().tick(null, 0L));
        assertDoesNotThrow(() -> new UtilitySubsystemIntegrator().tick(null, 0L));
    }

    private int slotCount(String path) throws Exception {
        String source = Files.readString(Path.of(path));
        return source.split("slot\\(").length - 1;
    }
}
