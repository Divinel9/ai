package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.observation.scanner.BaseSecurityScanner;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutonomousRepairDetector {
    public static final int REPAIR_SCAN_RADIUS = 24;
    private static final int BROKEN_LIGHT_THRESHOLD = 4;

    public List<RepairTarget> detectRepairTargets(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        List<RepairObservation> observations = new ArrayList<>();
        int safeRadius = Math.max(1, radius);
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int z = -safeRadius; z <= safeRadius; z++) {
                BlockPos pos = center.add(x, 0, z);
                BlockState state = world.getBlockState(pos);
                String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
                int blockLight = world.getLightLevel(pos);
                boolean missingSupport = state.isAir();
                observations.add(new RepairObservation(pos, blockId, missingSupport, blockLight));
            }
        }
        BaseSecurityScanner.SecurityReport securityReport = new BaseSecurityScanner().scanBase(center, safeRadius, world);
        for (BlockPos darkSpot : securityReport.darkSpots()) {
            observations.add(new RepairObservation(darkSpot, "torch", true, 0));
        }
        return detectRepairTargets(observations);
    }

    List<RepairTarget> detectRepairTargets(List<RepairObservation> observations) {
        if (observations == null || observations.isEmpty()) {
            return List.of();
        }
        List<RepairTarget> targets = new ArrayList<>();
        for (RepairObservation observation : observations) {
            if (observation == null) {
                continue;
            }
            if (observation.blockId().contains("fence") && observation.missingSupport()) {
                targets.add(new RepairTarget(observation.pos(), "fence", 2));
                continue;
            }
            if ((observation.blockId().contains("torch") || observation.blockId().contains("lantern")) && observation.lightLevel() <= BROKEN_LIGHT_THRESHOLD) {
                targets.add(new RepairTarget(observation.pos(), "lighting", 1));
                continue;
            }
            if ((observation.blockId().contains("wall") || observation.blockId().contains("plank")) && observation.missingSupport()) {
                targets.add(new RepairTarget(observation.pos(), "structure", 3));
            }
        }
        return List.copyOf(targets);
    }

    record RepairObservation(BlockPos pos, String blockId, boolean missingSupport, int lightLevel) {
        RepairObservation {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            blockId = blockId == null ? "" : blockId;
            lightLevel = Math.max(0, lightLevel);
        }
    }

    public record RepairTarget(BlockPos pos, String kind, int severity) {
        public RepairTarget {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            kind = kind == null || kind.isBlank() ? "structure" : kind;
            severity = Math.max(1, severity);
        }
    }
}
