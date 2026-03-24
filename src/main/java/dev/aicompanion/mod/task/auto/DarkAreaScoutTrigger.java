package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.observation.scanner.LightLevelMonitor;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class DarkAreaScoutTrigger {
    public static final int DARK_AREA_THRESHOLD = 4;

    public Optional<BlockPos> findDarkArea(ServerWorld world, BlockPos center, int radius) {
        LightLevelMonitor.LightReport report = new LightLevelMonitor().monitorArea(world, center, radius);
        return findDarkArea(report);
    }

    Optional<BlockPos> findDarkArea(LightLevelMonitor.LightReport report) {
        if (report == null) {
            return Optional.empty();
        }
        return report.darkSpots().stream().findFirst();
    }
}
