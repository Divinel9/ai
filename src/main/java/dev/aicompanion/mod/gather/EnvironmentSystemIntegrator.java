package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

public final class EnvironmentSystemIntegrator {
    static final int ENVIRONMENT_TICK_INTERVAL = 20;

    private EnvironmentSystemIntegrator() {
    }

    public static List<String> tickEnvironmentSystem(CompanionEntity companion, long gameTick) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld world) || gameTick % ENVIRONMENT_TICK_INTERVAL != 0L) {
            return List.of();
        }
        BlockPos pos = companion.getBlockPos();
        BiomeDetector.BiomeCategory biome = BiomeDetector.detectBiome(world, pos);
        String biomeId = biome.name().toLowerCase(Locale.ROOT);
        WeatherBehaviorPolicy.WeatherType weather = WeatherBehaviorPolicy.detect(world);
        int lightLevel = world.getLightLevel(LightType.BLOCK, pos);
        String season = SeasonalBehaviorSimulator.detectSeason(biomeId, world.getTime());
        int temperature = EnvironmentStatusResolver.simulateTemperature(biomeId, world.getTimeOfDay(), pos.getY());
        Set<String> statuses = new LinkedHashSet<>();
        statuses.addAll(EnvironmentStatusResolver.collectStatuses(world, pos, world.getTimeOfDay()));
        statuses.add(SeasonalBehaviorSimulator.getSeasonalBehavior(season));
        statuses.add(TimeOfDayPolicy.getScheduledTask(world.getTimeOfDay()));
        statuses.add(TimeOfDayPolicy.planSurfaceActivity(weather.name().toLowerCase(Locale.ROOT), world.getTimeOfDay(), biomeId));
        statuses.add(EnvironmentStatusResolver.getTemperatureBehavior(temperature));
        statuses.add(AltitudeBehaviorPolicy.getAltitudeBehavior(pos.getY()));
        statuses.add(DarknessDetector.handleDarkness(lightLevel, EnvironmentGearRecommender.recommend(biome, false, true).contains("env:gear_recommend:torch")));
        statuses.addAll(EnvironmentGearRecommender.recommendGear(biomeId, weather.name().toLowerCase(Locale.ROOT), !TimeOfDayPolicy.isDaytime(world.getTimeOfDay())));
        WeatherBehaviorPolicy.detectRainFarmingOpportunity(weather.name().toLowerCase(Locale.ROOT), !companion.getMemorySystem().findPointsOfInterest("farm").isEmpty())
            .ifPresent(statuses::add);
        for (String status : statuses) {
            if (!status.isBlank()) {
                companion.getMemorySystem().recordEnvironmentStatus(status, gameTick, pos);
            }
        }
        return List.copyOf(statuses);
    }

    static List<String> composeStatusCodesForTest(String biomeId, String weather, long worldTime, int altitude, int lightLevel, boolean hasFarm) {
        String season = SeasonalBehaviorSimulator.detectSeason(biomeId, worldTime);
        int temperature = EnvironmentStatusResolver.simulateTemperature(biomeId, worldTime, altitude);
        Set<String> statuses = new LinkedHashSet<>();
        statuses.add(SeasonalBehaviorSimulator.getSeasonalBehavior(season));
        statuses.add(TimeOfDayPolicy.getScheduledTask(worldTime));
        statuses.add(TimeOfDayPolicy.planSurfaceActivity(weather, worldTime, biomeId));
        statuses.add(EnvironmentStatusResolver.getTemperatureBehavior(temperature));
        statuses.add(AltitudeBehaviorPolicy.getAltitudeBehavior(altitude));
        statuses.add(DarknessDetector.handleDarkness(lightLevel, true));
        statuses.addAll(EnvironmentGearRecommender.recommendGear(biomeId, weather, !TimeOfDayPolicy.isDaytime(worldTime)));
        WeatherBehaviorPolicy.detectRainFarmingOpportunity(weather, hasFarm).ifPresent(statuses::add);
        return List.copyOf(statuses);
    }
}
