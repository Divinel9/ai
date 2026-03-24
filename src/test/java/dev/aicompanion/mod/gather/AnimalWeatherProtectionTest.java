package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalWeatherProtectionTest {
    @Test
    void testAssessWeatherRisk() {
        AnimalWeatherProtection protection = new AnimalWeatherProtection();

        assertEquals(
            "animal:weather_risk:type=thunderstorm:risk=critical:shelter=false:pen=2,64,2",
            protection.assessWeatherRisk("thunderstorm", new BlockPos(2, 64, 2), false)
        );
    }
}
