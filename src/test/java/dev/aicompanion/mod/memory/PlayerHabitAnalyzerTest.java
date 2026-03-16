package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PlayerHabitAnalyzerTest {
    @Test
    void roundTripsExtendedHabitState() {
        PlayerHabitAnalyzer analyzer = new PlayerHabitAnalyzer();
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("SprintTicks", 40);
        nbt.putInt("SneakTicks", 10);
        nbt.putInt("CommandCount", 24);
        nbt.putInt("ObservationTicks", 80);
        nbt.putInt("CombatTicks", 20);
        nbt.putInt("BaseProximityTicks", 48);

        analyzer.readNbt(nbt);
        HabitProfile profile = analyzer.snapshot();

        assertEquals("mobile", profile.explorationStyle());
        assertEquals("high-guidance", profile.autonomyPreference());
        assertEquals("battle-tested", profile.combatConfidence());
        assertEquals("settled", profile.homeStyle());
    }
}
