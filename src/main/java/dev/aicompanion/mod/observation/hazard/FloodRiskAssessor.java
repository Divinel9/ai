package dev.aicompanion.mod.observation.hazard;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class FloodRiskAssessor {
    public static final double FLOOD_RISK_HIGH = 0.6D;
    private static final double WATER_SOURCE_WEIGHT = 0.04D;
    private static final double RAIN_MULTIPLIER = 1.5D;
    private static final double RIVER_BIOME_BONUS = 0.3D;
    private final dev.aicompanion.mod.observation.scanner.WeatherForecast weatherForecast = new dev.aicompanion.mod.observation.scanner.WeatherForecast();

    public double assessFloodRisk(ServerWorld world, BlockPos pos, int radius) {
        if (world == null || pos == null) {
            return 0.0D;
        }
        int safeRadius = Math.max(1, radius);
        int waterBlocks = 0;
        double slopeSamples = 0.0D;
        int samples = 0;
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                BlockPos sample = pos.add(dx, 0, dz);
                BlockState state = world.getBlockState(sample);
                if (state.isOf(Blocks.WATER)) {
                    waterBlocks++;
                }
                int groundY = topSolidY(world, sample);
                samples++;
                if (groundY < pos.getY()) {
                    slopeSamples += Math.min(1.0D, (pos.getY() - groundY) / 4.0D);
                }
            }
        }
        double slopeRisk = samples <= 0 ? 0.0D : slopeSamples / samples;
        String biomeId = world.getBiome(pos).getKey().map(key -> key.getValue().getPath()).orElse("unknown");
        dev.aicompanion.mod.observation.scanner.WeatherForecast.ForecastData forecast = this.weatherForecast.forecast(world);
        boolean wetWeather = "rain".equals(forecast.currentWeather())
            || "thunder".equals(forecast.currentWeather())
            || (("rain".equals(forecast.nextWeather()) || "thunder".equals(forecast.nextWeather()))
            && forecast.ticksUntilChange() <= dev.aicompanion.mod.observation.scanner.WeatherForecast.FORECAST_UPDATE_INTERVAL_TICKS);
        return assessFloodRiskDouble(waterBlocks, slopeRisk, wetWeather, biomeId.contains("river"));
    }

    static double assessFloodRisk(int nearbyWaterBlocks, int lowerGroundCount, int radius) {
        int safeRadius = Math.max(1, radius);
        int diameter = (safeRadius * 2) + 1;
        double terrainRatio = lowerGroundCount / (double) Math.max(1, diameter * diameter);
        return new FloodRiskAssessor().assessFloodRiskDouble(nearbyWaterBlocks, terrainRatio, false, false);
    }

    public double assessFloodRiskDouble(int nearbyWaterBlocks, double slopeRisk, boolean raining, boolean riverBiome) {
        double waterRisk = Math.min(1.0D, nearbyWaterBlocks * WATER_SOURCE_WEIGHT);
        double terrainRisk = Math.max(0.0D, Math.min(1.0D, slopeRisk));
        double combined = (waterRisk * 0.6D) + (terrainRisk * 0.4D);
        if (raining) {
            combined *= RAIN_MULTIPLIER;
        }
        if (riverBiome) {
            combined += RIVER_BIOME_BONUS;
        }
        return Math.max(0.0D, Math.min(1.0D, combined));
    }

    public String summarize(ServerWorld world, BlockPos pos, int radius) {
        String currentWeather = world == null ? "clear" : this.weatherForecast.forecast(world).currentWeather();
        return "observation:flood_risk:level="
            + String.format(java.util.Locale.ROOT, "%.2f", assessFloodRisk(world, pos, radius))
            + ":weather=" + currentWeather;
    }

    private static int topSolidY(ServerWorld world, BlockPos pos) {
        for (int dy = 3; dy >= -4; dy--) {
            BlockPos sample = pos.up(dy);
            if (world.getBlockState(sample).blocksMovement()) {
                return sample.getY();
            }
        }
        return pos.getY();
    }
}
