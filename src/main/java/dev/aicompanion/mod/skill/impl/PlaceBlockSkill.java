package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class PlaceBlockSkill implements Skill {
    private static final double REACH_DISTANCE_SQ = 6.25D;

    private final String blockId;
    private final BlockPos targetPos;

    public PlaceBlockSkill(String blockId, int x, int y, int z) {
        this.blockId = blockId;
        this.targetPos = new BlockPos(x, y, z);
    }

    @Override
    public String name() {
        return "place_block";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("place_block")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.PROTECTED_BLOCK)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        // 1. 목표 위치까지 이동
        double distSq = companion.squaredDistanceTo(
            this.targetPos.getX() + 0.5,
            this.targetPos.getY(),
            this.targetPos.getZ() + 0.5
        );
        if (distSq > REACH_DISTANCE_SQ) {
            companion.getNavigation().startMovingTo(
                this.targetPos.getX() + 0.5,
                this.targetPos.getY(),
                this.targetPos.getZ() + 0.5,
                1.0
            );
            return SkillResult.running("moving to placement pos");
        }

        // 2. 블록 찾기
        Block block = Registries.BLOCK.get(Identifier.of("minecraft", this.blockId));
        if (block == Blocks.AIR) {
            return SkillResult.failed("unknown_block: " + this.blockId);
        }

        // 3. 배치
        BlockState currentState = serverWorld.getBlockState(this.targetPos);
        if (!currentState.isAir() && !currentState.isLiquid()) {
            return SkillResult.failed("pos_occupied");
        }

        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.setBlockState(this.targetPos, block.getDefaultState());
        return SkillResult.success("placed " + this.blockId + " at " + this.targetPos.toShortString());
    }
}
