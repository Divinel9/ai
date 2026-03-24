package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.autonomy.LavaAvoidancePlanner;
import dev.aicompanion.mod.observation.autonomy.VillagerDetector;
import dev.aicompanion.mod.observation.hazard.ExplosionDetector;
import dev.aicompanion.mod.observation.player.PlayerHealthDetector;
import dev.aicompanion.mod.observation.player.PlayerHungerDetector;
import dev.aicompanion.mod.observation.scanner.BiomeEntryDetector;
import dev.aicompanion.mod.observation.scanner.DayNightDetector;
import dev.aicompanion.mod.observation.scanner.DeepslateDetector;
import dev.aicompanion.mod.observation.scanner.ExperienceOrbDetector;
import dev.aicompanion.mod.observation.scanner.RareMobDetector;
import dev.aicompanion.mod.observation.scanner.WeatherChangeDetector;
import dev.aicompanion.mod.observation.status.StatusEffectDetector;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class ObservationWorldSignalsMasterplanTest {
    @Test
    void deepslateDayNightAndWeatherTransitionsEmitStructuredCodes() {
        DeepslateDetector deepslate = new DeepslateDetector();
        DayNightDetector dayNight = new DayNightDetector();
        WeatherChangeDetector weather = new WeatherChangeDetector();
        BiomeEntryDetector biome = new BiomeEntryDetector();

        assertTrue(deepslate.isDeepslateLayer(-41));
        assertFalse(deepslate.isDeepslateLayer(-40));
        assertEquals("observation:deepslate_layer:y=-41", deepslate.checkTransition(-30, -41).orElseThrow());
        assertEquals("observation:time_change:to=night", dayNight.detectTransition(12000L, 13000L).orElseThrow());
        assertEquals("observation:time_change:to=day", dayNight.detectTransition(18000L, 0L).orElseThrow());
        assertEquals("observation:weather_change:from=clear:to=rain", weather.detectChange("clear", "rain").orElseThrow());
        assertEquals("observation:biome_entered:biome=plains", biome.detectBiomeChange("forest", "plains").orElseThrow());
    }

    @Test
    void lavaExplosionVillagerAndPlayerSignalsUseStatusCodes() {
        LavaAvoidancePlanner lava = new LavaAvoidancePlanner();
        ExplosionDetector explosion = new ExplosionDetector();
        VillagerDetector villager = new VillagerDetector();
        RareMobDetector rareMob = new RareMobDetector();
        ExperienceOrbDetector xp = new ExperienceOrbDetector();
        PlayerHungerDetector hunger = new PlayerHungerDetector();
        PlayerHealthDetector health = new PlayerHealthDetector();
        StatusEffectDetector status = new StatusEffectDetector();

        assertEquals("observation:lava_nearby:severity=critical:distance=2:pos=1,64,1",
            lava.emitNearbyCode(2, new BlockPos(1, 64, 1)));
        assertEquals("observation:explosion_detected:pos=2,70,2:source=creeper",
            explosion.emitCode(new BlockPos(2, 70, 2), "creeper"));
        assertEquals("observation:village_detected:count=6:pos=10,65,10",
            villager.emitVillageCode(6, new BlockPos(10, 65, 10)));
        assertEquals("observation:rare_mob:type=warden:distance=6.0:pos=4,50,4",
            rareMob.detect("warden", 6.0D, new BlockPos(4, 50, 4)).orElseThrow());
        assertEquals("observation:xp_orbs:count=4:nearest=3,64,3",
            xp.detect(4, new BlockPos(3, 64, 3)).orElseThrow());
        assertTrue(hunger.detect(null).isEmpty());
        assertTrue(health.detect(null).isEmpty());
        assertTrue(status.detect(null).isEmpty());
    }
}
