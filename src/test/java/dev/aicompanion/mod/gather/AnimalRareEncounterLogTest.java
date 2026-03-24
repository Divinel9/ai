package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalRareEncounterLogTest {
    @Test
    void testLogRareEncounter() {
        AnimalRareEncounterLog log = new AnimalRareEncounterLog();
        log.logRareEncounter("mooshroom", new BlockPos(7, 64, 8), 1200L);

        assertEquals("animal:rare_encounter:type=mooshroom:pos=7,64,8:tick=1200", log.emitCode());
    }
}
