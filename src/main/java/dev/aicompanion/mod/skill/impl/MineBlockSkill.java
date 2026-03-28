package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.build.VeinTracker;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.worldmodel.ManipulationEngine;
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
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MineBlockSkill implements Skill {
    private static final double REACH_DISTANCE_SQ = 6.25D; // 2.5 blocks
    private static final int SCAN_RADIUS = 24;
    private static final int SCAN_HEIGHT = 48; // 16→48: 고지대(Y=80+)에서도 stone 레이어(Y=0~60) 탐색 가능
    private static final int BREAK_STAGES = 10;
    private static final int MAX_VEIN_SIZE = 64;
    private static final int VEIN_SCAN_RADIUS = 2;

    // Tool break prevention thresholds (from ToolBreakPreventor)
    private static final double TOOL_STOP_THRESHOLD = 0.10D;
    private static final int TOOL_MIN_DURABILITY_RESERVE = 10;

    // Falling block detection (from FallingBlockHandler)
    private static final int FALLING_BLOCK_CHECK_HEIGHT = 5;
    private static final Set<String> FALLING_BLOCK_IDS = Set.of("gravel", "sand", "red_sand", "concrete_powder");

    // Enhanced lava/water safety (from MiningSafetyGuard)
    private static final int LAVA_SCAN_RADIUS = 2;

    // Optimal Y depths for ore types (from OreDepthOptimizer)
    private static final Map<String, Integer> OPTIMAL_DEPTHS = Map.ofEntries(
        Map.entry("diamond_ore", -59),
        Map.entry("iron_ore", 16),
        Map.entry("gold_ore", -16),
        Map.entry("lapis_ore", -1),
        Map.entry("redstone_ore", -59),
        Map.entry("copper_ore", 48),
        Map.entry("emerald_ore", 232),
        Map.entry("coal_ore", 96),
        Map.entry("nether_quartz_ore", 96)
    );

    // Korean/English alias -> actual block IDs
    private static final Map<String, List<String>> ALIASES = Map.ofEntries(
        // Wood
        Map.entry("나무", List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log")),
        Map.entry("원목", List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log")),
        Map.entry("wood", List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log")),
        Map.entry("log", List.of("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "cherry_log", "mangrove_log")),
        Map.entry("참나무", List.of("oak_log")),
        Map.entry("자작나무", List.of("birch_log")),
        Map.entry("가문비나무", List.of("spruce_log")),
        Map.entry("정글나무", List.of("jungle_log")),
        Map.entry("아카시아", List.of("acacia_log")),
        Map.entry("벚꽃나무", List.of("cherry_log")),
        Map.entry("oak", List.of("oak_log")),
        Map.entry("birch", List.of("birch_log")),
        Map.entry("spruce", List.of("spruce_log")),
        Map.entry("jungle", List.of("jungle_log")),
        Map.entry("acacia", List.of("acacia_log")),
        Map.entry("dark_oak", List.of("dark_oak_log")),
        Map.entry("mangrove", List.of("mangrove_log")),
        Map.entry("cherry", List.of("cherry_log")),
        // Stone
        Map.entry("돌", List.of("stone", "cobblestone", "deepslate")),
        Map.entry("석재", List.of("stone", "cobblestone")),
        Map.entry("조약돌", List.of("cobblestone")),
        Map.entry("stone", List.of("stone", "cobblestone", "deepslate")),
        // Ores
        Map.entry("광석", List.of("coal_ore", "iron_ore", "gold_ore", "diamond_ore", "emerald_ore", "lapis_ore", "redstone_ore", "copper_ore")),
        Map.entry("ore", List.of("coal_ore", "iron_ore", "gold_ore", "diamond_ore", "emerald_ore", "lapis_ore", "redstone_ore", "copper_ore")),
        Map.entry("철", List.of("iron_ore", "deepslate_iron_ore")),
        Map.entry("철광석", List.of("iron_ore", "deepslate_iron_ore")),
        Map.entry("다이아", List.of("diamond_ore", "deepslate_diamond_ore")),
        Map.entry("다이아몬드", List.of("diamond_ore", "deepslate_diamond_ore")),
        Map.entry("금", List.of("gold_ore", "deepslate_gold_ore")),
        Map.entry("석탄", List.of("coal_ore", "deepslate_coal_ore")),
        Map.entry("구리", List.of("copper_ore", "deepslate_copper_ore")),
        Map.entry("에메랄드", List.of("emerald_ore", "deepslate_emerald_ore")),
        Map.entry("레드스톤", List.of("redstone_ore", "deepslate_redstone_ore")),
        // Dirt/Sand
        Map.entry("흙", List.of("dirt", "grass_block")),
        Map.entry("모래", List.of("sand", "red_sand")),
        Map.entry("자갈", List.of("gravel"))
    );

    private final String blockId;
    private final List<String> resolvedIds;
    private final int targetCount;
    private int minedCount;
    private BlockPos currentTarget;

    // Progressive mining state
    private double miningProgress;
    private BlockPos progressiveMiningPos;

    // Navigation failure tracking: if pathfinder gives up, skip to next target
    private int navFailTicks;
    private static final int NAV_FAIL_THRESHOLD = 40; // 2 seconds at 20 TPS
    private static final int MAX_SKIPPED_TARGETS = 3;
    private int skippedTargets;

    // Vein following state
    private final List<BlockPos> veinQueue = new ArrayList<>();

    // Persistent vein tracker for NBT save/load
    private final VeinTracker veinTracker = new VeinTracker();

    public MineBlockSkill(String blockId, int count) {
        this.blockId = blockId;
        this.resolvedIds = resolveBlockIds(blockId);
        this.targetCount = count;
    }

    /** Save discovered veins to NBT for persistence across sessions. */
    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("BlockId", this.blockId);
        nbt.putInt("TargetCount", this.targetCount);
        nbt.putInt("MinedCount", this.minedCount);
        nbt.put("VeinTracker", this.veinTracker.writeNbt());
        return nbt;
    }

    /** Load veins from NBT on startup. */
    public void readNbt(NbtCompound nbt) {
        if (nbt == null) return;
        this.minedCount = nbt.getInt("MinedCount");
        if (nbt.contains("VeinTracker")) {
            this.veinTracker.readNbt(nbt.getCompound("VeinTracker"));
        }
    }

    /** Check if tracked vein is exhausted. */
    public boolean isCurrentVeinExhausted() {
        return this.veinTracker.isVeinComplete();
    }

    @Override
    public String name() {
        return "mine_block";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("mine_block")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(2400)
            .preconditions(Precondition.lifecycleReady(), Precondition.hasFreeSlots(1))
            .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH, FailureCode.TOOL_BROKEN, FailureCode.INVENTORY_FULL, FailureCode.PROTECTED_BLOCK, FailureCode.VERIFICATION_FAILED)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // 1. Find target if none
        if (this.currentTarget == null || !isTargetBlock(serverWorld, this.currentTarget)) {
            // Try vein queue first
            if (!this.veinQueue.isEmpty()) {
                this.veinQueue.removeIf(pos -> !isTargetBlock(serverWorld, pos));
                if (!this.veinQueue.isEmpty()) {
                    this.currentTarget = this.veinQueue.remove(0);
                }
            }
            if (this.currentTarget == null || !isTargetBlock(serverWorld, this.currentTarget)) {
                resetMiningProgress(companion, serverWorld);
                this.currentTarget = findNearestBlock(companion, serverWorld);
                if (this.currentTarget == null) {
                    if (this.minedCount > 0) {
                        return SkillResult.success("mined " + this.minedCount + " (no more found)");
                    }
                    return SkillResult.failed(FailureCode.TARGET_GONE, "block_not_found: " + this.blockId, true);
                }
                // If target is ore, scan vein via BFS
                if (isOreBlock(serverWorld, this.currentTarget)) {
                    scanVein(serverWorld, this.currentTarget);
                }
            }
        }

        // 2. Safety checks before mining (lava, water, fall, falling block)
        if (hasAdjacentLava(serverWorld, this.currentTarget)) {
            this.currentTarget = null;
            resetMiningProgress(companion, serverWorld);
            return SkillResult.running("lava nearby, skipping block " + this.minedCount + "/" + this.targetCount, computeProgress());
        }
        if (hasAdjacentWater(serverWorld, this.currentTarget)) {
            // Water is less dangerous but still risky underground
            if (this.currentTarget.getY() < 0) {
                this.currentTarget = null;
                resetMiningProgress(companion, serverWorld);
                return SkillResult.running("water flood risk, skipping block " + this.minedCount + "/" + this.targetCount, computeProgress());
            }
        }
        if (hasFallDanger(serverWorld, this.currentTarget)) {
            this.currentTarget = null;
            resetMiningProgress(companion, serverWorld);
            return SkillResult.running("fall danger, skipping block " + this.minedCount + "/" + this.targetCount, computeProgress());
        }
        if (hasFallingBlockAbove(serverWorld, this.currentTarget)) {
            this.currentTarget = null;
            resetMiningProgress(companion, serverWorld);
            return SkillResult.running("falling block above, skipping " + this.minedCount + "/" + this.targetCount, computeProgress());
        }

        // 3. Navigate to target (3D distance — must be within reach horizontally AND vertically)
        double horizontalDistSq = horizontalDistanceSq(companion, this.currentTarget);
        double verticalDist = Math.abs(companion.getY() - (this.currentTarget.getY() + 0.5));

        if (horizontalDistSq > 4.0D || verticalDist > 2.5D) { // within 2 blocks horizontal AND 2.5 blocks vertical
            // Navigate to a position adjacent to the target block, at the block's Y level
            // For elevated blocks (trees), this lets the pathfinder find a route upward
            boolean navWasIdle = companion.getNavigation().isIdle();
            companion.getNavigation().startMovingTo(
                this.currentTarget.getX() + 0.5,
                this.currentTarget.getY(),
                this.currentTarget.getZ() + 0.5,
                1.0
            );
            // If navigation immediately gave up (idle after startMovingTo), pathfinder found no path
            if (companion.getNavigation().isIdle()) {
                this.navFailTicks++;
            } else {
                this.navFailTicks = 0;
            }
            if (this.navFailTicks >= NAV_FAIL_THRESHOLD) {
                this.navFailTicks = 0;
                this.skippedTargets++;
                this.currentTarget = null;
                resetMiningProgress(companion, serverWorld);
                if (this.skippedTargets >= MAX_SKIPPED_TARGETS) {
                    return SkillResult.failed(FailureCode.NO_PATH, "no_path: cannot reach " + this.blockId + " after " + MAX_SKIPPED_TARGETS + " attempts", true);
                }
                return SkillResult.running("no path to target, trying alternate " + this.blockId + " " + this.minedCount + "/" + this.targetCount, computeProgress());
            }
            return SkillResult.running("navigating to " + this.blockId + " " + this.minedCount + "/" + this.targetCount, computeProgress());
        }
        // Successfully in range — reset nav fail / skip counters
        this.navFailTicks = 0;
        this.skippedTargets = 0;

        // Look at target block
        companion.getLookControl().lookAt(
            this.currentTarget.getX() + 0.5,
            this.currentTarget.getY() + 0.5,
            this.currentTarget.getZ() + 0.5
        );

        // 3.5 Auto-equip correct tool for the block type (ManipulationEngine preferred)
        ManipulationEngine engine = getManipulationEngine(companion);
        if (engine != null) {
            engine.autoEquipBestTool(companion, serverWorld.getBlockState(this.currentTarget));
        } else {
            autoEquipTool(companion, serverWorld.getBlockState(this.currentTarget));
        }

        // 3.5.1 Pre-mining tool check: if block requires a tool, verify we have one
        BlockState preCheckState = serverWorld.getBlockState(this.currentTarget);
        if (preCheckState.isToolRequired()) {
            ItemStack preCheckTool = companion.getMainHandStack();
            if (preCheckTool.isEmpty() || !preCheckTool.isSuitableFor(preCheckState)) {
                return this.minedCount > 0
                    ? SkillResult.success("mined " + this.minedCount + " (no suitable tool)")
                    : SkillResult.failed(FailureCode.TOOL_BROKEN, "no suitable tool for " + this.blockId, true);
            }
        }

        // 3.6 Tool break prevention: stop mining if tool is about to break
        ItemStack heldTool = companion.getMainHandStack();
        if (!heldTool.isEmpty() && heldTool.isDamageable()) {
            int remaining = heldTool.getMaxDamage() - heldTool.getDamage();
            int maxDur = Math.max(1, heldTool.getMaxDamage());
            if (remaining <= TOOL_MIN_DURABILITY_RESERVE
                || (double) remaining / maxDur < TOOL_STOP_THRESHOLD) {
                // Try to switch to another tool instead of breaking this one
                if (engine != null) {
                    engine.autoEquipBestTool(companion, serverWorld.getBlockState(this.currentTarget));
                } else {
                    autoEquipTool(companion, serverWorld.getBlockState(this.currentTarget));
                }
                ItemStack newTool = companion.getMainHandStack();
                if (newTool == heldTool) {
                    // No replacement found, stop mining to preserve tool
                    return this.minedCount > 0
                        ? SkillResult.success("mined " + this.minedCount + " (tool low durability)")
                        : SkillResult.failed(FailureCode.TOOL_BROKEN, "tool_low_durability", true);
                }
            }
        }

        // 4. Progressive mining with crack animation
        BlockState state = serverWorld.getBlockState(this.currentTarget);
        if (state.isAir()) {
            this.currentTarget = null;
            resetMiningProgress(companion, serverWorld);
            return SkillResult.running("mining " + this.blockId + " " + this.minedCount + "/" + this.targetCount, computeProgress());
        }

        // Track which block we are progressively mining
        if (this.progressiveMiningPos == null || !this.progressiveMiningPos.equals(this.currentTarget)) {
            resetMiningProgress(companion, serverWorld);
            this.progressiveMiningPos = this.currentTarget.toImmutable();
            this.miningProgress = 0.0;
        }

        // Calculate mining speed delta (vanilla formula: speed/hardness/(canHarvest?30:100))
        double delta = calcMiningDelta(companion, state, serverWorld, this.currentTarget);
        if (delta <= 0.0) {
            // Unbreakable block (bedrock etc.)
            this.currentTarget = null;
            resetMiningProgress(companion, serverWorld);
            return SkillResult.running("unbreakable block, skipping " + this.minedCount + "/" + this.targetCount, computeProgress());
        }

        this.miningProgress += delta;
        companion.swingHand(Hand.MAIN_HAND);

        // Show crack animation
        int crackStage = Math.min((int) Math.floor(this.miningProgress * BREAK_STAGES), BREAK_STAGES - 1);
        serverWorld.setBlockBreakingInfo(companion.getId(), this.currentTarget, Math.max(0, crackStage));

        if (this.miningProgress < 1.0) {
            return SkillResult.running("mining " + this.blockId + " (crack " + crackStage + "/" + (BREAK_STAGES - 1) + ") " + this.minedCount + "/" + this.targetCount, computeProgress());
        }

        // 5. Mining complete - collect drops into inventory
        List<ItemStack> drops = Block.getDroppedStacks(
            state, serverWorld, this.currentTarget,
            serverWorld.getBlockEntity(this.currentTarget),
            companion, companion.getMainHandStack());

        // Clear crack animation
        serverWorld.setBlockBreakingInfo(companion.getId(), this.currentTarget, -1);
        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.breakBlock(this.currentTarget, false, companion); // false = don't drop items (we handle it)

        // Post-break world state verification: confirm block was actually removed
        BlockState postBreakState = serverWorld.getBlockState(this.currentTarget);
        if (!postBreakState.isAir() && !postBreakState.isLiquid()) {
            resetMiningProgress(companion, serverWorld);
            return SkillResult.failed(FailureCode.VERIFICATION_FAILED,
                    "block still present after break at " + this.currentTarget.toShortString(), true);
        }

        // Add drops to companion inventory
        InventoryController dropInv = companion.getInventoryController();
        if (dropInv != null) {
            for (ItemStack drop : drops) {
                dropInv.add(drop);
            }
        }

        // Tool durability damage
        ItemStack tool = companion.getMainHandStack();
        if (!tool.isEmpty() && tool.isDamageable()) {
            tool.damage(1, companion, EquipmentSlot.MAINHAND);
            if (tool.isEmpty()) {
                companion.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
        }

        this.minedCount++;
        this.miningProgress = 0.0;
        this.veinTracker.markMined(this.currentTarget);
        this.progressiveMiningPos = null;

        // For logs, check upward continuation (chop entire tree)
        if (isLog(serverWorld, this.currentTarget)) {
            BlockPos above = this.currentTarget.up();
            if (isLog(serverWorld, above)) {
                this.currentTarget = above;
                return SkillResult.running("chopping upward " + this.minedCount + "/" + this.targetCount, computeProgress());
            }
        }

        this.currentTarget = null;

        // 6. Check goal reached
        if (this.minedCount >= this.targetCount) {
            return SkillResult.success("mined " + this.minedCount + " " + this.blockId);
        }
        return SkillResult.running("mining " + this.blockId + " " + this.minedCount + "/" + this.targetCount, computeProgress());
    }

    /** Compute skill progress as minedCount / targetCount, clamped to [0.01, 0.99]. */
    private float computeProgress() {
        if (this.targetCount <= 0) return 0.01f;
        float raw = (float) this.minedCount / this.targetCount;
        return Math.max(0.01f, Math.min(0.99f, raw));
    }

    @Override
    public void cancel() {
        // Clean up crack animation if active
        // Note: we cannot access world here, but the entity renderer will clean up
        this.minedCount = 0;
        this.currentTarget = null;
        this.progressiveMiningPos = null;
        this.miningProgress = 0.0;
        this.navFailTicks = 0;
        this.skippedTargets = 0;
        this.veinQueue.clear();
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

    // --- Mining speed calculation (vanilla formula from DigController) ---

    private static double calcMiningDelta(CompanionEntity companion, BlockState state, ServerWorld world, BlockPos pos) {
        double hardness = state.getHardness(world, pos);
        if (hardness < 0.0) return 0.0; // unbreakable
        if (hardness == 0.0) return 1.0; // instant break
        ItemStack tool = companion.getMainHandStack();
        double speed = tool.isEmpty() ? 1.0 : tool.getMiningSpeedMultiplier(state);
        if (!tool.isEmpty() && tool.hasEnchantments()) {
            speed += 1.0;
        }
        boolean canHarvest = !state.isToolRequired() || (!tool.isEmpty() && tool.isSuitableFor(state));
        return speed / hardness / (canHarvest ? 30.0 : 100.0);
    }

    // --- Safety checks (from DigController) ---

    private static boolean hasAdjacentLava(ServerWorld world, BlockPos pos) {
        // Extended lava scan: check all blocks within LAVA_SCAN_RADIUS
        // Lava can flow from 2 blocks away, so we need wider detection
        for (int dx = -LAVA_SCAN_RADIUS; dx <= LAVA_SCAN_RADIUS; dx++) {
            for (int dy = -1; dy <= LAVA_SCAN_RADIUS; dy++) {
                for (int dz = -LAVA_SCAN_RADIUS; dz <= LAVA_SCAN_RADIUS; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    // Only check positions adjacent to the mining target (Manhattan dist <= LAVA_SCAN_RADIUS)
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > LAVA_SCAN_RADIUS + 1) continue;
                    if (world.getBlockState(pos.add(dx, dy, dz)).isOf(Blocks.LAVA)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasFallDanger(ServerWorld world, BlockPos pos) {
        BlockPos below = pos.down();
        BlockState belowState = world.getBlockState(below);
        if (belowState.isOf(Blocks.LAVA)) return true;
        // Check if mining this block would cause the companion to fall into a deep pit
        if (belowState.isAir()) {
            BlockPos twoBelow = pos.down(2);
            BlockState twoBelowState = world.getBlockState(twoBelow);
            // Only dangerous if there's a multi-block drop or lava below
            if (twoBelowState.isAir() || twoBelowState.isOf(Blocks.LAVA)) return true;
        }
        return false;
    }

    /** Check if water is adjacent to the target block (flood risk). From MiningSafetyGuard. */
    private static boolean hasAdjacentWater(ServerWorld world, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (world.getBlockState(pos.offset(direction)).isOf(Blocks.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** Check if there is a falling block (sand/gravel) above the mining position. From FallingBlockHandler. */
    private static boolean hasFallingBlockAbove(ServerWorld world, BlockPos pos) {
        for (int offset = 1; offset <= FALLING_BLOCK_CHECK_HEIGHT; offset++) {
            BlockPos above = pos.up(offset);
            BlockState aboveState = world.getBlockState(above);
            String blockId = Registries.BLOCK.getId(aboveState.getBlock()).getPath();
            if (FALLING_BLOCK_IDS.contains(blockId)) {
                return true;
            }
            // Stop scanning if we hit a solid non-falling block
            if (!aboveState.isAir() && !FALLING_BLOCK_IDS.contains(blockId)) {
                break;
            }
        }
        return false;
    }

    // --- Vein scanning BFS (delegates to VeinTracker for persistence) ---

    private void scanVein(ServerWorld world, BlockPos orePos) {
        this.veinQueue.clear();
        String oreBlockId = Registries.BLOCK.getId(world.getBlockState(orePos).getBlock()).getPath();

        // Use VeinTracker for persistent tracking
        List<BlockPos> veinBlocks = this.veinTracker.traceVein(world, orePos, oreBlockId);

        // Add all vein blocks except the first one (which is currentTarget)
        for (BlockPos pos : veinBlocks) {
            if (!pos.equals(orePos)) {
                this.veinQueue.add(pos.toImmutable());
            }
        }
    }

    // --- Helper methods ---

    private void resetMiningProgress(CompanionEntity companion, ServerWorld serverWorld) {
        if (this.progressiveMiningPos != null) {
            serverWorld.setBlockBreakingInfo(companion.getId(), this.progressiveMiningPos, -1);
        }
        this.miningProgress = 0.0;
        this.progressiveMiningPos = null;
    }

    private boolean isOreBlock(ServerWorld world, BlockPos pos) {
        String id = Registries.BLOCK.getId(world.getBlockState(pos).getBlock()).getPath();
        return id.contains("ore") || id.contains("debris");
    }

    private boolean isLog(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        return id.contains("log") || id.contains("stem") || id.contains("wood");
    }

    private boolean isTargetBlock(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) return false;

        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        if (isWoodHarvestRequest()) {
            return state.isIn(BlockTags.LOGS)
                || id.endsWith("_stem")
                || id.endsWith("_hyphae")
                || id.equals("bamboo_block");
        }

        for (String resolved : this.resolvedIds) {
            if (matchesResolvedId(id, resolved)) {
                return true;
            }
        }
        return false;
    }

    private boolean isWoodHarvestRequest() {
        String normalized = this.blockId == null ? "" : this.blockId.toLowerCase(java.util.Locale.ROOT).trim();
        return normalized.equals("wood")
            || normalized.equals("log")
            || normalized.equals("tree")
            || normalized.equals("나무")
            || normalized.equals("원목")
            || this.resolvedIds.stream().anyMatch(resolved -> resolved.endsWith("_log") || resolved.endsWith("_stem") || resolved.endsWith("_hyphae"));
    }

    private boolean matchesResolvedId(String blockPath, String resolved) {
        if (blockPath == null || resolved == null || blockPath.isBlank() || resolved.isBlank()) {
            return false;
        }
        if (blockPath.equals(resolved)) {
            return true;
        }
        return blockPath.endsWith("_" + resolved)
            || blockPath.startsWith(resolved + "_");
    }

    private BlockPos findNearestBlock(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos bestExposed = null;
        double bestExposedScore = Double.MAX_VALUE;
        BlockPos bestBuried = null;
        double bestBuriedScore = Double.MAX_VALUE;

        boolean wantLog = isWoodHarvestRequest();

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -SCAN_HEIGHT; dy <= SCAN_HEIGHT; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (!isTargetBlock(world, pos)) continue;

                    // For log/tree targets: skip blocks high up if there's a lower log
                    // in the same column (prefer trunk base so companion can actually reach it)
                    if (wantLog && isLog(world, pos)) {
                        BlockPos trunk = findTrunkBase(world, pos);
                        if (trunk != null && !trunk.equals(pos)) {
                            // There's a lower log in this column; skip this elevated one
                            // (the lower one will be found in a different iteration)
                            continue;
                        }
                    }

                    double distSq = companion.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

                    // Pre-filter unsafe blocks to avoid selecting them
                    if (hasAdjacentLava(world, pos)) continue;

                    boolean exposed = isExposed(world, pos);
                    boolean isOre = isOreBlock(world, pos);

                    if (exposed || !isOre) {
                        // Score: prefer closer, prefer safe (no falling blocks above)
                        double score = distSq;
                        if (hasFallingBlockAbove(world, pos)) score += 500.0; // penalty
                        // For logs, prefer blocks closer to companion's Y level (reachable)
                        if (wantLog) {
                            double yDiff = Math.abs(pos.getY() - center.getY());
                            score += yDiff * 10.0; // penalty for elevation difference
                        }
                        if (score < bestExposedScore) {
                            bestExposedScore = score;
                            bestExposed = pos;
                        }
                    } else {
                        // Buried ore - lower priority
                        if (distSq < bestBuriedScore) {
                            bestBuriedScore = distSq;
                            bestBuried = pos;
                        }
                    }
                }
            }
        }

        // Prefer exposed blocks, fall back to buried
        return bestExposed != null ? bestExposed : bestBuried;
    }

    /**
     * For a log block, find the lowest log in the same column (trunk base).
     * Returns the input pos if it IS the trunk base, or the lowest log position.
     * Returns null if the block below is not a log (meaning this IS the base).
     */
    private BlockPos findTrunkBase(ServerWorld world, BlockPos logPos) {
        BlockPos current = logPos;
        // Walk down to find the lowest log in this column
        for (int i = 0; i < 20; i++) {
            BlockPos below = current.down();
            if (isLog(world, below)) {
                current = below;
            } else {
                break;
            }
        }
        return current;
    }

    /** Check if ore has at least one exposed (air) face (from MiningOreDetector) */
    private static boolean isExposed(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos.north()).isAir()
            || world.getBlockState(pos.south()).isAir()
            || world.getBlockState(pos.east()).isAir()
            || world.getBlockState(pos.west()).isAir()
            || world.getBlockState(pos.up()).isAir()
            || world.getBlockState(pos.down()).isAir();
    }

    private double horizontalDistanceSq(CompanionEntity companion, BlockPos pos) {
        double dx = companion.getX() - (pos.getX() + 0.5);
        double dz = companion.getZ() - (pos.getZ() + 0.5);
        return dx * dx + dz * dz;
    }

    /**
     * Auto-equip the correct tool for the target block by checking companion inventory.
     * Picks the best tool: shovel for dirt/gravel/sand, axe for logs, pickaxe for stone/ore, hoe for leaves.
     */
    private void autoEquipTool(CompanionEntity companion, BlockState state) {
        if (state == null || state.isAir()) return;

        // Determine required tool class
        Class<? extends MiningToolItem> requiredTool = getRequiredToolClass(state);
        if (requiredTool == null) return;

        // Check if already holding the correct tool
        ItemStack mainHand = companion.getStackInHand(Hand.MAIN_HAND);
        if (!mainHand.isEmpty() && requiredTool.isInstance(mainHand.getItem())) {
            return; // already holding correct tool
        }

        // Also check if current tool is suitable (handles enchanted/special tools)
        if (!mainHand.isEmpty() && mainHand.isSuitableFor(state)) {
            return;
        }

        // Search companion inventory for the best matching tool
        var inventory = companion.getCompanionInventory();
        int bestSlot = -1;
        float bestSpeed = 0.0f;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) continue;
            if (requiredTool.isInstance(stack.getItem())) {
                float speed = stack.getMiningSpeedMultiplier(state);
                if (speed > bestSpeed) {
                    bestSpeed = speed;
                    bestSlot = slot;
                }
            }
        }

        if (bestSlot < 0) return; // no matching tool in inventory

        // Stash current hand item back to inventory
        if (!mainHand.isEmpty()) {
            companion.getInventoryController().returnStack(mainHand.copy());
        }

        // Equip the new tool
        ItemStack toolStack = inventory.getStack(bestSlot).copy();
        inventory.setStack(bestSlot, ItemStack.EMPTY);
        companion.equipStack(EquipmentSlot.MAINHAND, toolStack);
    }

    /**
     * Returns the required MiningToolItem subclass for a given block state,
     * or null if fist mining is fine.
     * Uses TagResolver (block tags) first, falls back to string matching.
     */
    private static Class<? extends MiningToolItem> getRequiredToolClass(BlockState state) {
        // Primary: use Minecraft's block tags via TagResolver
        Class<? extends MiningToolItem> tagResult = dev.aicompanion.mod.data.TagResolver.requiredToolClass(state);
        if (tagResult != null) return tagResult;

        // Fallback: string-based matching for modded blocks or edge cases
        Block block = state.getBlock();
        String blockId = Registries.BLOCK.getId(block).getPath();

        if (blockId.contains("log") || blockId.contains("wood") || blockId.contains("plank")
            || blockId.contains("stem") || blockId.contains("hyphae")) {
            return AxeItem.class;
        }

        if (blockId.contains("ore") || blockId.contains("stone")
            || blockId.contains("cobble") || blockId.contains("deepslate")
            || blockId.contains("obsidian") || blockId.contains("debris")
            || blockId.contains("brick") || blockId.contains("concrete")) {
            return PickaxeItem.class;
        }

        return null; // no specific tool needed
    }

    /** Get optimal Y level for an ore type. Returns null if unknown. */
    public static Integer getOptimalDepth(String oreType) {
        if (oreType == null) return null;
        String lower = oreType.toLowerCase(java.util.Locale.ROOT);
        for (Map.Entry<String, Integer> entry : OPTIMAL_DEPTHS.entrySet()) {
            if (lower.contains(entry.getKey().replace("_ore", ""))) {
                return entry.getValue();
            }
        }
        return OPTIMAL_DEPTHS.get(lower);
    }

    private static List<String> resolveBlockIds(String input) {
        if (input == null || input.isBlank()) {
            return List.of("oak_log");
        }
        String normalized = input.toLowerCase(java.util.Locale.ROOT).trim();
        if (ALIASES.containsKey(normalized)) {
            return ALIASES.get(normalized);
        }
        for (var entry : ALIASES.entrySet()) {
            if (normalized.contains(entry.getKey()) || entry.getKey().contains(normalized)) {
                return entry.getValue();
            }
        }
        return List.of(normalized);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Y-level targeting (ported from MiningDepthController)
    // ═══════════════════════════════════════════════════════════════════════

    /** All known ore target Y levels including nether variants. */
    private static final Map<String, Integer> ALL_TARGET_DEPTHS = Map.ofEntries(
        Map.entry("diamond", -59),
        Map.entry("netherite", 15),
        Map.entry("lapis", -1),
        Map.entry("redstone", -58),
        Map.entry("gold", -16),
        Map.entry("nether_gold", 15),
        Map.entry("copper", 48),
        Map.entry("iron", 16),
        Map.entry("emerald", 232),
        Map.entry("quartz", 96),
        Map.entry("coal", 96)
    );

    /**
     * Plan the best Y level for mining a specific resource.
     * Takes nether dimension into account.
     * (Ported from MiningDepthController)
     *
     * @param query the ore/resource name (e.g. "diamond", "netherite", "iron")
     * @param inNether whether the companion is currently in the nether
     * @return the recommended Y coordinate, or null if unknown
     */
    public static Integer getTargetYLevel(String query, boolean inNether) {
        if (query == null || query.isBlank()) {
            return inNether ? 64 : 96; // default: quartz in nether, coal overworld
        }
        String normalized = query.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("netherite") || normalized.contains("ancient_debris")) return 15;
        if (normalized.contains("diamond")) return -59;
        if (normalized.contains("lapis")) return -1;
        if (normalized.contains("redstone")) return -58;
        if (normalized.contains("gold")) return inNether ? 15 : -16;
        if (normalized.contains("copper")) return 48;
        if (normalized.contains("iron")) return 16;
        if (normalized.contains("emerald")) return 232;
        if (normalized.contains("quartz")) return 96;
        if (normalized.contains("coal")) return 96;
        return null;
    }

    /** Get the resource name normalized for depth lookup. */
    public static String normalizeResourceForDepth(String query, boolean inNether) {
        if (query == null || query.isBlank()) return inNether ? "quartz" : "coal";
        String normalized = query.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("netherite") || normalized.contains("ancient_debris")) return "netherite";
        if (normalized.contains("diamond")) return "diamond";
        if (normalized.contains("lapis")) return "lapis";
        if (normalized.contains("redstone")) return "redstone";
        if (normalized.contains("gold")) return inNether ? "nether_gold" : "gold";
        if (normalized.contains("copper")) return "copper";
        if (normalized.contains("iron")) return "iron";
        if (normalized.contains("emerald")) return "emerald";
        if (normalized.contains("quartz")) return "quartz";
        if (normalized.contains("coal")) return "coal";
        return normalized;
    }
}
