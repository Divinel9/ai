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
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * 영역을 파는(채굴하는) 스킬.
 * - 주변 블록을 순차적으로 파괴
 * - 점진적 채굴 (miningProgress → 1.0에 도달하면 파괴)
 * - 크랙 애니메이션 표시
 * - 용암/낙하 위험 체크
 * - 드롭 아이템 인벤토리에 수집
 * - 도구 내구도 감소
 */
public final class DigAreaSkill implements Skill {
    private static final double REACH_SQ = 6.25D;
    private static final int SEARCH_RADIUS = 8;
    private static final int SEARCH_VERTICAL = 4;
    private static final int BREAK_STAGES = 10;

    private BlockPos currentMiningPos;
    private double miningProgress;
    private int minedCount;

    @Override
    public String name() { return "dig_area"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("dig_area")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(2400)
            .preconditions(Precondition.lifecycleReady(), Precondition.hasFreeSlots(1))
            .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH, FailureCode.TOOL_BROKEN, FailureCode.INVENTORY_FULL, FailureCode.PROTECTED_BLOCK)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        var inv = companion.getInventoryController();

        // Find next target if needed
        if (this.currentMiningPos == null) {
            this.currentMiningPos = findDigTarget(companion, serverWorld);
            if (this.currentMiningPos == null) {
                return this.minedCount > 0
                    ? SkillResult.success("mined " + this.minedCount + " blocks")
                    : SkillResult.failed("no_blocks_to_mine");
            }
            this.miningProgress = 0.0D;
        }

        // Check block still exists
        BlockState state = serverWorld.getBlockState(this.currentMiningPos);
        if (state.isAir()) {
            this.currentMiningPos = null;
            return SkillResult.running("block gone, finding next");
        }

        // Safety: check for adjacent lava
        if (hasAdjacentLava(serverWorld, this.currentMiningPos)) {
            this.currentMiningPos = null;
            return SkillResult.running("lava nearby, skipping");
        }

        // Safety: check for fall danger below
        if (hasFallDanger(serverWorld, this.currentMiningPos)) {
            this.currentMiningPos = null;
            return SkillResult.running("fall danger, skipping");
        }

        // Inventory full check
        if (inv != null && inv.estimatedFreeCapacity() <= 0) {
            cancelCrack(companion, serverWorld);
            return SkillResult.success("mined " + this.minedCount + " blocks (inventory full)");
        }

        // Move closer if needed
        double distSq = companion.squaredDistanceTo(
            this.currentMiningPos.getX() + 0.5, this.currentMiningPos.getY() + 0.5, this.currentMiningPos.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                this.currentMiningPos.getX() + 0.5, this.currentMiningPos.getY(),
                this.currentMiningPos.getZ() + 0.5, 1.0);
            return SkillResult.running("approaching block");
        }

        // Progressive mining
        double delta = calcMiningDelta(state, serverWorld);
        if (delta <= 0.0D) {
            this.currentMiningPos = null;
            return SkillResult.running("unbreakable block, skipping");
        }

        this.miningProgress += delta;
        companion.swingHand(Hand.MAIN_HAND);
        companion.getLookControl().lookAt(
            this.currentMiningPos.getX() + 0.5,
            this.currentMiningPos.getY() + 0.5,
            this.currentMiningPos.getZ() + 0.5);

        // Crack animation
        int crackStage = Math.min((int) Math.floor(this.miningProgress * BREAK_STAGES), BREAK_STAGES - 1);
        serverWorld.setBlockBreakingInfo(companion.getId(), this.currentMiningPos, Math.max(0, crackStage));

        if (this.miningProgress >= 1.0D) {
            // Block broken - collect drops
            List<ItemStack> drops = Block.getDroppedStacks(
                state, serverWorld, this.currentMiningPos,
                serverWorld.getBlockEntity(this.currentMiningPos),
                companion, companion.getMainHandStack());

            serverWorld.setBlockBreakingInfo(companion.getId(), this.currentMiningPos, -1);
            companion.swingHand(Hand.MAIN_HAND);
            serverWorld.breakBlock(this.currentMiningPos, false, companion);

            if (inv != null) {
                for (ItemStack drop : drops) {
                    inv.add(drop);
                }
            }

            // Tool durability
            ItemStack tool = companion.getMainHandStack();
            if (!tool.isEmpty() && tool.isDamageable()) {
                tool.damage(1, companion, EquipmentSlot.MAINHAND);
                if (tool.isEmpty()) {
                    companion.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                }
            }

            this.minedCount++;
            this.currentMiningPos = null;
            this.miningProgress = 0.0D;
            return SkillResult.running("mined block (total: " + this.minedCount + ")");
        }

        return SkillResult.running("mining " + crackStage + "/" + (BREAK_STAGES - 1));
    }

    @Override
    public void cancel() {
        this.currentMiningPos = null;
        this.miningProgress = 0.0D;
    }

    private BlockPos findDigTarget(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                for (int dy = -SEARCH_VERTICAL; dy <= SEARCH_VERTICAL; dy++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);
                    if (state.isAir() || isUnbreakable(state)) continue;
                    // Skip bedrock, water, lava
                    if (state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.WATER) || state.isOf(Blocks.LAVA)) continue;

                    double dist = center.getSquaredDistance(pos);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = pos.toImmutable();
                    }
                }
            }
        }
        return best;
    }

    private boolean isUnbreakable(BlockState state) {
        return state.getHardness(null, BlockPos.ORIGIN) < 0;
    }

    private double calcMiningDelta(BlockState state, ServerWorld world) {
        float hardness = state.getHardness(world, this.currentMiningPos);
        if (hardness < 0) return 0.0D;
        if (hardness == 0) return 1.0D;
        return 1.0D / (hardness * 30.0D);
    }

    private boolean hasAdjacentLava(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos.north()).isOf(Blocks.LAVA)
            || world.getBlockState(pos.south()).isOf(Blocks.LAVA)
            || world.getBlockState(pos.east()).isOf(Blocks.LAVA)
            || world.getBlockState(pos.west()).isOf(Blocks.LAVA)
            || world.getBlockState(pos.down()).isOf(Blocks.LAVA);
    }

    private boolean hasFallDanger(ServerWorld world, BlockPos pos) {
        BlockPos below = pos.down();
        if (!world.getBlockState(below).isAir()) return false;
        int airCount = 0;
        BlockPos check = below;
        for (int i = 0; i < 5; i++) {
            if (world.getBlockState(check).isAir()) {
                airCount++;
                check = check.down();
            } else break;
        }
        return airCount >= 3;
    }

    private void cancelCrack(CompanionEntity companion, ServerWorld world) {
        if (this.currentMiningPos != null) {
            world.setBlockBreakingInfo(companion.getId(), this.currentMiningPos, -1);
        }
        this.currentMiningPos = null;
        this.miningProgress = 0.0D;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Debris cleanup capability (ported from AnimalPenCleaner)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Scan an area for vegetation debris (tall grass, ferns, dead bushes).
     * Useful for cleaning animal pens or preparing build sites.
     * (Ported from AnimalPenCleaner.assessCleanliness)
     *
     * @param areaMin corner of the area to scan
     * @param areaMax opposite corner
     * @param world the server world
     * @return list of debris block positions
     */
    public static List<BlockPos> findDebris(BlockPos areaMin, BlockPos areaMax, ServerWorld world) {
        List<BlockPos> debris = new ArrayList<>();
        if (areaMin == null || areaMax == null || world == null) return debris;
        for (BlockPos pos : BlockPos.iterate(areaMin, areaMax)) {
            BlockState state = world.getBlockState(pos);
            if (isDebris(state)) {
                debris.add(pos.toImmutable());
            }
        }
        return debris;
    }

    /**
     * Check if a block state is considered debris (vegetation clutter).
     */
    public static boolean isDebris(BlockState state) {
        if (state == null) return false;
        return state.isOf(Blocks.SHORT_GRASS)
            || state.isOf(Blocks.TALL_GRASS)
            || state.isOf(Blocks.FERN)
            || state.isOf(Blocks.LARGE_FERN)
            || state.isOf(Blocks.DEAD_BUSH);
    }

    /**
     * Plan debris cleanup: returns the number of debris and max actions to take.
     */
    public static int[] planDebrisCleanup(List<BlockPos> debris) {
        int count = debris == null ? 0 : debris.size();
        return new int[]{ count, Math.min(count, 16) };
    }
}
