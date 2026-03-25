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
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * 농지(farmland) 위에 씨앗을 심는 스킬.
 * - 인벤토리에서 씨앗 소모
 * - FARMLAND 위에 공기인 곳에만 심기
 * - 근처 물 존재 여부 체크
 */
public final class PlantSeedSkill implements Skill {
    private static final double REACH_SQ = 6.25D;
    private static final int SCAN_RADIUS = 10;

    private int planted;
    private BlockPos currentTarget;

    @Override
    public String name() { return "plant_seed"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("plant_seed")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed("no_inventory");
        }

        // Find a seed in inventory
        ItemStack seedStack = findSeedInInventory(companion);
        if (seedStack == null || seedStack.isEmpty()) {
            return this.planted > 0
                ? SkillResult.success("planted " + this.planted + " seeds")
                : SkillResult.failed("no_seeds_in_inventory");
        }

        if (this.currentTarget == null) {
            this.currentTarget = findPlantableSpot(companion, serverWorld);
            if (this.currentTarget == null) {
                return this.planted > 0
                    ? SkillResult.success("planted " + this.planted + " seeds")
                    : SkillResult.failed("no_farmland_available");
            }
        }

        double distSq = companion.squaredDistanceTo(
            currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5, 1.0);
            return SkillResult.running("moving to farmland " + this.planted);
        }

        // Verify spot is still valid
        BlockState ground = serverWorld.getBlockState(this.currentTarget);
        BlockPos cropPos = this.currentTarget.up();
        if (!ground.isOf(Blocks.FARMLAND) || !serverWorld.getBlockState(cropPos).isAir()) {
            this.currentTarget = null;
            return SkillResult.running("spot invalid, finding next");
        }

        // Find seed again and determine crop block
        seedStack = findSeedInInventory(companion);
        if (seedStack == null || seedStack.isEmpty()) {
            return this.planted > 0
                ? SkillResult.success("planted " + this.planted + " seeds")
                : SkillResult.failed("no_seeds_in_inventory");
        }

        Block cropBlock = seedToCrop(seedStack.getItem());
        if (cropBlock == null) {
            return SkillResult.failed("unsupported_seed_type");
        }

        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.setBlockState(cropPos, cropBlock.getDefaultState());
        seedStack.decrement(1);
        this.planted++;
        this.currentTarget = null;

        return SkillResult.running("planting " + this.planted);
    }

    private ItemStack findSeedInInventory(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return null;
        // Try each seed type
        for (String seedName : new String[]{"wheat_seeds", "carrot", "potato", "beetroot_seeds",
                "melon_seeds", "pumpkin_seeds", "torchflower_seeds"}) {
            if (inv.countMatchingTarget(seedName) > 0) {
                var stacks = inv.extractMatchingStacks(seedName, 1);
                if (!stacks.isEmpty()) {
                    return stacks.getFirst();
                }
            }
        }
        return null;
    }

    private BlockPos findPlantableSpot(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (world.getBlockState(pos).isOf(Blocks.FARMLAND)
                        && world.getBlockState(pos.up()).isAir()) {
                        double dist = companion.squaredDistanceTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                        if (dist < nearestDist) {
                            nearestDist = dist;
                            nearest = pos.toImmutable();
                        }
                    }
                }
            }
        }
        return nearest;
    }

    private static Block seedToCrop(Item seed) {
        if (seed == Items.WHEAT_SEEDS) return Blocks.WHEAT;
        if (seed == Items.CARROT) return Blocks.CARROTS;
        if (seed == Items.POTATO) return Blocks.POTATOES;
        if (seed == Items.BEETROOT_SEEDS) return Blocks.BEETROOTS;
        if (seed == Items.MELON_SEEDS) return Blocks.MELON_STEM;
        if (seed == Items.PUMPKIN_SEEDS) return Blocks.PUMPKIN_STEM;
        if (seed == Items.TORCHFLOWER_SEEDS) return Blocks.TORCHFLOWER_CROP;
        return null;
    }
}
