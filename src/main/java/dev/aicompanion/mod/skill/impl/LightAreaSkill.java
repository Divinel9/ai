package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.gather.InventoryController;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;

/**
 * 어두운 곳에 횃불 설치 스킬.
 * - 바닥 횃불 + 벽 횃불 지원 (from AutoTorchPlacer)
 * - BLOCK + SKY 양쪽 조명 체크 (from LightLevelAnalyzer)
 * - 스폰 위험 영역 우선 (from LightLevelMonitor dark spots)
 * - 영혼 횃불 근처 탐지 (from AutoTorchPlacer)
 */
public final class LightAreaSkill implements Skill {
    private static final int SCAN_RADIUS = 12;
    private static final int DARK_THRESHOLD = 7;
    private static final int SPAWN_DANGER_LIGHT = 0;
    private static final int TORCH_SPACING = 8;
    private static final double REACH_SQ = 6.25D;
    private static final int TORCH_LIGHT_THRESHOLD = 5;

    private int placed;
    private BlockPos currentTarget;
    private BlockState torchState;

    @Override
    public String name() { return "light_area"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("light_area")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: ctx.targetPos() can provide a specific area center to light
        // The skill already scans around companion position, so delegate
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // Check inventory for torches before proceeding
        InventoryController inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory_controller", false);
        }
        int torchCount = inv.getCount(Items.TORCH) + inv.getCount(Items.SOUL_TORCH);
        if (torchCount <= 0 && this.placed == 0) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no torches in inventory", true);
        }
        if (torchCount <= 0) {
            return SkillResult.success("out of torches, placed " + this.placed);
        }

        // 어두운 곳 찾기
        if (this.currentTarget == null) {
            PlacementResult result = findBestPlacement(companion, serverWorld);
            if (result == null) {
                return this.placed > 0
                    ? SkillResult.success("placed " + this.placed + " torches")
                    : SkillResult.failed(FailureCode.PRECONDITION_FAILED, "area_already_lit", false);
            }
            this.currentTarget = result.pos;
            this.torchState = result.state;
        }

        // 이동
        double distSq = companion.squaredDistanceTo(currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5, 1.0);
            return SkillResult.running("moving to dark spot", Math.min(0.99f, (float) this.placed / Math.max(1, torchCount + this.placed)));
        }

        // 횃불 설치 — 인벤토리에서 횃불 소모
        if (serverWorld.getBlockState(this.currentTarget).isAir()) {
            InventoryController invCtrl = companion.getInventoryController();
            if (invCtrl == null) {
                return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory_controller", false);
            }
            boolean consumed = invCtrl.consume(Items.TORCH, 1);
            if (!consumed) {
                consumed = invCtrl.consume(Items.SOUL_TORCH, 1);
            }
            if (!consumed) {
                return this.placed > 0
                    ? SkillResult.success("out of torches, placed " + this.placed)
                    : SkillResult.failed(FailureCode.NO_ITEM, "no torches in inventory", true);
            }
            companion.swingHand(Hand.MAIN_HAND);
            serverWorld.setBlockState(this.currentTarget, this.torchState != null ? this.torchState : Blocks.TORCH.getDefaultState());
            this.placed++;
        }
        this.currentTarget = null;
        this.torchState = null;

        return SkillResult.running("lighting area " + this.placed, Math.min(0.99f, (float) this.placed / Math.max(1, torchCount + this.placed)));
    }

    /**
     * Find the best torch placement - supports both floor and wall torches (from AutoTorchPlacer).
     */
    private PlacementResult findBestPlacement(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        PlacementResult best = null;
        int bestScore = 0;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 3) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 3) {
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos ground = center.add(dx, dy, dz);
                    BlockPos placePos = ground.up();

                    int blockLight = world.getLightLevel(LightType.BLOCK, placePos);
                    if (blockLight >= DARK_THRESHOLD) continue;

                    // Check torch spacing (includes soul torches from AutoTorchPlacer)
                    if (hasTorchNearby(world, placePos, TORCH_SPACING)) continue;

                    // Try floor placement first
                    PlacementResult floorResult = tryFloorPlacement(world, placePos, ground, blockLight);
                    if (floorResult != null) {
                        int score = scorePosition(world, placePos, ground, blockLight);
                        if (score > bestScore) {
                            bestScore = score;
                            best = floorResult;
                        }
                        continue;
                    }

                    // Try wall placement (from AutoTorchPlacer)
                    PlacementResult wallResult = tryWallPlacement(world, placePos, blockLight);
                    if (wallResult != null) {
                        int score = scorePosition(world, placePos, ground, blockLight) - 1; // slight preference for floor
                        if (score > bestScore) {
                            bestScore = score;
                            best = wallResult;
                        }
                    }
                }
            }
        }
        return best;
    }

    private PlacementResult tryFloorPlacement(ServerWorld world, BlockPos placePos, BlockPos ground, int blockLight) {
        if (!world.getBlockState(placePos).isAir()) return null;
        if (!world.getBlockState(ground).isOpaqueFullCube()) return null;
        return new PlacementResult(placePos, Blocks.TORCH.getDefaultState());
    }

    /**
     * Wall torch placement (from AutoTorchPlacer.resolveWallPlacement).
     */
    private PlacementResult tryWallPlacement(ServerWorld world, BlockPos candidate, int blockLight) {
        if (!world.getBlockState(candidate).isAir()) return null;
        for (Direction facing : Direction.Type.HORIZONTAL) {
            BlockPos supportPos = candidate.offset(facing.getOpposite());
            BlockState supportState = world.getBlockState(supportPos);
            if (!supportState.isSolidBlock(world, supportPos)) continue;
            BlockState wallTorch = Blocks.WALL_TORCH.getDefaultState();
            if (wallTorch.contains(Properties.HORIZONTAL_FACING)) {
                wallTorch = wallTorch.with(Properties.HORIZONTAL_FACING, facing);
            }
            return new PlacementResult(candidate, wallTorch);
        }
        return null;
    }

    /**
     * Score position priority (from LightLevelAnalyzer + LightLevelMonitor logic).
     */
    private int scorePosition(ServerWorld world, BlockPos placePos, BlockPos ground, int blockLight) {
        int score = (DARK_THRESHOLD - blockLight);
        // Spawn danger zones get highest priority
        if (blockLight <= SPAWN_DANGER_LIGHT && world.getBlockState(ground).isSolidBlock(world, ground)) {
            score += 10;
        }
        // Indoor/cave bonus (sky light also dark)
        int skyLight = world.getLightLevel(LightType.SKY, placePos);
        if (skyLight < DARK_THRESHOLD) {
            score += 3;
        }
        return score;
    }

    private boolean hasTorchNearby(ServerWorld world, BlockPos pos, int spacing) {
        int halfSpacing = spacing / 2;
        for (int dx = -halfSpacing; dx <= halfSpacing; dx++) {
            for (int dz = -halfSpacing; dz <= halfSpacing; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos check = pos.add(dx, dy, dz);
                    var block = world.getBlockState(check).getBlock();
                    if (block == Blocks.TORCH || block == Blocks.WALL_TORCH
                        || block == Blocks.SOUL_TORCH || block == Blocks.SOUL_WALL_TORCH) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public void cancel() {
        this.placed = 0;
        this.currentTarget = null;
        this.torchState = null;
    }

    private record PlacementResult(BlockPos pos, BlockState state) {}
}
