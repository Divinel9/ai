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
import net.minecraft.block.CropBlock;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

import java.util.List;

/**
 * 다 자란 작물을 수확하는 스킬.
 * - CropBlock.isMature()로 정확한 수확 타이밍
 * - 수확 후 자동 재파종 (씨앗이 드롭에 포함되면)
 * - 특수 작물 처리: 사탕수수(상단만 파괴), 대나무, 호박/수박
 * - 빛 레벨 체크 (MIN_FARM_LIGHT=7)
 * - Block.getDroppedStacks로 드롭 직접 인벤토리 수집
 */
public final class HarvestCropsSkill implements Skill {
    private static final double REACH_SQ = 6.25D;
    private static final int SCAN_RADIUS = 12;
    private static final int MIN_FARM_LIGHT = 7;

    private int harvested;
    private int replanted;
    private BlockPos currentTarget;
    private String cropFilter; // optional: from ctx.args() "crop" or "item" field

    @Override
    public String name() { return "harvest_crops"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("harvest_crops")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(1200)
            .preconditions(Precondition.lifecycleReady(), Precondition.hasFreeSlots(1))
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        if (ctx != null && ctx.args() != null) {
            if (ctx.args().has("crop")) {
                this.cropFilter = ctx.args().get("crop").getAsString();
            } else if (ctx.args().has("item")) {
                this.cropFilter = ctx.args().get("item").getAsString();
            }
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // 타겟 찾기
        if (this.currentTarget == null) {
            this.currentTarget = findHarvestTarget(companion, serverWorld);
            if (this.currentTarget == null) {
                String summary = "harvested " + this.harvested + " crops";
                if (this.replanted > 0) {
                    summary += ", replanted " + this.replanted;
                }
                return this.harvested > 0
                    ? SkillResult.success(summary)
                    : SkillResult.failed(FailureCode.TARGET_GONE, "no_mature_crops", true);
            }
        }

        // 이동
        double distSq = companion.squaredDistanceTo(
            currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5);
        if (distSq > REACH_SQ) {
            companion.getNavigation().startMovingTo(
                currentTarget.getX() + 0.5, currentTarget.getY(), currentTarget.getZ() + 0.5, 1.0);
            return SkillResult.running("moving to crop " + this.harvested, Math.min(0.99f, (float) this.harvested / Math.max(1, SCAN_RADIUS)));
        }

        // 수확
        BlockState state = serverWorld.getBlockState(this.currentTarget);
        companion.swingHand(Hand.MAIN_HAND);

        if (state.getBlock() instanceof CropBlock) {
            // 일반 작물 — 드롭을 인벤토리로 직접 수집
            harvestCropBlock(companion, serverWorld, this.currentTarget, state);
        } else if (isSugarCane(state)) {
            // 사탕수수 — 상단만 파괴, 밑둥 유지
            harvestSugarCane(companion, serverWorld, this.currentTarget);
        } else if (isBamboo(state)) {
            // 대나무 — 상단만 파괴, 밑둥 유지
            harvestBamboo(companion, serverWorld, this.currentTarget);
        } else if (isPumpkinOrMelon(state)) {
            // 호박/수박 — 줄기는 건드리지 않고 열매만 수확
            harvestPumpkinMelon(companion, serverWorld, this.currentTarget, state);
        } else {
            // 기타 — 그냥 파괴
            serverWorld.breakBlock(this.currentTarget, true, companion);
        }

        this.harvested++;
        this.currentTarget = null;

        return SkillResult.running("harvesting " + this.harvested, Math.min(0.99f, (float) this.harvested / Math.max(1, SCAN_RADIUS)));
    }

    /**
     * 일반 CropBlock 수확 + 자동 재파종.
     * Block.getDroppedStacks로 드롭을 계산 -> 인벤토리 직접 추가.
     * 씨앗이 드롭에 포함되면 재파종.
     */
    @Override
    public void cancel() {
        this.harvested = 0;
        this.replanted = 0;
        this.currentTarget = null;
        this.cropFilter = null;
    }

    private void harvestCropBlock(CompanionEntity companion, ServerWorld world, BlockPos pos, BlockState state) {
        // 드롭 계산
        List<ItemStack> drops = Block.getDroppedStacks(state, world, pos, null, companion, ItemStack.EMPTY);

        // 아이템 월드 드롭 없이 파괴
        world.breakBlock(pos, false, companion);

        // 드롭을 인벤토리에 추가 + 씨앗 분리
        ItemStack seedForReplant = ItemStack.EMPTY;
        var inv = companion.getInventoryController();
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) continue;
            // 씨앗 종류면 재파종용으로 1개 분리
            if (seedForReplant.isEmpty() && isSeedItem(drop)) {
                seedForReplant = drop.split(1);
                if (!drop.isEmpty() && inv != null) {
                    inv.add(drop);
                }
            } else if (inv != null) {
                inv.add(drop);
            }
        }

        // 자동 재파종 — 아래가 경작지이고 빛이 충분하면
        if (!seedForReplant.isEmpty()) {
            BlockState soilBelow = world.getBlockState(pos.down());
            int lightLevel = world.getLightLevel(LightType.BLOCK, pos);
            int skyLight = world.getLightLevel(LightType.SKY, pos);
            int effectiveLight = Math.max(lightLevel, skyLight);
            if (soilBelow.isOf(Blocks.FARMLAND) && effectiveLight >= MIN_FARM_LIGHT) {
                // 씨앗에 맞는 작물 블록 재설치
                BlockState cropState = seedToCrop(seedForReplant);
                if (cropState != null) {
                    world.setBlockState(pos, cropState);
                    this.replanted++;
                } else if (inv != null) {
                    // 재파종 못하면 씨앗도 인벤토리에
                    inv.add(seedForReplant);
                }
            } else if (inv != null) {
                inv.add(seedForReplant);
            }
        }
    }

    /**
     * 사탕수수 수확 — 밑둥(1칸)은 남기고 그 위만 파괴
     */
    private void harvestSugarCane(CompanionEntity companion, ServerWorld world, BlockPos bottomPos) {
        // 밑둥 위부터 위로 올라가며 파괴
        BlockPos pos = bottomPos.up();
        while (world.getBlockState(pos).isOf(Blocks.SUGAR_CANE)) {
            world.breakBlock(pos, true, companion);
            pos = pos.up();
        }
    }

    /**
     * 대나무 수확 — 밑둥(1칸)은 남기고 그 위만 파괴
     */
    private void harvestBamboo(CompanionEntity companion, ServerWorld world, BlockPos bottomPos) {
        BlockPos pos = bottomPos.up();
        while (world.getBlockState(pos).isOf(Blocks.BAMBOO)) {
            world.breakBlock(pos, true, companion);
            pos = pos.up();
        }
    }

    /**
     * 호박/수박 수확 — 줄기가 아닌 열매 블록만 수확
     */
    private void harvestPumpkinMelon(CompanionEntity companion, ServerWorld world, BlockPos pos, BlockState state) {
        List<ItemStack> drops = Block.getDroppedStacks(state, world, pos, null, companion, ItemStack.EMPTY);
        world.breakBlock(pos, false, companion);
        var inv = companion.getInventoryController();
        if (inv != null) {
            for (ItemStack drop : drops) {
                if (!drop.isEmpty()) inv.add(drop);
            }
        }
    }

    /**
     * 수확 대상 찾기 — 일반 작물 + 특수 작물 포함
     */
    private BlockPos findHarvestTarget(CompanionEntity companion, ServerWorld world) {
        BlockPos center = companion.getBlockPos();
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);

                    boolean isTarget = false;

                    // 일반 작물 — 다 자란 것만
                    if (state.getBlock() instanceof CropBlock crop && crop.isMature(state)) {
                        isTarget = matchesCropFilter(state);
                    }
                    // 사탕수수 — 2칸 이상이면 밑둥 위치 타겟
                    else if (isSugarCane(state) && isSugarCaneBase(world, pos)) {
                        isTarget = matchesCropFilter(state);
                    }
                    // 대나무 — 2칸 이상이면 밑둥 위치 타겟
                    else if (isBamboo(state) && isBambooBase(world, pos)) {
                        isTarget = matchesCropFilter(state);
                    }
                    // 호박/수박 열매
                    else if (isPumpkinOrMelon(state)) {
                        isTarget = matchesCropFilter(state);
                    }

                    if (isTarget) {
                        double dist = companion.squaredDistanceTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                        if (dist < nearestDist) {
                            nearestDist = dist;
                            nearest = pos;
                        }
                    }
                }
            }
        }
        return nearest;
    }

    /**
     * Check if the given block state matches the crop filter.
     * If no filter is set, all crops match.
     * Maps common crop names (including Korean) to their block types.
     */
    private boolean matchesCropFilter(BlockState state) {
        if (this.cropFilter == null || this.cropFilter.isEmpty()) return true;

        String filter = this.cropFilter.toLowerCase(java.util.Locale.ROOT);
        Block block = state.getBlock();

        // Map filter string to expected block(s)
        return switch (filter) {
            case "wheat", "밀" -> block == Blocks.WHEAT;
            case "carrot", "carrots", "당근" -> block == Blocks.CARROTS;
            case "potato", "potatoes", "감자" -> block == Blocks.POTATOES;
            case "beetroot", "beetroots", "비트", "비트루트" -> block == Blocks.BEETROOTS;
            case "nether_wart", "네더사마귀" -> block == Blocks.NETHER_WART;
            case "sugar_cane", "사탕수수" -> block == Blocks.SUGAR_CANE;
            case "bamboo", "대나무" -> block == Blocks.BAMBOO;
            case "pumpkin", "호박" -> block == Blocks.PUMPKIN;
            case "melon", "수박" -> block == Blocks.MELON;
            default -> {
                // Fallback: check if the block's registry name contains the filter string
                String blockId = Registries.BLOCK.getId(block).getPath();
                yield blockId.contains(filter) || filter.contains(blockId);
            }
        };
    }

    private boolean isSugarCane(BlockState state) {
        return state.isOf(Blocks.SUGAR_CANE);
    }

    private boolean isBamboo(BlockState state) {
        return state.isOf(Blocks.BAMBOO);
    }

    private boolean isPumpkinOrMelon(BlockState state) {
        return state.isOf(Blocks.PUMPKIN) || state.isOf(Blocks.MELON);
    }

    /** 사탕수수의 밑둥인지 확인 (아래가 사탕수수가 아니고, 위에 사탕수수가 있어야 수확 의미) */
    private boolean isSugarCaneBase(ServerWorld world, BlockPos pos) {
        return !world.getBlockState(pos.down()).isOf(Blocks.SUGAR_CANE)
            && world.getBlockState(pos.up()).isOf(Blocks.SUGAR_CANE);
    }

    /** 대나무의 밑둥인지 확인 */
    private boolean isBambooBase(ServerWorld world, BlockPos pos) {
        return !world.getBlockState(pos.down()).isOf(Blocks.BAMBOO)
            && world.getBlockState(pos.up()).isOf(Blocks.BAMBOO);
    }

    /** 아이템이 씨앗류인지 확인 */
    private boolean isSeedItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String id = Registries.ITEM.getId(stack.getItem()).getPath();
        return id.contains("seeds") || id.equals("carrot") || id.equals("potato") || id.equals("beetroot_seeds");
    }

    /** 씨앗 아이템에 맞는 작물 기본 상태 반환 */
    private BlockState seedToCrop(ItemStack seed) {
        if (seed.isEmpty()) return null;
        Item item = seed.getItem();
        if (item == Items.WHEAT_SEEDS) return Blocks.WHEAT.getDefaultState();
        if (item == Items.CARROT) return Blocks.CARROTS.getDefaultState();
        if (item == Items.POTATO) return Blocks.POTATOES.getDefaultState();
        if (item == Items.BEETROOT_SEEDS) return Blocks.BEETROOTS.getDefaultState();
        return null;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Ported from gather/ package: growth monitoring, cactus/sugarcane
    // ═══════════════════════════════════════════════════════════════════════

    // --- Growth Stage Checking (from FarmingGrowthMonitor) ---

    /** Get the current growth stage of a crop at a position. Returns 0 if not a crop. */
    public static int getGrowthStage(BlockPos cropPos, ServerWorld world) {
        if (cropPos == null || world == null) return 0;
        BlockState state = world.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop)) return 0;
        return crop.getAge(state);
    }

    /** Get the max growth stage of a crop at a position. Returns 0 if not a crop. */
    public static int getMaxGrowthStage(BlockPos cropPos, ServerWorld world) {
        if (cropPos == null || world == null) return 0;
        BlockState state = world.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop)) return 0;
        return crop.getMaxAge();
    }

    /** Check if the crop at a position is fully grown. */
    public static boolean isCropMature(BlockPos cropPos, ServerWorld world) {
        if (cropPos == null || world == null) return false;
        BlockState state = world.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop)) return false;
        return crop.isMature(state);
    }

    /** Calculate the growth percentage (0.0 to 1.0) of a crop. */
    public static double getGrowthPercent(BlockPos cropPos, ServerWorld world) {
        if (cropPos == null || world == null) return 0.0;
        BlockState state = world.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop)) return 0.0;
        int maxAge = crop.getMaxAge();
        if (maxAge <= 0) return 0.0;
        return (double) crop.getAge(state) / maxAge;
    }

    // --- Cactus Detection (for cactus farming) ---

    /** Check if the block at pos is a cactus. */
    private boolean isCactus(BlockState state) {
        return state.isOf(Blocks.CACTUS);
    }

    /** Find harvestable cactus (height >= 2, returns bottom cactus that has blocks above it). */
    private boolean isCactusBase(ServerWorld world, BlockPos pos) {
        return !world.getBlockState(pos.down()).isOf(Blocks.CACTUS)
            && world.getBlockState(pos.up()).isOf(Blocks.CACTUS);
    }

    // --- Enhanced sugar cane height check ---

    /** Get the height of a sugar cane column starting from the given base. */
    public static int getSugarCaneHeight(ServerWorld world, BlockPos base) {
        if (world == null || base == null) return 0;
        int height = 0;
        BlockPos pos = base;
        while (world.getBlockState(pos).isOf(Blocks.SUGAR_CANE)) {
            height++;
            pos = pos.up();
        }
        return height;
    }
}
