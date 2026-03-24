package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.scanner.LightLevelMonitor;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class AutoTorchPlacer {
    public static final int TORCH_LIGHT_THRESHOLD = 5;
    private static final int TORCH_SCAN_RADIUS = 8;
    private static final int MIN_EXISTING_TORCH_DISTANCE = 6;
    private static final int MAX_CANDIDATE_ANCHORS = 48;

    public record TorchPlacement(BlockPos pos, BlockState state, int lightLevel, String mode) {
        public TorchPlacement {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            state = state == null ? Blocks.TORCH.getDefaultState() : state;
            lightLevel = Math.max(0, lightLevel);
            mode = mode == null ? "floor" : mode;
        }
    }

    public Optional<BlockPos> findTorchPlacement(CompanionEntity companion, ServerWorld world) {
        BlockPos anchorPos = companion == null ? null : companion.getBlockPos();
        return findTorchPlacementDetailed(companion, world, anchorPos, MIN_EXISTING_TORCH_DISTANCE)
            .map(TorchPlacement::pos);
    }

    public Optional<TorchPlacement> findTorchPlacementDetailed(CompanionEntity companion, ServerWorld world, BlockPos anchorPos, int minimumSpacing) {
        if (companion == null || world == null || anchorPos == null) {
            return Optional.empty();
        }
        LightLevelMonitor.LightReport report = new LightLevelMonitor().monitorArea(world, anchorPos, TORCH_SCAN_RADIUS);
        List<BlockPos> anchors = new ArrayList<>();
        anchors.add(anchorPos.toImmutable());
        for (BlockPos darkSpot : report.darkSpots()) {
            anchors.add(darkSpot.toImmutable());
        }
        anchors = anchors.stream()
            .distinct()
            .sorted((left, right) -> {
                int leftLight = world.getLightLevel(left);
                int rightLight = world.getLightLevel(right);
                if (leftLight != rightLight) {
                    return Integer.compare(leftLight, rightLight);
                }
                return Double.compare(left.getSquaredDistance(anchorPos), right.getSquaredDistance(anchorPos));
            })
            .limit(MAX_CANDIDATE_ANCHORS)
            .toList();
        int safeSpacing = Math.max(1, minimumSpacing);
        for (BlockPos focus : anchors) {
            TorchPlacement placement = evaluatePlacement(world, focus, anchorPos, safeSpacing);
            if (placement != null) {
                return Optional.of(placement);
            }
        }
        return Optional.empty();
    }

    private TorchPlacement evaluatePlacement(ServerWorld world, BlockPos focus, BlockPos anchorPos, int minimumSpacing) {
        for (BlockPos candidate : candidatePositions(focus, anchorPos)) {
            if (world.getLightLevel(candidate) > TORCH_LIGHT_THRESHOLD || hasNearbyTorch(world, candidate, minimumSpacing)) {
                continue;
            }
            TorchPlacement floorPlacement = resolveFloorPlacement(world, candidate);
            if (floorPlacement != null) {
                return floorPlacement;
            }
            TorchPlacement wallPlacement = resolveWallPlacement(world, candidate);
            if (wallPlacement != null) {
                return wallPlacement;
            }
        }
        return null;
    }

    private List<BlockPos> candidatePositions(BlockPos focus, BlockPos anchorPos) {
        LinkedHashSet<BlockPos> ordered = new LinkedHashSet<>();
        ordered.add(focus.toImmutable());
        ordered.add(focus.up().toImmutable());
        for (Direction direction : Direction.Type.HORIZONTAL) {
            ordered.add(focus.offset(direction).toImmutable());
            ordered.add(focus.offset(direction).up().toImmutable());
        }
        if (!focus.equals(anchorPos)) {
            ordered.add(anchorPos.toImmutable());
            ordered.add(anchorPos.up().toImmutable());
        }
        return List.copyOf(ordered);
    }

    private TorchPlacement resolveFloorPlacement(ServerWorld world, BlockPos candidate) {
        BlockState candidateState = world.getBlockState(candidate);
        if (candidateState == null || !candidateState.isAir()) {
            return null;
        }
        BlockPos belowPos = candidate.down();
        BlockState belowState = world.getBlockState(belowPos);
        if (belowState == null || !belowState.isSolidBlock(world, belowPos)) {
            return null;
        }
        return new TorchPlacement(candidate, Blocks.TORCH.getDefaultState(), world.getLightLevel(candidate), "floor");
    }

    private TorchPlacement resolveWallPlacement(ServerWorld world, BlockPos candidate) {
        BlockState candidateWallState = world.getBlockState(candidate);
        if (candidateWallState == null || !candidateWallState.isAir()) {
            return null;
        }
        for (Direction facing : Direction.Type.HORIZONTAL) {
            BlockPos supportPos = candidate.offset(facing.getOpposite());
            BlockState supportState = world.getBlockState(supportPos);
            if (supportState == null || !supportState.isSolidBlock(world, supportPos)) {
                continue;
            }
            BlockState wallTorch = Blocks.WALL_TORCH.getDefaultState();
            if (wallTorch.contains(Properties.HORIZONTAL_FACING)) {
                wallTorch = wallTorch.with(Properties.HORIZONTAL_FACING, facing);
            }
            return new TorchPlacement(candidate, wallTorch, world.getLightLevel(candidate), "wall");
        }
        return null;
    }

    private boolean hasNearbyTorch(ServerWorld world, BlockPos candidate, int minimumSpacing) {
        for (int dx = -minimumSpacing; dx <= minimumSpacing; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -minimumSpacing; dz <= minimumSpacing; dz++) {
                    BlockPos cursor = candidate.add(dx, dy, dz);
                    BlockState state = world.getBlockState(cursor);
                    if (state != null && (state.isOf(Blocks.TORCH)
                        || state.isOf(Blocks.WALL_TORCH)
                        || state.isOf(Blocks.SOUL_TORCH)
                        || state.isOf(Blocks.SOUL_WALL_TORCH))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
