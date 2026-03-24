package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.observation.resource.CropGrowthObserver;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class HarvestTriggerEvaluator {
    public static final int HARVEST_TRIGGER_COUNT = 10;
    public static final int HARVEST_TRIGGER_PERCENT = 60;

    public boolean shouldHarvest(ServerWorld world, BlockPos farmArea, int radius) {
        List<CropGrowthObserver.CropStatus> statuses = new CropGrowthObserver().observeCrops(world, farmArea, radius);
        return shouldHarvestStatuses(statuses);
    }

    boolean shouldHarvestStatuses(List<CropGrowthObserver.CropStatus> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return false;
        }
        long matureCount = statuses.stream().filter(CropGrowthObserver.CropStatus::mature).count();
        int maturePercent = (int) Math.round((matureCount * 100.0D) / statuses.size());
        return matureCount >= HARVEST_TRIGGER_COUNT || maturePercent >= HARVEST_TRIGGER_PERCENT;
    }

    public double triggerScore(List<CropGrowthObserver.CropStatus> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return 0.0D;
        }
        long matureCount = statuses.stream().filter(CropGrowthObserver.CropStatus::mature).count();
        double matureRatio = matureCount / (double) statuses.size();
        double countScore = Math.min(1.0D, matureCount / (double) HARVEST_TRIGGER_COUNT);
        return Math.max(matureRatio, countScore);
    }
}
