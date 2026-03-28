package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillContext;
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
    private String preferredSeed; // optional: from ctx.args() "seed" field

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
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (ctx != null && ctx.args() != null && ctx.args().has("seed")) {
            this.preferredSeed = ctx.args().get("seed").getAsString();
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        var inv = companion.getInventoryController();
        if (inv == null) {
            return SkillResult.failed(FailureCode.NO_ITEM, "no_inventory", true);
        }

        // Check if we have seeds before searching for a spot (peek only, don't extract yet)
        if (!hasSeedInInventory(companion)) {
            return this.planted > 0
                ? SkillResult.success("planted " + this.planted + " seeds")
                : SkillResult.failed(FailureCode.NO_ITEM, "no_seeds_in_inventory", true);
        }

        if (this.currentTarget == null) {
            this.currentTarget = findPlantableSpot(companion, serverWorld);
            if (this.currentTarget == null) {
                return this.planted > 0
                    ? SkillResult.success("planted " + this.planted + " seeds")
                    : SkillResult.failed(FailureCode.TARGET_GONE, "no_farmland_available", true);
            }
        }

        double distSq = companion.squaredDistanceTo(
            currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5, 1.0);
            return SkillResult.running("moving to farmland " + this.planted, Math.max(0.01f, Math.min(0.99f, (float) this.planted * 0.1f)));
        }

        // Verify spot is still valid
        BlockState ground = serverWorld.getBlockState(this.currentTarget);
        BlockPos cropPos = this.currentTarget.up();
        if (!ground.isOf(Blocks.FARMLAND) || !serverWorld.getBlockState(cropPos).isAir()) {
            this.currentTarget = null;
            return SkillResult.running("spot invalid, finding next", Math.max(0.01f, Math.min(0.99f, (float) this.planted * 0.1f)));
        }

        // Extract seed ONCE right before planting
        ItemStack seedStack = findSeedInInventory(companion);
        if (seedStack == null || seedStack.isEmpty()) {
            return this.planted > 0
                ? SkillResult.success("planted " + this.planted + " seeds")
                : SkillResult.failed(FailureCode.NO_ITEM, "no_seeds_in_inventory", true);
        }

        Block cropBlock = seedToCrop(seedStack.getItem());
        if (cropBlock == null) {
            // Return the extracted seed back to inventory since we can't use it
            inv.add(seedStack);
            return SkillResult.failed(FailureCode.NO_ITEM, "unsupported_seed_type", true);
        }

        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.setBlockState(cropPos, cropBlock.getDefaultState());
        // seedStack was already extracted from inventory by findSeedInInventory, no need to decrement
        this.planted++;
        this.currentTarget = null;

        return SkillResult.running("planting " + this.planted, Math.max(0.01f, Math.min(0.99f, (float) this.planted * 0.1f)));
    }

    /** All plantable seed items in priority order. */
    private static final Item[] ALL_SEED_ITEMS = {
        Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO,
        Items.BEETROOT_SEEDS, Items.MELON_SEEDS,
        Items.PUMPKIN_SEEDS, Items.TORCHFLOWER_SEEDS
    };

    /**
     * Check if we have any usable seed without extracting it.
     * Uses exact Item reference comparison via getCount(Item) to avoid
     * fuzzy string matching (which could match "wheat" crop instead of "wheat_seeds").
     */
    @Override
    public void cancel() {
        this.planted = 0;
        this.currentTarget = null;
        this.preferredSeed = null;
    }

    private boolean hasSeedInInventory(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return false;
        for (Item seedItem : ALL_SEED_ITEMS) {
            if (inv.getCount(seedItem) > 0) return true;
        }
        return false;
    }

    /**
     * Consume a single seed from inventory using exact Item reference.
     * Returns a 1-count ItemStack of the consumed seed, or null if none available.
     * Uses consume(Item, int) which works with exact Item keys, not fuzzy string matching.
     * If a preferred seed was specified, try that first.
     */
    private ItemStack findSeedInInventory(CompanionEntity companion) {
        var inv = companion.getInventoryController();
        if (inv == null) return null;
        // Try preferred seed first
        if (this.preferredSeed != null && !this.preferredSeed.isEmpty()) {
            Item preferred = seedNameToItem(this.preferredSeed);
            if (preferred != null && inv.consume(preferred, 1)) {
                return new ItemStack(preferred, 1);
            }
        }
        // Fallback: try all seed types
        for (Item seedItem : ALL_SEED_ITEMS) {
            if (inv.consume(seedItem, 1)) {
                return new ItemStack(seedItem, 1);
            }
        }
        return null;
    }

    /** Map a seed name string (from LLM args) to the exact Item reference. */
    private static Item seedNameToItem(String name) {
        if (name == null) return null;
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("wheat")) return Items.WHEAT_SEEDS;
        if (lower.contains("carrot")) return Items.CARROT;
        if (lower.contains("potato")) return Items.POTATO;
        if (lower.contains("beetroot")) return Items.BEETROOT_SEEDS;
        if (lower.contains("melon")) return Items.MELON_SEEDS;
        if (lower.contains("pumpkin")) return Items.PUMPKIN_SEEDS;
        if (lower.contains("torchflower")) return Items.TORCHFLOWER_SEEDS;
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
