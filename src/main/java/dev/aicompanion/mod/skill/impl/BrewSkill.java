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
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BrewingStandBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import java.util.Map;

/**
 * Finds a brewing stand, inserts water bottles + ingredient + fuel,
 * waits for brewing, then collects resulting potions.
 */
public final class BrewSkill implements Skill {
    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_HEIGHT = 4;
    private static final double REACH_SQ = 4.0D;
    private static final int BREWING_TIME_TICKS = 400;
    private static final int SESSION_TIMEOUT = 800;

    private static final Map<String, Item> INGREDIENT_MAP = Map.ofEntries(
        Map.entry("healing", Items.GLISTERING_MELON_SLICE),
        Map.entry("strength", Items.BLAZE_POWDER),
        Map.entry("fire_resistance", Items.MAGMA_CREAM),
        Map.entry("swiftness", Items.SUGAR),
        Map.entry("regeneration", Items.GHAST_TEAR),
        Map.entry("night_vision", Items.GOLDEN_CARROT),
        Map.entry("water_breathing", Items.PUFFERFISH),
        Map.entry("poison", Items.SPIDER_EYE),
        Map.entry("slowness", Items.FERMENTED_SPIDER_EYE),
        Map.entry("weakness", Items.FERMENTED_SPIDER_EYE)
    );

    private final String potionType;
    private BlockPos standPos;
    private State state = State.FIND_STAND;
    private long brewStartTick;
    private int ticksElapsed;

    private enum State {
        FIND_STAND, APPROACH, INSERT, WAIT, COLLECT
    }

    public BrewSkill(String potionType) {
        this.potionType = potionType == null ? "healing" : potionType.toLowerCase(Locale.ROOT);
    }

    @Override
    public String name() { return "brew"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("brew")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: read potion type from ctx if constructor had default
        if ("healing".equals(this.potionType) && ctx != null) {
            String ctxPotion = ctx.args().has("potion") ? ctx.args().get("potion").getAsString() : null;
            if (ctxPotion == null || ctxPotion.isBlank()) {
                ctxPotion = ctx.itemId();
            }
            if (ctxPotion != null && !ctxPotion.isBlank() && !ctxPotion.equals("healing")) {
                return new BrewSkill(ctxPotion).tick(companion);
            }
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
            return SkillResult.failed(FailureCode.TIMEOUT, "brew_timeout", true);
        }

        return switch (this.state) {
            case FIND_STAND -> {
                this.standPos = findBrewingStand(companion, serverWorld);
                if (this.standPos == null) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_brewing_stand_found", true);
                }
                this.state = State.APPROACH;
                yield SkillResult.running("found brewing stand", 0.1f);
            }
            case APPROACH -> {
                double distSq = companion.squaredDistanceTo(
                    standPos.getX() + 0.5, standPos.getY(), standPos.getZ() + 0.5);
                if (distSq > REACH_SQ) {
                    companion.getNavigation().startMovingTo(
                        standPos.getX() + 0.5, standPos.getY(), standPos.getZ() + 0.5, 1.0);
                    yield SkillResult.running("moving to brewing stand", 0.2f);
                }
                companion.getNavigation().stop();
                this.state = State.INSERT;
                yield SkillResult.running("at brewing stand", 0.3f);
            }
            case INSERT -> {
                BlockEntity be = serverWorld.getBlockEntity(standPos);
                if (!(be instanceof BrewingStandBlockEntity stand)) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "brewing_stand_not_accessible", true);
                }

                InventoryController inv = companion.getInventoryController();
                if (inv == null) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
                }
                Item ingredient = INGREDIENT_MAP.getOrDefault(this.potionType, Items.NETHER_WART);

                if (inv.countMatchingTarget(ingredientId(ingredient)) <= 0) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_ingredient: " + ingredientId(ingredient), true);
                }
                if (inv.countMatchingTarget("glass_bottle") <= 0
                    && inv.countMatchingTarget("potion") <= 0) {
                    yield SkillResult.failed(FailureCode.NO_ITEM, "no_bottles", true);
                }

                // Check fuel
                boolean hasFuel = stand.getStack(4).getCount() > 0;
                if (!hasFuel && inv.countMatchingTarget("blaze_powder") > 0) {
                    inv.consume(Items.BLAZE_POWDER, 1);
                    stand.setStack(4, new net.minecraft.item.ItemStack(Items.BLAZE_POWDER, 1));
                }

                // Insert bottles into slots 0-2
                for (int slot = 0; slot < 3; slot++) {
                    if (stand.getStack(slot).isEmpty()) {
                        if (inv.consume(Items.GLASS_BOTTLE, 1)) {
                            stand.setStack(slot, new net.minecraft.item.ItemStack(Items.GLASS_BOTTLE, 1));
                        }
                        break;
                    }
                }

                // Insert ingredient into slot 3
                if (stand.getStack(3).isEmpty()) {
                    inv.consume(ingredient, 1);
                    stand.setStack(3, new net.minecraft.item.ItemStack(ingredient, 1));
                }

                stand.markDirty();
                companion.swingHand(Hand.MAIN_HAND);
                this.brewStartTick = serverWorld.getTime();
                this.state = State.WAIT;
                yield SkillResult.running("brewing " + this.potionType, 0.5f);
            }
            case WAIT -> {
                long elapsed = serverWorld.getTime() - this.brewStartTick;
                if (elapsed >= BREWING_TIME_TICKS) {
                    this.state = State.COLLECT;
                    yield SkillResult.running("brewing complete, collecting", 0.9f);
                }
                int pct = (int) (elapsed * 100 / BREWING_TIME_TICKS);
                yield SkillResult.running("brewing " + this.potionType + " " + pct + "%", 0.3f + 0.6f * elapsed / BREWING_TIME_TICKS);
            }
            case COLLECT -> {
                BlockEntity be = serverWorld.getBlockEntity(standPos);
                if (!(be instanceof BrewingStandBlockEntity stand)) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "brewing_stand_disappeared", true);
                }

                int collected = 0;
                InventoryController inv = companion.getInventoryController();
                if (inv == null) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "no_inventory", false);
                }
                for (int slot = 0; slot < 3; slot++) {
                    net.minecraft.item.ItemStack potion = stand.getStack(slot);
                    if (!potion.isEmpty()) {
                        inv.add(potion.copy());
                        stand.setStack(slot, net.minecraft.item.ItemStack.EMPTY);
                        collected++;
                    }
                }
                stand.markDirty();
                companion.swingHand(Hand.MAIN_HAND);
                yield SkillResult.success("brewed " + collected + " " + this.potionType + " potion(s)");
            }
        };
    }

    @Override
    public void cancel() {
        this.standPos = null;
    }

    private BlockPos findBrewingStand(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-SCAN_RADIUS, -SCAN_HEIGHT, -SCAN_RADIUS),
                center.add(SCAN_RADIUS, SCAN_HEIGHT, SCAN_RADIUS))) {
            BlockState bs = world.getBlockState(pos);
            if (bs.isOf(Blocks.BREWING_STAND)) {
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }

    private static String ingredientId(Item item) {
        return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
    }
}
