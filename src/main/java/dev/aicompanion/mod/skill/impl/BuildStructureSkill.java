package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds a simple structure from a generated blueprint.
 *
 * <p>Fixes applied:
 * <ul>
 *   <li>Blueprint is initialized lazily from runtime context, not hard-coded to (0,64,0)</li>
 *   <li>If coordinates are omitted, the structure is built in front of the companion instead of world origin</li>
 * </ul>
 */
public final class BuildStructureSkill implements Skill {
    private static final double REACH_SQ = 16.0D;
    private static final int STUCK_THRESHOLD = 40;
    private static final int PLACE_INTERVAL_TICKS = 4;

    private static final Map<String, String> TYPE_ALIASES = Map.ofEntries(
        Map.entry("대피소", "shelter"), Map.entry("쉘터", "shelter"),
        Map.entry("벽", "wall"), Map.entry("담", "wall"),
        Map.entry("탑", "tower"), Map.entry("감시탑", "tower"),
        Map.entry("집", "house"), Map.entry("오두막", "house")
    );

    private final String requestedType;
    private final BlockPos requestedOrigin;
    private final List<BuildStep> steps = new ArrayList<>();

    private boolean blueprintInitialized;
    private int stepIndex;
    private int stuckTicks;
    private int skippedNoMaterial;
    private int placedCount;
    private long lastPlacementTick = Long.MIN_VALUE;

    private record BuildStep(BlockPos pos, BlockState state) {}

    public BuildStructureSkill(String type, BlockPos origin) {
        this.requestedType = TYPE_ALIASES.getOrDefault(type, type);
        this.requestedOrigin = origin != null ? origin.toImmutable() : BlockPos.ORIGIN;
    }

    @Override
    public String name() {
        return "build_structure";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("build_structure")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(3600)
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
            return SkillResult.failed("not_server_world");
        }

        ensureBlueprintInitialized(companion, ctx);

        if (this.stepIndex >= this.steps.size()) {
            return completeMessage();
        }

        while (this.stepIndex < this.steps.size()) {
            BuildStep s = this.steps.get(this.stepIndex);
            BlockState existing = serverWorld.getBlockState(s.pos);
            if (!existing.isAir() && !existing.isReplaceable()) {
                this.stepIndex++;
                continue;
            }
            break;
        }
        if (this.stepIndex >= this.steps.size()) {
            return completeMessage();
        }

        long currentTick = serverWorld.getTime();
        if (this.lastPlacementTick != Long.MIN_VALUE && currentTick - this.lastPlacementTick < PLACE_INTERVAL_TICKS) {
            return SkillResult.running("waiting " + this.stepIndex + "/" + this.steps.size());
        }

        BuildStep step = this.steps.get(this.stepIndex);
        BlockPos approach = resolveApproachPos(companion.getWorld(), step.pos);
        double horizDistSq = horizontalDistanceSq(companion, approach);

        if (horizDistSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                approach.getX() + 0.5,
                approach.getY(),
                approach.getZ() + 0.5,
                1.0
            );
            this.stuckTicks++;
            if (this.stuckTicks > STUCK_THRESHOLD) {
                this.stepIndex++;
                this.stuckTicks = 0;
            }
            return SkillResult.running("moving to build pos " + this.stepIndex + "/" + this.steps.size());
        }

        this.stuckTicks = 0;

        if (!hasDirectLineOfSight(companion, step.pos)) {
            companion.getNavigation().startMovingTo(
                approach.getX() + 0.5,
                approach.getY(),
                approach.getZ() + 0.5,
                1.0
            );
            return SkillResult.running("repositioning for line of sight " + this.stepIndex + "/" + this.steps.size());
        }

        if (!hasPlacementSupport(serverWorld, step.pos, step.state)) {
            this.stepIndex++;
            return SkillResult.running("skipped unsupported pos " + this.stepIndex + "/" + this.steps.size());
        }

        companion.getLookControl().lookAt(step.pos.getX() + 0.5, step.pos.getY() + 0.5, step.pos.getZ() + 0.5);

        InventoryController inv = companion.getInventoryController();
        if (!consumeBlockFromInventory(companion, inv, step.state)) {
            this.skippedNoMaterial++;
            this.stepIndex++;
            if (this.skippedNoMaterial >= this.steps.size()) {
                return SkillResult.failed("no_materials: 재료가 부족해서 건설할 수 없어");
            }
            return SkillResult.running("no material for block, skipping " + this.stepIndex + "/" + this.steps.size());
        }

        BlockState placedState = orientState(companion, step.state);
        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.setBlockState(step.pos, placedState);
        serverWorld.playSound(
            null,
            step.pos,
            placedState.getSoundGroup().getPlaceSound(),
            SoundCategory.BLOCKS,
            1.0F,
            1.0F
        );

        this.lastPlacementTick = currentTick;
        this.placedCount++;
        this.stepIndex++;

        return SkillResult.running("building " + this.requestedType + " " + this.stepIndex + "/" + this.steps.size());
    }

    private SkillResult completeMessage() {
        String msg = "built " + this.requestedType + " (" + this.placedCount + " placed";
        if (this.skippedNoMaterial > 0) {
            msg += ", " + this.skippedNoMaterial + " skipped:no_material";
        }
        msg += ")";
        return SkillResult.success(msg);
    }

    private void ensureBlueprintInitialized(CompanionEntity companion, SkillContext ctx) {
        if (this.blueprintInitialized) {
            return;
        }
        this.steps.clear();
        BlockPos origin = resolveOrigin(companion, ctx);
        generateBlueprint(origin);
        this.blueprintInitialized = true;
    }

    private BlockPos resolveOrigin(CompanionEntity companion, SkillContext ctx) {
        JsonObject args = ctx != null ? ctx.args() : null;
        if (args != null && args.has("x") && args.has("y") && args.has("z")) {
            return new BlockPos(args.get("x").getAsInt(), args.get("y").getAsInt(), args.get("z").getAsInt());
        }
        if (ctx != null && ctx.targetPos() != null) {
            return ctx.targetPos().toImmutable();
        }
        if (!isDefaultPlaceholderOrigin(this.requestedOrigin)) {
            return this.requestedOrigin;
        }
        return defaultBuildOrigin(companion);
    }

    private boolean isDefaultPlaceholderOrigin(BlockPos origin) {
        return origin != null
            && ((origin.getX() == 0 && origin.getY() == 0 && origin.getZ() == 0)
                || (origin.getX() == 0 && origin.getY() == 64 && origin.getZ() == 0));
    }

    private BlockPos defaultBuildOrigin(CompanionEntity companion) {
        // Build origin = ground level, 2 blocks in front of companion
        // companion.getBlockPos() is feet level; .down() = ground; offset forward 2 blocks
        BlockPos groundInFront = companion.getBlockPos().down().offset(companion.getHorizontalFacing(), 2);
        return groundInFront.toImmutable();
    }

    private boolean consumeBlockFromInventory(CompanionEntity companion, InventoryController inv, BlockState state) {
        if (inv == null) {
            return false;
        }
        Item blockItem = state.getBlock().asItem();
        if (blockItem == Items.AIR) {
            return true;
        }

        // First try virtual inventory (InventoryController tracking)
        if (inv.consume(blockItem, 1)) {
            return true;
        }

        // Fallback: try consuming from the real companion inventory directly
        var realInv = companion.getCompanionInventory();
        if (realInv != null) {
            for (int slot = 0; slot < realInv.size(); slot++) {
                ItemStack stack = realInv.getStack(slot);
                if (!stack.isEmpty() && stack.getItem() == blockItem) {
                    stack.decrement(1);
                    if (stack.isEmpty()) {
                        realInv.setStack(slot, ItemStack.EMPTY);
                    }
                    return true;
                }
            }
        }

        // Also try consumeBuildingMaterial which does fuzzy matching
        return inv.consumeBuildingMaterial(state);
    }

    private boolean hasPlacementSupport(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.canPlaceAt(world, pos)) {
            return true;
        }
        for (Direction direction : Direction.values()) {
            BlockState neighbor = world.getBlockState(pos.offset(direction));
            if (!neighbor.isAir()) {
                return true;
            }
        }
        return false;
    }

    private BlockState orientState(CompanionEntity companion, BlockState targetState) {
        BlockState result = targetState;
        Direction facing = companion.getHorizontalFacing().getOpposite();
        if (result.contains(Properties.HORIZONTAL_FACING)) {
            result = result.with(Properties.HORIZONTAL_FACING, facing);
        }
        if (result.contains(Properties.FACING)) {
            result = result.with(Properties.FACING, facing);
        }
        return result;
    }

    private boolean hasDirectLineOfSight(CompanionEntity companion, BlockPos pos) {
        Vec3d eye = companion.getEyePos();
        Vec3d center = Vec3d.ofCenter(pos);
        BlockHitResult hit = companion.getWorld().raycast(new RaycastContext(
            eye,
            center,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            companion
        ));
        return hit.getType() == HitResult.Type.MISS || pos.equals(hit.getBlockPos());
    }

    private double horizontalDistanceSq(CompanionEntity companion, BlockPos pos) {
        double dx = companion.getX() - (pos.getX() + 0.5);
        double dz = companion.getZ() - (pos.getZ() + 0.5);
        return dx * dx + dz * dz;
    }

    private BlockPos resolveApproachPos(World world, BlockPos targetPos) {
        if (isStandable(world, targetPos)) {
            return targetPos.toImmutable();
        }
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos candidate = targetPos.add(dx, dy, dz);
                    if (!isStandable(world, candidate)) {
                        continue;
                    }
                    double score = candidate.getSquaredDistance(targetPos);
                    if (score < bestScore) {
                        best = candidate.toImmutable();
                        bestScore = score;
                    }
                }
            }
        }
        return best != null ? best : targetPos.toImmutable();
    }

    private boolean isStandable(World world, BlockPos pos) {
        BlockState feet = world.getBlockState(pos);
        BlockState head = world.getBlockState(pos.up());
        BlockState ground = world.getBlockState(pos.down());
        return !feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement();
    }

    private void generateBlueprint(BlockPos origin) {
        switch (this.requestedType) {
            case "shelter" -> generateShelter(origin);
            case "wall" -> generateWall(origin);
            case "tower" -> generateTower(origin);
            case "house" -> generateHouse(origin);
            default -> generateShelter(origin);
        }
    }

    private void generateShelter(BlockPos origin) {
        BlockState wall = Blocks.OAK_PLANKS.getDefaultState();
        BlockState roof = Blocks.OAK_SLAB.getDefaultState();

        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                steps.add(new BuildStep(origin.add(x, 0, z), wall));
            }
        }
        for (int y = 1; y <= 2; y++) {
            for (int x = 0; x < 3; x++) {
                for (int z = 0; z < 3; z++) {
                    if (x == 0 || x == 2 || z == 0 || z == 2) {
                        if (z == 0 && x == 1) {
                            continue;
                        }
                        steps.add(new BuildStep(origin.add(x, y, z), wall));
                    }
                }
            }
        }
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                steps.add(new BuildStep(origin.add(x, 3, z), roof));
            }
        }
    }

    private void generateWall(BlockPos origin) {
        BlockState wall = Blocks.COBBLESTONE.getDefaultState();
        for (int x = 0; x < 7; x++) {
            for (int y = 0; y < 3; y++) {
                steps.add(new BuildStep(origin.add(x, y, 0), wall));
            }
        }
    }

    private void generateTower(BlockPos origin) {
        BlockState wall = Blocks.COBBLESTONE.getDefaultState();
        BlockState slab = Blocks.COBBLESTONE_SLAB.getDefaultState();

        for (int y = 0; y < 6; y++) {
            steps.add(new BuildStep(origin.add(0, y, 0), wall));
            steps.add(new BuildStep(origin.add(3, y, 0), wall));
            steps.add(new BuildStep(origin.add(0, y, 3), wall));
            steps.add(new BuildStep(origin.add(3, y, 3), wall));
        }
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
                steps.add(new BuildStep(origin.add(x, 6, z), slab));
            }
        }
        for (int x = 0; x < 4; x++) {
            steps.add(new BuildStep(origin.add(x, 7, 0), wall));
            steps.add(new BuildStep(origin.add(x, 7, 3), wall));
        }
        for (int z = 1; z < 3; z++) {
            steps.add(new BuildStep(origin.add(0, 7, z), wall));
            steps.add(new BuildStep(origin.add(3, 7, z), wall));
        }
    }

    private void generateHouse(BlockPos origin) {
        BlockState wall = Blocks.OAK_PLANKS.getDefaultState();
        BlockState log = Blocks.OAK_LOG.getDefaultState();
        BlockState glass = Blocks.GLASS_PANE.getDefaultState();
        BlockState roof = Blocks.OAK_STAIRS.getDefaultState();
        BlockState roofFlat = Blocks.OAK_SLAB.getDefaultState();

        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                steps.add(new BuildStep(origin.add(x, 0, z), wall));
            }
        }
        for (int y = 1; y <= 3; y++) {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    if (x == 0 || x == 4 || z == 0 || z == 4) {
                        if (z == 0 && x == 2 && y <= 2) {
                            continue;
                        }
                        boolean isCorner = (x == 0 || x == 4) && (z == 0 || z == 4);
                        if (y == 2 && !isCorner && ((x == 0 && z == 2) || (x == 4 && z == 2)
                            || (z == 0 && x == 1) || (z == 0 && x == 3)
                            || (z == 4 && x == 2))) {
                            steps.add(new BuildStep(origin.add(x, y, z), glass));
                            continue;
                        }
                        steps.add(new BuildStep(origin.add(x, y, z), isCorner ? log : wall));
                    }
                }
            }
        }
        for (int z = 0; z < 5; z++) {
            steps.add(new BuildStep(origin.add(0, 4, z), roof));
            steps.add(new BuildStep(origin.add(4, 4, z), roof));
            steps.add(new BuildStep(origin.add(1, 4, z), roofFlat));
            steps.add(new BuildStep(origin.add(3, 4, z), roofFlat));
            steps.add(new BuildStep(origin.add(2, 4, z), roofFlat));
        }
        steps.add(new BuildStep(origin.add(1, 2, 1), Blocks.TORCH.getDefaultState()));
        steps.add(new BuildStep(origin.add(3, 2, 3), Blocks.TORCH.getDefaultState()));
    }
}
