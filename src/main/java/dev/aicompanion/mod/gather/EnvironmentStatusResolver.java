package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.world.LightType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class EnvironmentStatusResolver {
    static final int TEMP_HOT_THRESHOLD = 35;
    static final int TEMP_COLD_THRESHOLD = 5;
    static final int ALTITUDE_TEMP_DROP_PER_10 = 1;
    static final String HOT_BEHAVIOR = "temp.seek_shade";
    static final String COLD_BEHAVIOR = "temp.seek_warmth";
    static final String COMFORTABLE_BEHAVIOR = "temp.normal";

    private EnvironmentStatusResolver() {
    }

    public static List<String> collectStatuses(ServerWorld world, BlockPos pos, long worldTime) {
        if (world == null || pos == null) {
            return List.of();
        }
        BiomeDetector.BiomeCategory biome = BiomeDetector.detectBiome(world, pos);
        WeatherBehaviorPolicy.WeatherType weather = WeatherBehaviorPolicy.detect(world);
        BlockState belowBlock = world.getBlockState(pos.down());
        int lightLevel = world.getLightLevel(LightType.BLOCK, pos);
        boolean submerged = world.getBlockState(pos).isOf(Blocks.WATER);
        Optional<String> flowingWater = submerged
            ? Optional.of(WaterFlowDetector.detectFlowDirection(world, pos)).filter(WaterFlowDetector::isFlowing).map(WaterFlowDetector.FlowDirection::statusCode)
            : Optional.empty();
        return composeStatuses(
            biome,
            weather,
            worldTime,
            pos.getY(),
            submerged,
            lightLevel,
            UnderwaterBehaviorPolicy.checkAir(submerged ? UnderwaterBehaviorPolicy.MAX_AIR_TICKS - 1 : UnderwaterBehaviorPolicy.MAX_AIR_TICKS),
            FireHazardDetector.detectFireHazard(world, pos),
            IceSlipDetector.isOnIce(belowBlock) ? Optional.of(IceSlipDetector.emitIceWarning()) : Optional.empty(),
            SnowMovementPolicy.getMovementWarning(belowBlock),
            DarknessDetector.checkLightLevel(lightLevel),
            FallingBlockDetector.hasFallingBlockAbove(world, pos) ? Optional.of(FallingBlockDetector.warningCode()) : Optional.empty(),
            flowingWater
        );
    }

    static List<String> composeStatuses(
        BiomeDetector.BiomeCategory biome,
        WeatherBehaviorPolicy.WeatherType weather,
        long worldTime,
        int y,
        boolean submerged,
        int lightLevel,
        Optional<String> underwaterWarning,
        Optional<String> fireHazard,
        Optional<String> iceWarning,
        Optional<String> snowWarning,
        Optional<String> darknessWarning,
        Optional<String> fallingBlockWarning,
        Optional<String> waterFlowWarning
    ) {
        Set<String> statuses = new LinkedHashSet<>();
        BiomeDetector.BiomeCategory safeBiome = biome == null ? BiomeDetector.BiomeCategory.OTHER : biome;
        statuses.add(safeBiome.detectedStatusCode());
        statuses.add(safeBiome.getActionHint());
        statuses.add(WeatherBehaviorPolicy.getPolicy(weather));
        statuses.add(TimeOfDayPolicy.getPolicy(worldTime));
        statuses.add(TimeOfDayPolicy.getScheduledTask(worldTime));
        statuses.add(AltitudeBehaviorPolicy.classify(y));
        statuses.add(AltitudeBehaviorPolicy.getAltitudeBehavior(y));
        statuses.add(EnvironmentStatusBuilder.build(safeBiome, weather, worldTime, y));
        String biomeId = safeBiome.name().toLowerCase(Locale.ROOT);
        String season = SeasonalBehaviorSimulator.detectSeason(biomeId, worldTime);
        statuses.add(season);
        statuses.add(SeasonalBehaviorSimulator.getSeasonalBehavior(season));
        statuses.add(TimeOfDayPolicy.planSurfaceActivity((weather == null ? WeatherBehaviorPolicy.WeatherType.CLEAR : weather).name().toLowerCase(Locale.ROOT), worldTime, biomeId));
        int temperature = simulateTemperature(biomeId, worldTime, y);
        statuses.add("env:temperature:value=" + temperature);
        statuses.add(getTemperatureBehavior(temperature));
        statuses.addAll(UnderwaterBehaviorPolicy.getUndergroundSafetyChecks(y, lightLevel, fireHazard.isPresent()));
        if (submerged) {
            statuses.add("env:underwater:submerged");
        }
        if (DarknessDetector.shouldPlaceTorch(lightLevel)) {
            statuses.add("env:light:torch_recommended");
        }
        fireHazard.ifPresent(statuses::add);
        underwaterWarning.ifPresent(statuses::add);
        iceWarning.ifPresent(statuses::add);
        snowWarning.ifPresent(statuses::add);
        darknessWarning.ifPresent(statuses::add);
        fallingBlockWarning.ifPresent(statuses::add);
        waterFlowWarning.ifPresent(statuses::add);
        return new ArrayList<>(statuses);
    }

    public static void recordStatuses(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld world)) {
            return;
        }
        BlockPos pos = companion.getBlockPos();
        BiomeDetector.BiomeCategory biome = BiomeDetector.detectBiome(world, pos);
        WeatherBehaviorPolicy.WeatherType weather = WeatherBehaviorPolicy.detect(world);
        int lightLevel = world.getLightLevel(LightType.BLOCK, pos);
        boolean submerged = UnderwaterBehaviorPolicy.isSubmerged(companion);
        List<String> statuses = collectStatuses(world, pos, companion.getWorld().getTimeOfDay());
        companion.getMemorySystem().recordEnvironmentSnapshot(
            EnvironmentStatusBuilder.build(biome, weather, companion.getWorld().getTimeOfDay(), pos.getY()),
            companion.getWorld().getTime(),
            pos
        );
        for (String status : statuses) {
            companion.getMemorySystem().recordEnvironmentStatus(status, companion.getWorld().getTime(), pos);
        }
        for (String recommendation : EnvironmentGearRecommender.recommend(biome, submerged, DarknessDetector.shouldPlaceTorch(lightLevel))) {
            if (!recommendation.isBlank()) {
                companion.getMemorySystem().recordEnvironmentStatus(recommendation, companion.getWorld().getTime(), pos);
            }
        }
        for (String recommendation : EnvironmentGearRecommender.recommendGear(
            biome.name().toLowerCase(Locale.ROOT),
            weather.name().toLowerCase(Locale.ROOT),
            !TimeOfDayPolicy.isDaytime(companion.getWorld().getTimeOfDay())
        )) {
            if (!recommendation.isBlank()) {
                companion.getMemorySystem().recordEnvironmentStatus(recommendation, companion.getWorld().getTime(), pos);
            }
        }
    }

    public static int simulateTemperature(String biomeId, long worldTimeTicks, int altitude) {
        String normalizedBiome = biomeId == null ? "" : biomeId.toLowerCase(Locale.ROOT);
        int baseTemperature;
        if (normalizedBiome.contains("desert") || normalizedBiome.contains("badlands")) {
            baseTemperature = 40;
        } else if (normalizedBiome.contains("snow") || normalizedBiome.contains("frozen") || normalizedBiome.contains("ice")) {
            baseTemperature = -2;
        } else if (normalizedBiome.contains("nether")) {
            baseTemperature = 8;
        } else if (normalizedBiome.contains("jungle")) {
            baseTemperature = 30;
        } else {
            baseTemperature = 20;
        }
        if (!TimeOfDayPolicy.isDaytime(worldTimeTicks)) {
            baseTemperature -= 6;
        } else if (Math.floorMod(worldTimeTicks, 24000L) > TimeOfDayPolicy.DAY_MIDPOINT) {
            baseTemperature += 2;
        }
        baseTemperature -= Math.max(0, altitude / 10) * ALTITUDE_TEMP_DROP_PER_10;
        return baseTemperature;
    }

    public static String getTemperatureBehavior(int temperature) {
        if (temperature >= TEMP_HOT_THRESHOLD) {
            return HOT_BEHAVIOR;
        }
        if (temperature <= TEMP_COLD_THRESHOLD) {
            return COLD_BEHAVIOR;
        }
        return COMFORTABLE_BEHAVIOR;
    }
}
