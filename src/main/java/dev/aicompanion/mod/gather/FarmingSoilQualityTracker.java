package dev.aicompanion.mod.gather;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingSoilQualityTracker {
    static final double QUALITY_DECAY_PER_HARVEST = 0.02D;
    static final double FALLOW_RECOVERY_PER_DAY = 0.05D;
    static final double COMPOST_BOOST = 0.15D;
    static final double MAX_QUALITY = 1.0D;
    static final int SOIL_QUALITY_MAX_SCORE = 100;
    private static final int WATER_SCORE_MAX = 35;
    private static final int LIGHT_SCORE_MAX = 25;
    private static final int FARMLAND_SCORE = 28;
    private static final int MOISTURE_SCORE = 15;

    int assessSoilQuality(BlockPos pos, ServerWorld world) {
        if (pos == null || world == null) {
            return 0;
        }
        int nearbyWater = countNearbyWater(pos, world);
        int lightLevel = world.getLightLevel(pos.up());
        boolean farmland = world.getBlockState(pos).isOf(Blocks.FARMLAND);
        boolean hydrated = farmland && world.getBlockState(pos).contains(net.minecraft.state.property.Properties.MOISTURE)
            && world.getBlockState(pos).get(net.minecraft.state.property.Properties.MOISTURE) > 0;
        return scoreFromSignals(nearbyWater, lightLevel, farmland, hydrated);
    }

    int scoreFromSignals(int nearbyWaterSources, int lightLevel, boolean farmland, boolean hydrated) {
        int waterScore = Math.min(WATER_SCORE_MAX, Math.max(0, nearbyWaterSources) * 7);
        int lightScore = Math.min(LIGHT_SCORE_MAX, Math.max(0, lightLevel) * 2);
        int farmlandScore = farmland ? FARMLAND_SCORE : 0;
        int moistureScore = hydrated ? MOISTURE_SCORE : 0;
        return Math.min(SOIL_QUALITY_MAX_SCORE, waterScore + lightScore + farmlandScore + moistureScore);
    }

    double decay(double currentQuality, int harvestCount) {
        return clamp(currentQuality - (Math.max(0, harvestCount) * QUALITY_DECAY_PER_HARVEST));
    }

    double recover(double currentQuality, int fallowDays) {
        return clamp(currentQuality + (Math.max(0, fallowDays) * FALLOW_RECOVERY_PER_DAY));
    }

    double applyCompost(double currentQuality) {
        return clamp(currentQuality + COMPOST_BOOST);
    }

    private double clamp(double quality) {
        return Math.max(0.0D, Math.min(MAX_QUALITY, quality));
    }

    private int countNearbyWater(BlockPos pos, ServerWorld world) {
        int count = 0;
        for (BlockPos cursor : BlockPos.iterate(pos.add(-4, -1, -4), pos.add(4, 1, 4))) {
            if (world.getFluidState(cursor).isStill() && world.getFluidState(cursor).isIn(net.minecraft.registry.tag.FluidTags.WATER)) {
                count++;
            }
        }
        return count;
    }
}
