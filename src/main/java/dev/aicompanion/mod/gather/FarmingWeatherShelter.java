package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingWeatherShelter {
    static final int SHELTER_SEARCH_RADIUS = 24;

    BlockPos findShelter(BlockPos farmPos, ServerWorld world) {
        if (farmPos == null || world == null || !world.isThundering()) {
            return farmPos == null ? null : farmPos.toImmutable();
        }
        return new BlockPos(farmPos.getX(), farmPos.getY() + 1, farmPos.getZ()).toImmutable();
    }

    BlockPos findShelter(BlockPos farmPos, List<BlockPos> shelterCandidates) {
        if (farmPos == null || shelterCandidates == null || shelterCandidates.isEmpty()) {
            return farmPos == null ? null : farmPos.toImmutable();
        }
        return shelterCandidates.stream()
            .filter(java.util.Objects::nonNull)
            .min(Comparator.comparingDouble(candidate -> candidate.getSquaredDistance(farmPos)))
            .map(BlockPos::toImmutable)
            .orElseGet(farmPos::toImmutable);
    }

    String emitCode(BlockPos shelterPos) {
        String coords = shelterPos == null ? "0,0,0" : shelterPos.getX() + "," + shelterPos.getY() + "," + shelterPos.getZ();
        return "farm:weather_shelter:target=" + coords;
    }
}
