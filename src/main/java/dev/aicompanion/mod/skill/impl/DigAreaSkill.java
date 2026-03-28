package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.worldmodel.ManipulationEngine;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Digs a configured area or tunnel.
 *
 * <p>Fixes applied:
 * <ul>
 *   <li>Supports structured dig plans via ctx.args(): length/width/height/direction</li>
 *   <li>"일자굴" can now become width=1, height=2, forward tunnel instead of hard-coded nearest-block scan</li>
 *   <li>Falls back to the old local-area scan when no explicit plan args are present</li>
 * </ul>
 */
public final class DigAreaSkill implements Skill {
    private static final double REACH_SQ = 6.25D;   // 2.5 blocks
    private static final double APPROACH_SQ = 16.0D; // 4 blocks — start navigating if further
    private static final int SEARCH_RADIUS = 8;
    private static final int SEARCH_VERTICAL = 4;
    private static final int BREAK_STAGES = 10;
    private static final int NAV_STUCK_THRESHOLD = 60; // ticks before skipping unreachable block

    private final List<BlockPos> plannedTargets = new ArrayList<>();
    private boolean planInitialized;
    private BlockPos currentMiningPos;
    private double miningProgress;
    private int minedCount;
    private int navStuckTicks;

    @Override
    public String name() {
        return "dig_area";
    }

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
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        ensureDigPlan(companion, ctx);
        var inv = companion.getInventoryController();

        if (this.currentMiningPos == null) {
            this.currentMiningPos = findDigTarget(companion, serverWorld);
            if (this.currentMiningPos == null) {
                return this.minedCount > 0
                    ? SkillResult.success("mined " + this.minedCount + " blocks")
                    : SkillResult.failed(FailureCode.TARGET_GONE, "no_blocks_to_mine", true);
            }
            this.miningProgress = 0.0D;
        }

        BlockState state = serverWorld.getBlockState(this.currentMiningPos);
        if (state.isAir()) {
            this.currentMiningPos = null;
            return SkillResult.running("block gone, finding next", 0.4f);
        }

        if (hasAdjacentLava(serverWorld, this.currentMiningPos)) {
            this.currentMiningPos = null;
            return SkillResult.running("lava nearby, skipping", 0.4f);
        }

        if (hasFallDanger(serverWorld, this.currentMiningPos)) {
            this.currentMiningPos = null;
            return SkillResult.running("fall danger, skipping", 0.4f);
        }

        if (inv != null && inv.estimatedFreeCapacity() <= 0) {
            cancelCrack(companion, serverWorld);
            return SkillResult.success("mined " + this.minedCount + " blocks (inventory full)");
        }

        double distSq = companion.squaredDistanceTo(
            this.currentMiningPos.getX() + 0.5,
            this.currentMiningPos.getY() + 0.5,
            this.currentMiningPos.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            this.navStuckTicks++;
            if (this.navStuckTicks > NAV_STUCK_THRESHOLD) {
                // Can't reach this block — skip it
                this.navStuckTicks = 0;
                this.currentMiningPos = null;
                return SkillResult.running("block unreachable, skipping", 0.4f);
            }
            companion.getNavigation().startMovingTo(
                this.currentMiningPos.getX() + 0.5,
                this.currentMiningPos.getY(),
                this.currentMiningPos.getZ() + 0.5,
                1.0
            );
            return SkillResult.running("approaching block", 0.3f);
        }
        this.navStuckTicks = 0;

        // Auto-equip best tool for this block (ManipulationEngine preferred)
        ManipulationEngine manipEngine = getManipulationEngine(companion);
        if (manipEngine != null) {
            manipEngine.autoEquipBestTool(companion, state);
        } else {
            autoEquipBestTool(companion, state);
        }

        double delta = calcMiningDelta(companion, state, serverWorld);
        if (delta <= 0.0D) {
            this.currentMiningPos = null;
            return SkillResult.running("unbreakable block, skipping", 0.4f);
        }

        this.miningProgress += delta;
        companion.swingHand(Hand.MAIN_HAND);
        companion.getLookControl().lookAt(
            this.currentMiningPos.getX() + 0.5,
            this.currentMiningPos.getY() + 0.5,
            this.currentMiningPos.getZ() + 0.5);

        int crackStage = Math.min((int) Math.floor(this.miningProgress * BREAK_STAGES), BREAK_STAGES - 1);
        serverWorld.setBlockBreakingInfo(companion.getId(), this.currentMiningPos, Math.max(0, crackStage));

        if (this.miningProgress >= 1.0D) {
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
            return SkillResult.running("mined block (total: " + this.minedCount + ")", 0.7f);
        }

        return SkillResult.running("mining " + crackStage + "/" + (BREAK_STAGES - 1), (float) this.miningProgress);
    }

    @Override
    public void cancel() {
        this.currentMiningPos = null;
        this.miningProgress = 0.0D;
        this.plannedTargets.clear();
        this.planInitialized = false;
        this.navStuckTicks = 0;
        this.minedCount = 0;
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

    private void ensureDigPlan(CompanionEntity companion, SkillContext ctx) {
        if (this.planInitialized) {
            return;
        }
        this.planInitialized = true;
        if (ctx == null || ctx.args() == null) {
            return;
        }

        JsonObject args = ctx.args();
        int length = getInt(args, "length", getInt(args, "depth", 0));
        int width = getInt(args, "width", 0);
        int height = getInt(args, "height", 0);

        if (length <= 0 && width <= 0 && height <= 0) {
            return;
        }

        int finalLength = Math.max(1, length);
        int finalWidth = Math.max(1, width);
        int finalHeight = Math.max(1, height == 0 ? 2 : height);
        Direction forward = parseDirection(companion, getString(args, "direction", "forward"));
        Direction side = forward.rotateYClockwise();
        BlockPos origin = companion.getBlockPos().offset(forward);

        int widthOffsetMin = -(finalWidth / 2);
        int widthOffsetMax = widthOffsetMin + finalWidth - 1;

        // First pass: try horizontal tunnel (feet level + up)
        for (int step = 0; step < finalLength; step++) {
            BlockPos segmentBase = origin.offset(forward, step);
            for (int h = 0; h < finalHeight; h++) {
                for (int w = widthOffsetMin; w <= widthOffsetMax; w++) {
                    BlockPos pos = segmentBase.up(h).offset(side, w);
                    this.plannedTargets.add(pos.toImmutable());
                }
            }
        }

        // If all planned targets are air (open field), switch to digging downward
        ServerWorld world = companion.getWorld() instanceof ServerWorld sw ? sw : null;
        if (world != null) {
            boolean allAir = true;
            for (BlockPos pos : this.plannedTargets) {
                if (!world.getBlockState(pos).isAir()) {
                    allAir = false;
                    break;
                }
            }
            if (allAir) {
                this.plannedTargets.clear();
                BlockPos downOrigin = companion.getBlockPos().down();
                for (int step = 0; step < finalLength; step++) {
                    BlockPos segmentBase = downOrigin.offset(forward, step);
                    for (int h = 0; h < finalHeight; h++) {
                        for (int w = widthOffsetMin; w <= widthOffsetMax; w++) {
                            BlockPos pos = segmentBase.down(h).offset(side, w);
                            this.plannedTargets.add(pos.toImmutable());
                        }
                    }
                }
            }
        }
    }

    private Direction parseDirection(CompanionEntity companion, String raw) {
        if (raw == null || raw.isBlank() || "forward".equalsIgnoreCase(raw)) {
            return companion.getHorizontalFacing();
        }
        return switch (raw.toLowerCase(java.util.Locale.ROOT)) {
            case "north", "북", "북쪽" -> Direction.NORTH;
            case "south", "남", "남쪽" -> Direction.SOUTH;
            case "east", "동", "동쪽" -> Direction.EAST;
            case "west", "서", "서쪽" -> Direction.WEST;
            default -> companion.getHorizontalFacing();
        };
    }

    private BlockPos findDigTarget(CompanionEntity companion, ServerWorld world) {
        if (!this.plannedTargets.isEmpty()) {
            Iterator<BlockPos> iterator = this.plannedTargets.iterator();
            while (iterator.hasNext()) {
                BlockPos pos = iterator.next();
                iterator.remove(); // always remove — we'll mine it or skip it
                BlockState state = world.getBlockState(pos);
                if (state.isAir() || isUnbreakable(state) || state.isOf(Blocks.BEDROCK)
                    || state.isOf(Blocks.WATER) || state.isOf(Blocks.LAVA)) {
                    continue;
                }
                return pos.toImmutable();
            }
            return null;
        }

        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                for (int dy = -SEARCH_VERTICAL; dy <= SEARCH_VERTICAL; dy++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);
                    if (state.isAir() || isUnbreakable(state)) {
                        continue;
                    }
                    if (state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.WATER) || state.isOf(Blocks.LAVA)) {
                        continue;
                    }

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

    /**
     * Auto-equip the best tool for the target block from companion inventory.
     * Uses TagResolver for tag-based tool type detection, then picks best by speed.
     */
    private void autoEquipBestTool(CompanionEntity companion, BlockState state) {
        if (state == null || state.isAir()) return;
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        // Already holding a suitable tool?
        if (!mainHand.isEmpty() && mainHand.isSuitableFor(state)) {
            return;
        }

        // Use TagResolver to determine required tool class
        Class<? extends MiningToolItem> requiredClass = dev.aicompanion.mod.data.TagResolver.requiredToolClass(state);

        var inventory = companion.getCompanionInventory();
        if (inventory == null) return;
        int bestSlot = -1;
        float bestSpeed = mainHand.isEmpty() ? 1.0f : mainHand.getMiningSpeedMultiplier(state);

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof MiningToolItem) {
                // If we know the required class, prefer tools of that class
                if (requiredClass != null && !requiredClass.isInstance(stack.getItem())) continue;
                float speed = stack.getMiningSpeedMultiplier(state);
                if (speed > bestSpeed) {
                    bestSpeed = speed;
                    bestSlot = slot;
                }
            }
        }

        // If no matching tool of the required class, try any tool with good speed
        if (bestSlot < 0 && requiredClass != null) {
            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (stack.isEmpty()) continue;
                if (stack.getItem() instanceof MiningToolItem) {
                    float speed = stack.getMiningSpeedMultiplier(state);
                    if (speed > bestSpeed) {
                        bestSpeed = speed;
                        bestSlot = slot;
                    }
                }
            }
        }

        if (bestSlot < 0) return;

        // Stash current hand item
        if (!mainHand.isEmpty()) {
            var inv = companion.getInventoryController();
            if (inv != null) inv.returnStack(mainHand.copy());
        }
        // Equip
        ItemStack toolStack = inventory.getStack(bestSlot).copy();
        inventory.setStack(bestSlot, ItemStack.EMPTY);
        companion.equipStack(EquipmentSlot.MAINHAND, toolStack);
    }

    private double calcMiningDelta(CompanionEntity companion, BlockState state, ServerWorld world) {
        float hardness = state.getHardness(world, this.currentMiningPos);
        if (hardness < 0) return 0.0D;
        if (hardness == 0) return 1.0D;
        ItemStack tool = companion.getMainHandStack();
        double speed = tool.isEmpty() ? 1.0D : tool.getMiningSpeedMultiplier(state);
        if (!tool.isEmpty() && tool.hasEnchantments()) {
            speed += 1.0D;
        }
        boolean canHarvest = !state.isToolRequired() || (!tool.isEmpty() && tool.isSuitableFor(state));
        return speed / hardness / (canHarvest ? 30.0D : 100.0D);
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
            } else {
                break;
            }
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

    private int getInt(JsonObject args, String key, int fallback) {
        return args.has(key) ? args.get(key).getAsInt() : fallback;
    }

    private String getString(JsonObject args, String key, String fallback) {
        return args.has(key) ? args.get(key).getAsString() : fallback;
    }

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

    public static boolean isDebris(BlockState state) {
        if (state == null) return false;
        return state.isOf(Blocks.SHORT_GRASS)
            || state.isOf(Blocks.TALL_GRASS)
            || state.isOf(Blocks.FERN)
            || state.isOf(Blocks.LARGE_FERN)
            || state.isOf(Blocks.DEAD_BUSH);
    }

    public static int[] planDebrisCleanup(List<BlockPos> debris) {
        int count = debris == null ? 0 : debris.size();
        return new int[]{count, Math.min(count, 16)};
    }
}
