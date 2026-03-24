package dev.aicompanion.mod.task.auto;

import java.util.List;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoResourceOpportunity {
    public static final int OPPORTUNITY_DETOUR_MAX = 10;

    public Optional<ResourceOpportunity> detectOpportunity(dev.aicompanion.mod.entity.CompanionEntity companion, ServerWorld world, int radius) {
        if (companion == null || world == null) {
            return Optional.empty();
        }
        BlockPos center = companion.getBlockPos();
        int safeRadius = Math.max(1, radius);
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockPos pos = center.add(x, y, z);
                    BlockState state = world.getBlockState(pos);
                    String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
                    Optional<ResourceOpportunity> opportunity = detectOpportunity(List.of(new ResourceSample(blockId, Math.abs(x) + Math.abs(z), pos)));
                    if (opportunity.isPresent()) {
                        return opportunity;
                    }
                }
            }
        }
        return Optional.empty();
    }

    Optional<ResourceOpportunity> detectOpportunity(List<ResourceSample> samples) {
        if (samples == null) {
            return Optional.empty();
        }
        return samples.stream()
            .filter(sample -> sample != null && sample.detourCost() <= OPPORTUNITY_DETOUR_MAX)
            .filter(sample -> sample.resourceId().contains("ore") || sample.resourceId().contains("coal"))
            .findFirst()
            .map(sample -> new ResourceOpportunity(sample.resourceId(), sample.pos(), sample.detourCost()));
    }

    record ResourceSample(String resourceId, int detourCost, BlockPos pos) {
        ResourceSample {
            resourceId = resourceId == null ? "" : resourceId;
            detourCost = Math.max(0, detourCost);
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        }
    }

    public record ResourceOpportunity(String resourceId, BlockPos pos, int detourCost) {
        public ResourceOpportunity {
            resourceId = resourceId == null || resourceId.isBlank() ? "resource" : resourceId;
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            detourCost = Math.max(0, detourCost);
        }
    }
}
