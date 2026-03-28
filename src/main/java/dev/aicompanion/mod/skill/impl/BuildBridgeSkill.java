package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * Detects a gap ahead of the companion and places blocks to bridge it.
 * Uses cobblestone, dirt, cobbled deepslate, or netherrack from inventory.
 * Bridges up to maxLength blocks forward in the companion's facing direction.
 */
public final class BuildBridgeSkill implements Skill {
    private static final int MAX_BRIDGE_LENGTH = 8;
    private static final int BUILD_COOLDOWN_TICKS = 5;

    private final int maxLength;
    private int blocksPlaced;
    private int ticksSincePlace;
    private Direction facing;

    public BuildBridgeSkill(int length) {
        this.maxLength = length > 0 ? Math.min(length, MAX_BRIDGE_LENGTH) : MAX_BRIDGE_LENGTH;
    }

    public BuildBridgeSkill() {
        this(MAX_BRIDGE_LENGTH);
    }

    @Override
    public String name() { return "build_bridge"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("build_bridge")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.NO_ITEM, FailureCode.STUCK)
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

        // Resolve max length from ctx.args if present
        int resolvedMaxLength = this.maxLength;
        JsonObject args = ctx.args();
        if (args != null && args.has("length")) {
            int ctxLength = args.get("length").getAsInt();
            if (ctxLength > 0) {
                resolvedMaxLength = Math.min(ctxLength, MAX_BRIDGE_LENGTH);
            }
        }

        // Resolve facing direction from ctx.args or companion facing
        if (this.facing == null) {
            if (args != null && args.has("direction")) {
                String dirStr = args.get("direction").getAsString().toLowerCase();
                this.facing = switch (dirStr) {
                    case "north" -> Direction.NORTH;
                    case "south" -> Direction.SOUTH;
                    case "east" -> Direction.EAST;
                    case "west" -> Direction.WEST;
                    default -> companion.getHorizontalFacing();
                };
            } else {
                this.facing = companion.getHorizontalFacing();
            }
        }

        if (this.blocksPlaced >= resolvedMaxLength) {
            return SkillResult.success("bridge complete: placed " + this.blocksPlaced + " blocks");
        }

        // Cooldown between placements
        if (this.ticksSincePlace > 0) {
            this.ticksSincePlace--;
            return SkillResult.running("bridge: placed " + this.blocksPlaced + "/" + resolvedMaxLength + " (cooldown)", (float) this.blocksPlaced / this.maxLength);
        }

        // Determine next position to bridge
        BlockPos companionPos = companion.getBlockPos();
        BlockPos ahead = companionPos.offset(this.facing, this.blocksPlaced + 1);
        BlockPos placePos = ahead.down();

        // Check if there's actually a gap
        if (!serverWorld.getBlockState(placePos).isAir()) {
            // No gap here; if ahead is also solid, the bridge might be done
            if (!serverWorld.getBlockState(ahead).isAir()) {
                return SkillResult.success("bridge complete: " + this.blocksPlaced + " blocks (solid ground reached)");
            }
            // Move forward, block already below
            this.blocksPlaced++;
            return SkillResult.running("bridge: skipped solid block " + this.blocksPlaced + "/" + resolvedMaxLength, (float) this.blocksPlaced / this.maxLength);
        }

        // Find bridge material
        ItemStack material = findBridgeMaterial(companion);
        if (material == null || material.isEmpty()) {
            if (this.blocksPlaced > 0) {
                return SkillResult.success("bridge partial: " + this.blocksPlaced + " blocks (out of materials)");
            }
            return SkillResult.failed(FailureCode.NO_ITEM, "no_bridge_material (need cobblestone, dirt, etc.)", true);
        }

        BlockState placeState = materialToBlockState(material);
        if (placeState == null) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "invalid_material", false);
        }

        // Look at placement position
        companion.getLookControl().lookAt(placePos.getX() + 0.5, placePos.getY() + 0.5, placePos.getZ() + 0.5);

        serverWorld.setBlockState(placePos, placeState);
        material.decrement(1);
        this.blocksPlaced++;
        this.ticksSincePlace = BUILD_COOLDOWN_TICKS;
        companion.swingHand(Hand.MAIN_HAND);

        if (this.blocksPlaced >= resolvedMaxLength) {
            return SkillResult.success("bridge complete: placed " + this.blocksPlaced + " blocks");
        }
        return SkillResult.running("bridge: placed " + this.blocksPlaced + "/" + resolvedMaxLength, (float) this.blocksPlaced / this.maxLength);
    }

    @Override
    public void cancel() {
        this.blocksPlaced = 0;
        this.ticksSincePlace = 0;
        this.facing = null;
    }

    private ItemStack findBridgeMaterial(CompanionEntity companion) {
        var inv = companion.getCompanionInventory();
        if (inv == null) return null;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty()) continue;
            if (stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.DIRT)
                || stack.isOf(Items.COBBLED_DEEPSLATE) || stack.isOf(Items.NETHERRACK)
                || stack.isOf(Items.STONE) || stack.isOf(Items.DEEPSLATE)) {
                return stack;
            }
        }
        return null;
    }

    private BlockState materialToBlockState(ItemStack stack) {
        if (stack.isOf(Items.COBBLESTONE)) return Blocks.COBBLESTONE.getDefaultState();
        if (stack.isOf(Items.DIRT)) return Blocks.DIRT.getDefaultState();
        if (stack.isOf(Items.COBBLED_DEEPSLATE)) return Blocks.COBBLED_DEEPSLATE.getDefaultState();
        if (stack.isOf(Items.NETHERRACK)) return Blocks.NETHERRACK.getDefaultState();
        if (stack.isOf(Items.STONE)) return Blocks.STONE.getDefaultState();
        if (stack.isOf(Items.DEEPSLATE)) return Blocks.DEEPSLATE.getDefaultState();
        return null;
    }
}
