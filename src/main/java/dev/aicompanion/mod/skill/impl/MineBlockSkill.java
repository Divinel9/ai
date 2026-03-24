package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class MineBlockSkill implements Skill {
    private static final double REACH_DISTANCE_SQ = 6.25D; // 2.5블록
    private static final int SCAN_RADIUS = 16;

    private final String blockId;
    private final int targetCount;
    private int minedCount;
    private BlockPos currentTarget;

    public MineBlockSkill(String blockId, int count) {
        this.blockId = blockId;
        this.targetCount = count;
    }

    @Override
    public String name() {
        return "mine_block";
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        // 1. 타겟 없으면 찾기
        if (this.currentTarget == null || !isTargetBlock(serverWorld, this.currentTarget)) {
            this.currentTarget = findNearestBlock(companion, serverWorld);
            if (this.currentTarget == null) {
                if (this.minedCount > 0) {
                    return SkillResult.success("mined " + this.minedCount + " (no more found)");
                }
                return SkillResult.failed("block_not_found: " + this.blockId);
            }
        }

        // 2. 타겟까지 이동
        double distSq = companion.squaredDistanceTo(
            this.currentTarget.getX() + 0.5,
            this.currentTarget.getY() + 0.5,
            this.currentTarget.getZ() + 0.5
        );
        if (distSq > REACH_DISTANCE_SQ) {
            companion.getNavigation().startMovingTo(
                this.currentTarget.getX() + 0.5,
                this.currentTarget.getY(),
                this.currentTarget.getZ() + 0.5,
                1.0
            );
            return SkillResult.running("navigating to " + this.blockId + " " + this.minedCount + "/" + this.targetCount);
        }

        // 3. 채굴
        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.breakBlock(this.currentTarget, true, companion);
        this.minedCount++;
        this.currentTarget = null;

        // 4. 목표 달성 확인
        if (this.minedCount >= this.targetCount) {
            return SkillResult.success("mined " + this.minedCount + " " + this.blockId);
        }
        return SkillResult.running("mining " + this.blockId + " " + this.minedCount + "/" + this.targetCount);
    }

    private boolean isTargetBlock(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        return id.contains(this.blockId) || this.blockId.contains(id);
    }

    private BlockPos findNearestBlock(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double nearestDistSq = Double.MAX_VALUE;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -SCAN_RADIUS / 2; dy <= SCAN_RADIUS / 2; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (isTargetBlock(world, pos)) {
                        double distSq = companion.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                        if (distSq < nearestDistSq) {
                            nearestDistSq = distSq;
                            nearest = pos;
                        }
                    }
                }
            }
        }
        return nearest;
    }
}
