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
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Finds an anvil, approaches, and repairs the currently equipped mainhand item.
 * Reduces damage on the item; requires XP levels for the repair cost.
 */
public final class RepairSkill implements Skill {
    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_HEIGHT = 4;
    private static final double REACH_SQ = 4.0D;
    private static final int ANVIL_MAX_COST = 39;
    private static final int SESSION_TIMEOUT = 600;

    private BlockPos anvilPos;
    private State state = State.FIND_ANVIL;
    private int ticksElapsed;

    private enum State {
        FIND_ANVIL, APPROACH, REPAIR
    }

    @Override
    public String name() { return "repair"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("repair")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: if ctx has a target position for the anvil, use it
        if (ctx != null && ctx.hasTargetPos() && this.anvilPos == null && this.state == State.FIND_ANVIL) {
            this.anvilPos = ctx.targetPos();
            this.state = State.APPROACH;
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        this.ticksElapsed++;
        if (this.ticksElapsed > SESSION_TIMEOUT) {
            return SkillResult.failed(FailureCode.TIMEOUT, "repair_timeout", true);
        }

        return switch (this.state) {
            case FIND_ANVIL -> {
                this.anvilPos = findAnvil(companion, serverWorld);
                if (this.anvilPos == null) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "no_anvil_found", true);
                }
                this.state = State.APPROACH;
                yield SkillResult.running("found anvil", 0.1f);
            }
            case APPROACH -> {
                double distSq = companion.squaredDistanceTo(
                    anvilPos.getX() + 0.5, anvilPos.getY(), anvilPos.getZ() + 0.5);
                if (distSq > REACH_SQ) {
                    companion.getNavigation().startMovingTo(
                        anvilPos.getX() + 0.5, anvilPos.getY(), anvilPos.getZ() + 0.5, 1.0);
                    yield SkillResult.running("moving to anvil", 0.3f);
                }
                companion.getNavigation().stop();
                this.state = State.REPAIR;
                yield SkillResult.running("at anvil", 0.6f);
            }
            case REPAIR -> {
                ItemStack mainhand = companion.getEquippedStack(EquipmentSlot.MAINHAND);
                if (mainhand.isEmpty()) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_item_equipped", true);
                }

                int damage = mainhand.getDamage();
                int maxDamage = mainhand.getMaxDamage();
                if (maxDamage <= 0 || damage <= 0) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "item_not_damageable_or_undamaged", false);
                }

                String itemId = Registries.ITEM.getId(mainhand.getItem()).getPath();
                int cost = Math.min(ANVIL_MAX_COST, Math.max(1, damage / 50 + 2));
                if (companion.getExperienceSystem() == null) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_experience_system", false);
                }
                int xpLevel = companion.getExperienceSystem().getLevel();

                if (cost > xpLevel) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "insufficient_xp: need=" + cost + " have=" + xpLevel, false);
                }

                companion.getLookControl().lookAt(
                    anvilPos.getX() + 0.5, anvilPos.getY() + 1.0, anvilPos.getZ() + 0.5);
                companion.swingHand(Hand.MAIN_HAND);

                // Deduct XP cost
                companion.getExperienceSystem().spendLevels(cost);

                // Repair the item: restore half the damage
                int repairAmount = Math.max(1, damage / 2);
                mainhand.setDamage(Math.max(0, damage - repairAmount));

                yield SkillResult.success("repaired " + itemId + " (restored " + repairAmount + " durability, cost=" + cost + " levels)");
            }
        };
    }

    @Override
    public void cancel() {
        this.anvilPos = null;
        this.state = State.FIND_ANVIL;
        this.ticksElapsed = 0;
    }

    private BlockPos findAnvil(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-SCAN_RADIUS, -SCAN_HEIGHT, -SCAN_RADIUS),
                center.add(SCAN_RADIUS, SCAN_HEIGHT, SCAN_RADIUS))) {
            BlockState bs = world.getBlockState(pos);
            if (isAnvil(bs)) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    private static boolean isAnvil(BlockState state) {
        return state.isOf(Blocks.ANVIL)
            || state.isOf(Blocks.CHIPPED_ANVIL)
            || state.isOf(Blocks.DAMAGED_ANVIL);
    }
}
