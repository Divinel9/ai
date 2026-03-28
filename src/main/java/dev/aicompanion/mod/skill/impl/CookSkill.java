package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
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
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.entity.CampfireBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Map;

/**
 * Finds a campfire, places raw food on it, waits for cooking (600 ticks = 30 seconds),
 * then collects the cooked result.
 */
public final class CookSkill implements Skill {
    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_HEIGHT = 4;
    private static final double REACH_SQ = 6.25D;
    private static final int CAMPFIRE_COOK_TICKS = 600;
    private static final int SESSION_TIMEOUT = 800;

    private static final Map<Item, Item> COOK_RECIPES = Map.of(
        Items.BEEF, Items.COOKED_BEEF,
        Items.PORKCHOP, Items.COOKED_PORKCHOP,
        Items.CHICKEN, Items.COOKED_CHICKEN,
        Items.MUTTON, Items.COOKED_MUTTON,
        Items.RABBIT, Items.COOKED_RABBIT,
        Items.COD, Items.COOKED_COD,
        Items.SALMON, Items.COOKED_SALMON,
        Items.POTATO, Items.BAKED_POTATO,
        Items.KELP, Items.DRIED_KELP
    );

    private static final List<Item> COOKABLE_ORDER = List.of(
        Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON,
        Items.RABBIT, Items.COD, Items.SALMON, Items.POTATO, Items.KELP
    );

    private final String targetFood;
    private BlockPos campfirePos;
    private State state = State.FIND_CAMPFIRE;
    private long cookStartTick;
    private Item cookingItem;
    private int ticksElapsed;

    private enum State {
        FIND_CAMPFIRE, APPROACH, PLACE_FOOD, WAIT, COLLECT
    }

    public CookSkill(String food) {
        this.targetFood = food == null ? "" : food;
    }

    @Override
    public String name() { return "cook"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("cook")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        this.ticksElapsed++;
        if (this.ticksElapsed > SESSION_TIMEOUT) {
            return SkillResult.failed(FailureCode.TIMEOUT, "cook_timeout", true);
        }

        return switch (this.state) {
            case FIND_CAMPFIRE -> {
                this.campfirePos = findCampfire(companion, serverWorld);
                if (this.campfirePos == null) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_campfire_found", true);
                }
                this.state = State.APPROACH;
                yield SkillResult.running("found campfire", 0.1f);
            }
            case APPROACH -> {
                double distSq = companion.squaredDistanceTo(
                    campfirePos.getX() + 0.5, campfirePos.getY(), campfirePos.getZ() + 0.5);
                if (distSq > REACH_SQ) {
                    companion.getNavigation().startMovingTo(
                        campfirePos.getX() + 0.5, campfirePos.getY(), campfirePos.getZ() + 0.5, 1.0);
                    yield SkillResult.running("moving to campfire", 0.2f);
                }
                companion.getNavigation().stop();
                this.state = State.PLACE_FOOD;
                yield SkillResult.running("at campfire", 0.3f);
            }
            case PLACE_FOOD -> {
                InventoryController inv = companion.getInventoryController();
                if (inv == null) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
                }
                this.cookingItem = findCookableItem(inv);
                if (this.cookingItem == null) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_cookable_food", true);
                }
                if (!inv.consume(this.cookingItem, 1)) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "consume_failed", false);
                }
                // Register food visually on the campfire block entity
                if (serverWorld.getBlockEntity(campfirePos) instanceof CampfireBlockEntity campfireBE) {
                    campfireBE.addItem(serverWorld, companion, new ItemStack(this.cookingItem, 1));
                }
                companion.swingHand(Hand.MAIN_HAND);
                this.cookStartTick = serverWorld.getTime();
                this.state = State.WAIT;
                String itemId = Registries.ITEM.getId(this.cookingItem).getPath();
                dev.aicompanion.mod.AiCompanionMod.LOGGER.info(
                    "[COOK] Food placed on campfire at {}", campfirePos.toShortString());
                yield SkillResult.running("placed " + itemId + " on campfire", 0.4f);
            }
            case WAIT -> {
                // Verify campfire still exists and is lit
                BlockState bs = serverWorld.getBlockState(campfirePos);
                if (!(bs.getBlock() instanceof CampfireBlock)) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "campfire_destroyed", true);
                }
                if (bs.contains(CampfireBlock.LIT) && !bs.get(CampfireBlock.LIT)) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "campfire_not_lit", true);
                }

                long elapsed = serverWorld.getTime() - this.cookStartTick;
                if (elapsed >= CAMPFIRE_COOK_TICKS) {
                    this.state = State.COLLECT;
                    yield SkillResult.running("cooking done, collecting", 0.9f);
                }
                int pct = (int) (elapsed * 100 / CAMPFIRE_COOK_TICKS);
                yield SkillResult.running("cooking " + pct + "%", 0.4f + 0.5f * elapsed / CAMPFIRE_COOK_TICKS);
            }
            case COLLECT -> {
                Item result = COOK_RECIPES.get(this.cookingItem);
                if (result == null) result = this.cookingItem;
                InventoryController inv = companion.getInventoryController();
                if (inv == null) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
                }
                inv.add(new ItemStack(result, 1));
                companion.swingHand(Hand.MAIN_HAND);
                String resultId = Registries.ITEM.getId(result).getPath();
                yield SkillResult.success("cooked " + resultId);
            }
        };
    }

    @Override
    public void cancel() {
        this.campfirePos = null;
        this.cookingItem = null;
        this.state = State.FIND_CAMPFIRE;
        this.cookStartTick = 0;
        this.ticksElapsed = 0;
    }

    private Item findCookableItem(InventoryController inv) {
        // If a specific food was requested, try that first
        if (!this.targetFood.isEmpty()) {
            for (Item item : COOKABLE_ORDER) {
                String id = Registries.ITEM.getId(item).getPath();
                if (id.contains(this.targetFood) || this.targetFood.contains(id)) {
                    if (inv.getCount(item) > 0) return item;
                }
            }
        }
        // Otherwise pick any cookable item
        for (Item item : COOKABLE_ORDER) {
            if (inv.getCount(item) > 0) return item;
        }
        return null;
    }

    private BlockPos findCampfire(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-SCAN_RADIUS, -SCAN_HEIGHT, -SCAN_RADIUS),
                center.add(SCAN_RADIUS, SCAN_HEIGHT, SCAN_RADIUS))) {
            BlockState bs = world.getBlockState(pos);
            if (bs.isOf(Blocks.CAMPFIRE) || bs.isOf(Blocks.SOUL_CAMPFIRE)) {
                if (bs.contains(CampfireBlock.LIT) && bs.get(CampfireBlock.LIT)) {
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
}
