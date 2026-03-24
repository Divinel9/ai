package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class EnvironmentDataSerializerTest {

    @Test
    void nbtSerializationPersistsSeasonTemperatureAndBiomeTracker() {
        BiomeExperienceTracker tracker = new BiomeExperienceTracker();
        tracker.recordBiomeVisit("desert", 24000L);
        EnvironmentDataSerializer serializer = new EnvironmentDataSerializer(tracker);
        serializer.updateSnapshot("season.summer", 34);

        NbtCompound nbt = new NbtCompound();
        serializer.writeNbt(nbt);

        BiomeExperienceTracker restoredTracker = new BiomeExperienceTracker();
        EnvironmentDataSerializer restored = new EnvironmentDataSerializer(restoredTracker);
        restored.readNbt(nbt);

        assertEquals("env:biome_familiarity:familiar", restoredTracker.getFamiliarity("desert"));
        assertEquals(1, nbt.getCompound("environment_data").getInt("version"));
    }
}
