package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.build.compiler.BuildSchedule;
import dev.aicompanion.mod.build.compiler.DesignIntent;
import dev.aicompanion.mod.build.compiler.LayoutGenerator;
import dev.aicompanion.mod.build.compiler.MaterialResolver;
import dev.aicompanion.mod.data.RecipeGraphBuilder;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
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

import dev.aicompanion.mod.memory.runtime.MemoryFacade;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import dev.aicompanion.mod.AiCompanionMod;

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

    /** Build compiler pipeline results (null until initialized). */
    private DesignIntent designIntent;
    private MaterialResolver.MaterialPlan materialPlan;

    private boolean blueprintInitialized;
    private boolean materialCheckDone;
    private int stepIndex;
    private int stuckTicks;
    private int skippedNoMaterial;
    private int placedCount;
    private long lastPlacementTick = Long.MIN_VALUE;

    /** Rollback tracking: blocks we placed, in order, for cleanup on failure. */
    private final List<BlockPos> placedPositions = new ArrayList<>();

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
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        ensureBlueprintInitialized(companion, ctx);

        // Empty blueprint → fail immediately (no stall)
        if (this.blueprintInitialized && this.steps.isEmpty()) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                    "blueprint_empty: 건설할 블록이 없음 (재료 부족 또는 알 수 없는 구조 타입)", true);
        }

        // Pre-build material check: run ONCE before any placement starts
        if (!this.materialCheckDone && this.stepIndex == 0 && this.placedCount == 0 && !this.steps.isEmpty()) {
            this.materialCheckDone = true;

            // Use build compiler's MaterialPlan if available
            if (this.materialPlan != null) {
                if (!this.materialPlan.missing().isEmpty() && this.materialPlan.availability() < 0.2f) {
                    StringBuilder sb = new StringBuilder("insufficient_materials: need ");
                    int count = 0;
                    for (String m : this.materialPlan.missing()) {
                        if (count > 0) sb.append(", ");
                        sb.append(m);
                        count++;
                        if (count >= 5) { sb.append("..."); break; }
                    }
                    return SkillResult.failed(FailureCode.NO_ITEM, sb.toString(), true);
                }
            } else {
                // Legacy material check
                Map<String, Integer> required = estimateMaterials();
                Map<String, Integer> missing = checkMissingMaterials(companion);
                if (!missing.isEmpty()) {
                    int totalRequired = required.values().stream().mapToInt(Integer::intValue).sum();
                    int totalMissing = missing.values().stream().mapToInt(Integer::intValue).sum();
                    if (totalMissing * 5 > totalRequired * 4) {
                        StringBuilder sb = new StringBuilder("insufficient_materials: need ");
                        int count = 0;
                        for (Map.Entry<String, Integer> entry : missing.entrySet()) {
                            if (count > 0) sb.append(", ");
                            sb.append(entry.getKey()).append(" x").append(entry.getValue());
                            count++;
                            if (count >= 5) { sb.append("..."); break; }
                        }
                        return SkillResult.failed(FailureCode.NO_ITEM, sb.toString(), true);
                    }
                }
            }
        }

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
            return SkillResult.running("waiting " + this.stepIndex + "/" + this.steps.size(), this.steps.isEmpty() ? 0.5f : (float) this.stepIndex / this.steps.size());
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
            return SkillResult.running("moving to build pos " + this.stepIndex + "/" + this.steps.size(), this.steps.isEmpty() ? 0.5f : (float) this.stepIndex / this.steps.size());
        }

        this.stuckTicks = 0;

        if (!hasDirectLineOfSight(companion, step.pos)) {
            companion.getNavigation().startMovingTo(
                approach.getX() + 0.5,
                approach.getY(),
                approach.getZ() + 0.5,
                1.0
            );
            return SkillResult.running("repositioning for line of sight " + this.stepIndex + "/" + this.steps.size(), this.steps.isEmpty() ? 0.5f : (float) this.stepIndex / this.steps.size());
        }

        if (!hasPlacementSupport(serverWorld, step.pos, step.state)) {
            this.stepIndex++;
            return SkillResult.running("skipped unsupported pos " + this.stepIndex + "/" + this.steps.size(), this.steps.isEmpty() ? 0.5f : (float) this.stepIndex / this.steps.size());
        }

        companion.getLookControl().lookAt(step.pos.getX() + 0.5, step.pos.getY() + 0.5, step.pos.getZ() + 0.5);

        InventoryController inv = companion.getInventoryController();
        if (!consumeBlockFromInventory(companion, inv, step.state)) {
            this.skippedNoMaterial++;
            this.stepIndex++;
            // 재료 없이 10블록 이상 연속 건너뛰면 즉시 실패 (200틱 stall 방지)
            int remaining = this.steps.size() - this.stepIndex;
            boolean allMaterialsMissing = this.skippedNoMaterial >= this.steps.size();
            boolean consecutiveMissTooHigh = this.skippedNoMaterial >= 10 && remaining == 0;
            boolean mostlyMissing = this.steps.size() > 0
                    && this.skippedNoMaterial * 2 >= this.steps.size()
                    && remaining <= this.skippedNoMaterial / 2;
            if (allMaterialsMissing || consecutiveMissTooHigh || mostlyMissing) {
                return SkillResult.failed(FailureCode.NO_ITEM, "no_materials: 재료가 부족해서 건설할 수 없어", true);
            }
            return SkillResult.running("no material for block, skipping " + this.stepIndex + "/" + this.steps.size(), this.steps.isEmpty() ? 0.5f : (float) this.stepIndex / this.steps.size());
        }

        // Validate placement support (ManipulationEngine + fallback)
        ManipulationEngine buildEngine = getManipulationEngine(companion);
        boolean supported;
        if (buildEngine != null) {
            supported = buildEngine.canPlaceAt(serverWorld, step.pos, step.state);
        } else {
            BlockState belowState = serverWorld.getBlockState(step.pos.down());
            supported = !(step.pos.getY() > serverWorld.getBottomY()
                && !belowState.isSolidBlock(serverWorld, step.pos.down())
                && !hasPlacementSupport(serverWorld, step.pos, step.state));
        }
        if (!supported) {
            this.stepIndex++;
            return SkillResult.running("skipped unsupported pos " + this.stepIndex + "/" + this.steps.size(), this.steps.isEmpty() ? 0.5f : (float) this.stepIndex / this.steps.size());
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

        this.placedPositions.add(step.pos.toImmutable());
        this.lastPlacementTick = currentTick;
        this.placedCount++;
        this.stepIndex++;

        return SkillResult.running("building " + this.requestedType + " " + this.stepIndex + "/" + this.steps.size(), this.steps.isEmpty() ? 0.5f : (float) this.stepIndex / this.steps.size());
    }

    private SkillResult completeMessage() {
        String msg = "built " + this.requestedType + " (" + this.placedCount + " placed";
        if (this.skippedNoMaterial > 0) {
            msg += ", " + this.skippedNoMaterial + " skipped:no_material";
        }
        msg += ")";
        // 배치된 블록이 0개이고 재료 부족이 있으면 실패로 처리
        if (this.placedCount == 0 && this.skippedNoMaterial > 0) {
            return SkillResult.failed(FailureCode.NO_ITEM,
                    "재료 부족으로 건설 불가: " + this.skippedNoMaterial + "개 블록 건너뜀", true);
        }
        return SkillResult.success(msg);
    }

    private void ensureBlueprintInitialized(CompanionEntity companion, SkillContext ctx) {
        if (this.blueprintInitialized) {
            return;
        }
        this.steps.clear();

        // ─── Build Compiler Pipeline (4 stages) ───────────────────
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            try {
                // Stage 1: Parse design intent from args
                JsonObject args = ctx != null ? ctx.args() : null;
                if (args == null) args = new com.google.gson.JsonObject();
                if (!args.has("type") && this.requestedType != null && !this.requestedType.isBlank()) {
                    args.addProperty("type", this.requestedType);
                }
                if (!args.has("x")) {
                    // Use explicit requestedOrigin if valid, otherwise build in front of companion
                    BlockPos buildOrigin = isDefaultPlaceholderOrigin(this.requestedOrigin)
                        ? defaultBuildOrigin(companion)
                        : this.requestedOrigin;
                    args.addProperty("x", buildOrigin.getX());
                    args.addProperty("y", buildOrigin.getY());
                    args.addProperty("z", buildOrigin.getZ());
                }
                this.designIntent = DesignIntent.fromArgs(args, companion);

                // Stage 2: Generate layout
                List<LayoutGenerator.PlacementStep> placementSteps =
                    LayoutGenerator.generate(this.designIntent, serverWorld);

                // Stage 3: Resolve materials and apply substitutions
                InventoryController inv = companion.getInventoryController();
                this.materialPlan = MaterialResolver.resolve(placementSteps, inv, null);
                if (!this.materialPlan.substitutions().isEmpty()) {
                    placementSteps = MaterialResolver.applySubstitutions(
                        placementSteps, this.materialPlan.substitutions());
                }

                // Stage 4: Schedule by dependency order
                placementSteps = BuildSchedule.schedule(placementSteps);

                // Convert to BuildStep format
                for (LayoutGenerator.PlacementStep ps : placementSteps) {
                    this.steps.add(new BuildStep(ps.pos(), ps.block().getDefaultState()));
                }

                // Check build site viability
                int blockedCount = 0;
                int checked = 0;
                for (BuildStep s : this.steps) {
                    BlockState existing = serverWorld.getBlockState(s.pos);
                    if (!existing.isAir() && !existing.isReplaceable()) {
                        blockedCount++;
                    }
                    checked++;
                    if (checked >= 24) break;
                }
                if (checked > 0 && blockedCount * 2 >= checked) {
                    BlockPos shifted = findOpenBuildSite(companion, this.designIntent.anchor());
                    if (shifted != null && !shifted.equals(this.designIntent.anchor())) {
                        // Re-run pipeline with shifted anchor
                        JsonObject shiftedArgs = args.deepCopy();
                        shiftedArgs.addProperty("x", shifted.getX());
                        shiftedArgs.addProperty("y", shifted.getY());
                        shiftedArgs.addProperty("z", shifted.getZ());
                        this.designIntent = DesignIntent.fromArgs(shiftedArgs, companion);
                        placementSteps = LayoutGenerator.generate(this.designIntent, serverWorld);
                        this.materialPlan = MaterialResolver.resolve(placementSteps, inv, null);
                        if (!this.materialPlan.substitutions().isEmpty()) {
                            placementSteps = MaterialResolver.applySubstitutions(
                                placementSteps, this.materialPlan.substitutions());
                        }
                        placementSteps = BuildSchedule.schedule(placementSteps);
                        this.steps.clear();
                        for (LayoutGenerator.PlacementStep ps : placementSteps) {
                            this.steps.add(new BuildStep(ps.pos(), ps.block().getDefaultState()));
                        }
                    }
                }

                this.blueprintInitialized = true;
                tryResumeFromUnfinishedTask(companion);
                return;
            } catch (Exception e) {
                // Fall through to legacy blueprint generation
                this.steps.clear();
            }
        }

        // Legacy fallback: direct blueprint generation (non-ServerWorld or compiler exception)
        BlockPos origin = resolveOrigin(companion, ctx);
        generateBlueprint(origin);
        sortForStructuralIntegrity();

        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            int blockedCount = 0;
            int checked = 0;
            for (BuildStep s : this.steps) {
                BlockState existing = serverWorld.getBlockState(s.pos);
                if (!existing.isAir() && !existing.isReplaceable()) {
                    blockedCount++;
                }
                checked++;
                if (checked >= 24) break;
            }
            if (checked > 0 && blockedCount * 2 >= checked) {
                BlockPos shifted = findOpenBuildSite(companion, origin);
                if (shifted != null && !shifted.equals(origin)) {
                    this.steps.clear();
                    generateBlueprint(shifted);
                    sortForStructuralIntegrity();
                }
            }
        }

        this.blueprintInitialized = true;
        tryResumeFromUnfinishedTask(companion);
    }

    /**
     * Sort build steps for structural integrity (ported from BuildController patterns):
     * 1. Foundation layer first (lowest Y)
     * 2. Walls (Y ascending)
     * 3. Roof/decoration last (highest Y)
     * Within same Y, sort by distance from center for stable outward growth.
     */
    private void sortForStructuralIntegrity() {
        if (this.steps.isEmpty()) return;

        // Find center of blueprint for tie-breaking
        double cx = 0, cz = 0;
        for (BuildStep s : this.steps) {
            cx += s.pos.getX();
            cz += s.pos.getZ();
        }
        cx /= this.steps.size();
        cz /= this.steps.size();
        final double centerX = cx;
        final double centerZ = cz;

        this.steps.sort(Comparator
            .comparingInt((BuildStep s) -> s.pos.getY())                    // lowest Y first
            .thenComparingInt(s -> getBlockPriority(s.state))              // solid blocks before decorative
            .thenComparingDouble(s -> {                                     // closer to center first
                double dx = s.pos.getX() - centerX;
                double dz = s.pos.getZ() - centerZ;
                return dx * dx + dz * dz;
            })
        );
    }

    /** Priority: lower = placed first. Foundation > walls > glass/decoration > torches/slabs. */
    private static int getBlockPriority(BlockState state) {
        Block block = state.getBlock();
        String id = net.minecraft.registry.Registries.BLOCK.getId(block).getPath();
        // Foundation/structural blocks first
        if (id.contains("log") || id.contains("cobblestone") || id.contains("stone_brick")) return 0;
        // Solid wall materials
        if (id.contains("planks") || id.contains("brick") || id.contains("concrete")) return 1;
        // Glass/panes
        if (id.contains("glass")) return 2;
        // Stairs/slabs (roof)
        if (id.contains("stairs") || id.contains("slab")) return 3;
        // Decorative (torches, etc.)
        if (id.contains("torch") || id.contains("lantern") || id.contains("flower")) return 4;
        return 1; // default: treat as wall
    }

    /** Compute material requirements for the current blueprint (from BuildController.computeRequiredMaterials). */
    public Map<String, Integer> estimateMaterials() {
        Map<String, Integer> materials = new LinkedHashMap<>();
        for (BuildStep s : this.steps) {
            String blockId = net.minecraft.registry.Registries.BLOCK.getId(s.state.getBlock()).getPath();
            if (!blockId.equals("air")) {
                materials.merge(blockId, 1, Integer::sum);
            }
        }
        return materials;
    }

    /** Check available materials against requirements and return missing items. */
    public Map<String, Integer> checkMissingMaterials(CompanionEntity companion) {
        Map<String, Integer> required = estimateMaterials();
        Map<String, Integer> missing = new LinkedHashMap<>();
        InventoryController inv = companion.getInventoryController();
        if (inv == null) return required;

        for (Map.Entry<String, Integer> entry : required.entrySet()) {
            net.minecraft.util.Identifier id = net.minecraft.util.Identifier.of("minecraft", entry.getKey());
            if (!net.minecraft.registry.Registries.ITEM.containsId(id)) continue;
            Item item = net.minecraft.registry.Registries.ITEM.get(id);
            int have = inv.getCount(item);
            if (have < entry.getValue()) {
                missing.put(entry.getKey(), entry.getValue() - have);
            }
        }
        return missing;
    }

    /**
     * Try to find an open site near the original origin.
     * Checks 4 directions, 3 blocks offset each.
     */
    private BlockPos findOpenBuildSite(CompanionEntity companion, BlockPos origin) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return null;
        Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (Direction dir : dirs) {
            BlockPos candidate = origin.offset(dir, 3);
            int airCount = 0;
            for (int dx = 0; dx < 5; dx++) {
                for (int dz = 0; dz < 5; dz++) {
                    if (serverWorld.getBlockState(candidate.add(dx, 1, dz)).isAir()) {
                        airCount++;
                    }
                }
            }
            if (airCount >= 20) { // mostly open
                return candidate;
            }
        }
        return null;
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

    /** Returns the ManipulationEngine from the companion's brain, or null if unavailable. */
    private static ManipulationEngine getManipulationEngine(CompanionEntity companion) {
        try {
            var brain = companion.getBrainV2();
            return brain != null ? brain.manipulationEngine() : null;
        } catch (Exception e) {
            return null;
        }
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

    /**
     * Rollback: remove all blocks we placed, in reverse order.
     * Call this when a build needs to be undone (e.g., cancelled midway).
     */
    public int rollback(ServerWorld world) {
        int removed = 0;
        // Reverse order: top blocks first so structures collapse cleanly
        for (int i = this.placedPositions.size() - 1; i >= 0; i--) {
            BlockPos pos = this.placedPositions.get(i);
            BlockState current = world.getBlockState(pos);
            if (!current.isAir()) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState());
                removed++;
            }
        }
        this.placedPositions.clear();
        return removed;
    }

    /** Returns the list of positions placed so far (for external inspection). */
    public List<BlockPos> getPlacedPositions() {
        return List.copyOf(this.placedPositions);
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

    // ═══════════════════════════════════════════════════════════════════════
    // Partial Build Resume: cancel saves progress, next start resumes
    // ═══════════════════════════════════════════════════════════════════════

    @Override
    public void cancel(CompanionEntity companion, SkillContext ctx, FailureCode reason) {
        if (companion == null || this.steps.isEmpty() || this.placedCount == 0) {
            return;
        }
        try {
            var brain = companion.getBrainV2();
            if (brain == null) return;
            MemoryFacade mem = brain.memoryFacade();
            if (mem == null) return;

            float progress = (float) this.stepIndex / this.steps.size();

            // Encode resume state as JSON args
            JsonObject resumeArgs = new JsonObject();
            resumeArgs.addProperty("type", this.requestedType);
            resumeArgs.addProperty("resumeStepIndex", this.stepIndex);
            resumeArgs.addProperty("resumePlacedCount", this.placedCount);
            if (this.requestedOrigin != null) {
                resumeArgs.addProperty("x", this.requestedOrigin.getX());
                resumeArgs.addProperty("y", this.requestedOrigin.getY());
                resumeArgs.addProperty("z", this.requestedOrigin.getZ());
            }

            mem.recordUnfinishedTask(
                "build_structure",
                "build_structure:" + this.requestedType + " (cancelled: " + reason + ")",
                resumeArgs.toString(),
                companion.getWorld().getTime() - this.stepIndex, // approximate start
                companion.getWorld().getTime(),
                progress
            );
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[BuildStructureSkill] Swallowed exception", ignored); // Safety: never let resume bookkeeping crash the cancel flow
        }
    }

    /**
     * Check MemoryFacade for an unfinished build_structure task matching the current
     * requestedType. If found, apply saved stepIndex so we resume from where we left off.
     * Already-placed blocks are naturally skipped by the world-state check in tick().
     */
    private void tryResumeFromUnfinishedTask(CompanionEntity companion) {
        try {
            var brain = companion.getBrainV2();
            if (brain == null) return;
            MemoryFacade mem = brain.memoryFacade();
            if (mem == null) return;

            for (MemoryFacade.UnfinishedTask task : mem.unfinishedTasks()) {
                if (!"build_structure".equals(task.skillName())) continue;
                if (task.args() == null || task.args().isBlank()) continue;

                try {
                    JsonObject savedArgs = com.google.gson.JsonParser.parseString(task.args()).getAsJsonObject();
                    String savedType = savedArgs.has("type") ? savedArgs.get("type").getAsString() : "";
                    if (!this.requestedType.equals(savedType)) continue;

                    int savedStepIndex = savedArgs.has("resumeStepIndex")
                        ? savedArgs.get("resumeStepIndex").getAsInt() : 0;
                    int savedPlacedCount = savedArgs.has("resumePlacedCount")
                        ? savedArgs.get("resumePlacedCount").getAsInt() : 0;

                    if (savedStepIndex >= 0 && savedStepIndex < this.steps.size()) {
                        this.stepIndex = savedStepIndex;
                        this.placedCount = savedPlacedCount;
                    }

                    // Clear the unfinished task since we are now resuming it
                    mem.completeUnfinishedTask("build_structure");
                    return;
                } catch (Exception parseEx) {
                    AiCompanionMod.LOGGER.debug("[BuildStructureSkill] Malformed args JSON, skip this entry", parseEx);
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[BuildStructureSkill] Swallowed exception", ignored); // Safety: never let resume lookup crash the skill
        }
    }
}
