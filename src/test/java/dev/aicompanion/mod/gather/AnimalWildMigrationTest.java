package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalWildMigrationTest {
    @Test
    void testPredictMigration() {
        AnimalWildMigration migration = new AnimalWildMigration();

        assertEquals("animal:migration:biome=plains:pattern=grazer_peak:tick=0", migration.predictMigration("plains", 0L));
        assertEquals("animal:migration:biome=taiga:pattern=wolf_patrol:tick=12000", migration.predictMigration("taiga", 60000L));
    }
}
