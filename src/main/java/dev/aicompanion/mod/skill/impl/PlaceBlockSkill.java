package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.worldmodel.ManipulationEngine;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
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
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: read block type and position from ctx when constructor had defaults
        if (ctx != null) {
            String ctxBlock = this.blockId;
            BlockPos ctxPos = this.targetPos;

            if (ctx.args().has("block")) {
                ctxBlock = ctx.args().get("block").getAsString();
            } else if (ctx.itemId() != null && !ctx.itemId().isBlank()) {
                ctxBlock = ctx.itemId();
            }

            if (ctx.hasTargetPos()) {
                ctxPos = ctx.targetPos();
            } else if (ctx.args().has("x") && ctx.args().has("y") && ctx.args().has("z")) {
                ctxPos = new BlockPos(
                    ctx.args().get("x").getAsInt(),
                    ctx.args().get("y").getAsInt(),
                    ctx.args().get("z").getAsInt()
                );
            }

            // If ctx provided different values, create a new skill instance
            if (!ctxBlock.equals(this.blockId) || !ctxPos.equals(this.targetPos)) {
                return new PlaceBlockSkill(ctxBlock, ctxPos.getX(), ctxPos.getY(), ctxPos.getZ()).tick(companion);
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // 1. 목표 위치 ADJACENT로 이동 (블록 위에 서지 않도록)
        ManipulationEngine engine = getManipulationEngine(companion);
        BlockPos navTarget = engine != null
            ? engine.findPlacementAnchor(serverWorld, this.targetPos, companion)
            : findAdjacentStandPos(serverWorld, this.targetPos);
        double distSq = companion.squaredDistanceTo(
            navTarget.getX() + 0.5,
            navTarget.getY(),
            navTarget.getZ() + 0.5
        );
        if (distSq > REACH_DISTANCE_SQ) {
            companion.getNavigation().startMovingTo(
                navTarget.getX() + 0.5,
                navTarget.getY(),
                navTarget.getZ() + 0.5,
                1.0
            );
            return SkillResult.running("moving to placement pos", 0.3f);
        }

        // 2. 블록 찾기
        Block block = Registries.BLOCK.get(Identifier.of("minecraft", this.blockId));
        if (block == Blocks.AIR) {
            return SkillResult.failed(FailureCode.NO_ITEM, "unknown_block: " + this.blockId, false);
        }

        // 3. 배치
        BlockState currentState = serverWorld.getBlockState(this.targetPos);
        if (!currentState.isAir() && !currentState.isLiquid()) {
            return SkillResult.failed(FailureCode.PROTECTED_BLOCK, "pos_occupied", true);
        }

        // 4. Place block (ManipulationEngine preferred)
        if (engine != null) {
            if (!engine.placeBlock(companion, serverWorld, this.targetPos, block)) {
                return SkillResult.failed(FailureCode.NO_ITEM, "no_block_in_inventory: " + this.blockId, true);
            }
        } else {
            var inv = companion.getInventoryController();
            if (inv != null) {
                Item blockItem = block.asItem();
                if (blockItem != Items.AIR && inv.getCount(blockItem) <= 0) {
                    return SkillResult.failed(FailureCode.NO_ITEM, "no_block_in_inventory: " + this.blockId, true);
                }
                if (blockItem != Items.AIR) {
                    inv.consume(blockItem, 1);
                }
            }

            companion.swingHand(Hand.MAIN_HAND);
            companion.getLookControl().lookAt(
                this.targetPos.getX() + 0.5,
                this.targetPos.getY() + 0.5,
                this.targetPos.getZ() + 0.5);
            serverWorld.setBlockState(this.targetPos, block.getDefaultState());

            // 배치 확인: 실제로 블록이 배치되었는지 world state 검증
            BlockState placedState = serverWorld.getBlockState(this.targetPos);
            if (placedState.isAir()) {
                return SkillResult.failed(FailureCode.VERIFICATION_FAILED,
                        "placed but verification failed: block is still air at " + this.targetPos.toShortString(), true);
            }
        }
        return SkillResult.success("placed " + this.blockId + " at " + this.targetPos.toShortString());
    }

    /** Returns the ManipulationEngine from the companion's brain, or null if unavailable. */
    private static ManipulationEngine getManipulationEngine(CompanionEntity companion) {
        try {
            var brain = companion.getBrainV2();
            return brain != null ? brain.manipulationEngine() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Find a position adjacent to the target that the companion can stand on.
     * Avoids standing ON the target block itself.
     */
    private BlockPos findAdjacentStandPos(ServerWorld world, BlockPos target) {
        BlockPos[] candidates = {
            target.north(), target.south(), target.east(), target.west()
        };
        for (BlockPos candidate : candidates) {
            BlockState feet = world.getBlockState(candidate);
            BlockState head = world.getBlockState(candidate.up());
            BlockState ground = world.getBlockState(candidate.down());
            if (!feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement()) {
                return candidate;
            }
        }
        // Fallback: try one block below target's neighbors (for placing on walls/above)
        for (BlockPos candidate : candidates) {
            BlockPos lower = candidate.down();
            BlockState feet = world.getBlockState(lower);
            BlockState head = world.getBlockState(lower.up());
            BlockState ground = world.getBlockState(lower.down());
            if (!feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement()) {
                return lower;
            }
        }
        // Last resort: stand next to target at same Y (even if not ideal)
        return target.north();
    }
}
