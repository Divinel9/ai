package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class FarmingTaskController {
    private final InventoryController inventoryController;

    public FarmingTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void tick(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.FARMING_ASSIST) {
            return;
        }

        String action = companion.getBehaviorSettings().getRequestedFarmingAction();
        if ("prepare_farmland".equals(action)) {
            tickPrepareFarmland(companion);
            return;
        }
        if ("plant_crops".equals(action)) {
            tickPlantCrops(companion);
            return;
        }
        if ("harvest_ripe".equals(action)) {
            tickHarvestRipe(companion);
            return;
        }
        clear(companion);
    }

    private void tickPrepareFarmland(CompanionEntity companion) {
        ensurePreferredCropTarget(companion);
        BlockPos tillPos = findNearbyTillableSoil(companion);
        if (tillPos == null) {
            recordFailure(companion, "Wanted to prepare farmland, but no nearby tillable soil was found");
            AiCompanionMod.LOGGER.info("Farming result: no nearby tillable soil for prepare_farmland");
            clear(companion);
            return;
        }

        BlockPos cropPos = tillPos.up();
        if (companion.squaredDistanceTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D, 1.0D);
            return;
        }

        if (!canTillFarmland(companion)) {
            recordFailure(companion, "Wanted to prepare farmland, but no hoe was available");
            AiCompanionMod.LOGGER.info("Farming result: no hoe available for prepare_farmland");
            clear(companion);
            return;
        }

        companion.getWorld().setBlockState(tillPos, Blocks.FARMLAND.getDefaultState());
        if (!didPrepareFarmland(companion.getWorld().getBlockState(tillPos))) {
            recordFailure(companion, "Wanted to prepare farmland, but the soil did not change into farmland");
            AiCompanionMod.LOGGER.info("Farming result: farmland preparation did not verify at={}", tillPos.toShortString());
            clear(companion);
            return;
        }

        String cropTarget = blankToDash(companion.getBehaviorSettings().getRequestedFarmingTarget());
        String summary = "Prepared nearby farmland for " + cropTarget;
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Prepared nearby farmland for crop target: " + cropTarget,
            3,
            companion.getWorld().getTime(),
            tillPos
        );
        companion.getMemorySystem().recordActionOutcome(
            "farm_prepare",
            true,
            companion.getWorld().getTime(),
            tillPos,
            summary
        );
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary("farm:prepared:" + cropTarget);
        AiCompanionMod.LOGGER.info("Farming result: prepared farmland at={}, target={}", tillPos.toShortString(), cropTarget);
        clear(companion);
    }

    private void tickPlantCrops(CompanionEntity companion) {
        ensurePreferredCropTarget(companion);
        BlockPos farmlandPos = findNearbyPlantableFarmland(companion);
        if (farmlandPos == null) {
            recordFailure(companion, "Wanted to plant crops, but no empty nearby farmland was found");
            AiCompanionMod.LOGGER.info("Farming result: no empty nearby farmland for plant_crops");
            clear(companion);
            return;
        }

        BlockPos cropPos = farmlandPos.up();
        if (companion.squaredDistanceTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D, 1.0D);
            return;
        }

        String target = companion.getBehaviorSettings().getRequestedFarmingTarget();
        this.inventoryController.extractPlantableCrop(target).ifPresentOrElse(planting -> {
            companion.getWorld().setBlockState(cropPos, planting.cropState());
            if (!didPlantCrop(planting.cropState(), companion.getWorld().getBlockState(cropPos))) {
                recordFailure(companion, "Wanted to plant crops, but the crop placement did not verify");
                AiCompanionMod.LOGGER.info("Farming result: crop placement did not verify at={}", cropPos.toShortString());
                clear(companion);
                return;
            }

            String summary = "Planted " + planting.cropType() + " on nearby farmland";
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Planted crops on nearby farmland: " + planting.cropType(),
                3,
                companion.getWorld().getTime(),
                cropPos
            );
            companion.getMemorySystem().recordActionOutcome(
                "farm_plant",
                true,
                companion.getWorld().getTime(),
                cropPos,
                summary
            );
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
            companion.getMemorySystem().recordActionOutcome(
                "farm_plant_" + planting.cropType(),
                true,
                companion.getWorld().getTime(),
                cropPos,
                "Planted preferred crop " + planting.cropType()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("farm:planted:" + planting.cropType());
            AiCompanionMod.LOGGER.info(
                "Farming result: planted crop at={}, target={}",
                cropPos.toShortString(),
                planting.cropType()
            );
            clear(companion);
        }, () -> {
            recordFailure(companion, "Wanted to plant crops, but no matching carried seeds or crops were available");
            AiCompanionMod.LOGGER.info("Farming result: no matching carried crop target={}", blankToDash(target));
            clear(companion);
        });
    }

    private void tickHarvestRipe(CompanionEntity companion) {
        ensurePreferredCropTarget(companion);
        BlockPos cropPos = findNearbyRipeCrop(companion, companion.getBehaviorSettings().getRequestedFarmingTarget());
        if (cropPos == null) {
            recordFailure(companion, "Wanted to harvest crops, but no matching ripe nearby crop was found");
            AiCompanionMod.LOGGER.info(
                "Farming result: no ripe crop nearby target={}",
                blankToDash(companion.getBehaviorSettings().getRequestedFarmingTarget())
            );
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D, 1.0D);
            return;
        }

        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            clear(companion);
            return;
        }

        BlockState state = serverWorld.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMature(state)) {
            clear(companion);
            return;
        }

        List<ItemStack> drops = BlockStateUtil.getDroppedStacks(serverWorld, cropPos, state, companion);
        serverWorld.breakBlock(cropPos, false, companion);
        for (ItemStack drop : drops) {
            this.inventoryController.add(drop);
        }
        boolean replanted = false;
        if (companion.getBehaviorSettings().isRequestedFarmingReplant()
            && serverWorld.getBlockState(cropPos.down()).isOf(Blocks.FARMLAND)
            && serverWorld.getBlockState(cropPos).isAir()) {
            replanted = this.inventoryController.extractPlantableCrop(companion.getBehaviorSettings().getRequestedFarmingTarget())
                .map(replant -> {
                    serverWorld.setBlockState(cropPos, replant.cropState());
                    return true;
                })
                .orElse(false);
        }
        if (!didVerifyHarvestResult(state, serverWorld.getBlockState(cropPos), replanted)) {
            recordFailure(companion, "Wanted to harvest crops, but the harvested crop state did not verify");
            AiCompanionMod.LOGGER.info("Farming result: harvest did not verify at={}", cropPos.toShortString());
            clear(companion);
            return;
        }

        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Harvested nearby ripe crop: " + state.getBlock().getName().getString(),
            3,
            companion.getWorld().getTime(),
            cropPos
        );
        String harvestSummary = "Harvested ripe crop near " + cropPos.toShortString();
        companion.getMemorySystem().recordActionOutcome(
            "farm_harvest",
            true,
            companion.getWorld().getTime(),
            cropPos,
            harvestSummary
        );
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, harvestSummary);
        String harvestedType = cropTypeFor(state);
        companion.getMemorySystem().recordActionOutcome(
            "farm_harvest_" + harvestedType,
            true,
            companion.getWorld().getTime(),
            cropPos,
            "Harvested preferred crop " + harvestedType
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary("farm:harvested:" + harvestedType);
        AiCompanionMod.LOGGER.info(
            "Farming result: harvested ripe crop at={}, target={}",
            cropPos.toShortString(),
            blankToDash(companion.getBehaviorSettings().getRequestedFarmingTarget())
        );
        clear(companion);
    }

    private BlockPos findNearbyTillableSoil(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        BlockPos remembered = rememberedFarmAnchor(companion, center);
        if (remembered != null) {
            for (BlockPos pos : BlockPos.iterate(remembered.add(-3, -1, -3), remembered.add(3, 1, 3))) {
                if (isTillableSoil(companion, pos)) {
                    return pos.toImmutable();
                }
            }
        }
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 1, 4))) {
            if (isTillableSoil(companion, pos)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private boolean isTillableSoil(CompanionEntity companion, BlockPos pos) {
        BlockState state = companion.getWorld().getBlockState(pos);
        if (!(state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.DIRT_PATH))) {
            return false;
        }
        return companion.getWorld().getBlockState(pos.up()).isAir();
    }

    private boolean canTillFarmland(CompanionEntity companion) {
        if (companion.getMainHandStack().getItem().toString().contains("hoe") || companion.getOffHandStack().getItem().toString().contains("hoe")) {
            return true;
        }
        return this.inventoryController.extractEquipment("hoe")
            .map(equipped -> {
                this.inventoryController.returnStack(equipped.stack());
                return true;
            })
            .orElse(false);
    }

    private BlockPos findNearbyPlantableFarmland(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        BlockPos remembered = rememberedFarmAnchor(companion, center);
        if (remembered != null) {
            for (BlockPos pos : BlockPos.iterate(remembered.add(-3, -1, -3), remembered.add(3, 1, 3))) {
                if (companion.getWorld().getBlockState(pos).isOf(Blocks.FARMLAND) && companion.getWorld().getBlockState(pos.up()).isAir()) {
                    return pos.toImmutable();
                }
            }
        }
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 1, 4))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.FARMLAND) && companion.getWorld().getBlockState(pos.up()).isAir()) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyRipeCrop(CompanionEntity companion, String target) {
        BlockPos center = companion.getBlockPos();
        BlockPos remembered = rememberedFarmAnchor(companion, center);
        if (remembered != null) {
            for (BlockPos pos : BlockPos.iterate(remembered.add(-3, -1, -3), remembered.add(3, 2, 3))) {
                BlockState state = companion.getWorld().getBlockState(pos);
                if (state.getBlock() instanceof CropBlock crop && crop.isMature(state) && matchesCropTarget(state, target)) {
                    return pos.toImmutable();
                }
            }
        }
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMature(state)) {
                continue;
            }
            if (matchesCropTarget(state, target)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos rememberedFarmAnchor(CompanionEntity companion, BlockPos center) {
        return companion.getMemorySystem().snapshotPointsOfInterest().stream()
            .filter(poi -> "farm".equals(poi.kind()) && poi.position().isWithinDistance(center, 16.0D))
            .map(poi -> poi.position().toImmutable())
            .findFirst()
            .orElse(null);
    }

    private boolean matchesCropTarget(BlockState state, String target) {
        if (target == null || target.isBlank() || "crop".equals(target) || "seed".equals(target) || "wheat_seed".equals(target)) {
            return true;
        }
        if (state.isOf(Blocks.WHEAT)) {
            return "wheat".equals(target);
        }
        if (state.isOf(Blocks.CARROTS)) {
            return "carrot".equals(target);
        }
        if (state.isOf(Blocks.POTATOES)) {
            return "potato".equals(target);
        }
        if (state.isOf(Blocks.BEETROOTS)) {
            return "beetroot".equals(target);
        }
        return false;
    }

    private void recordFailure(CompanionEntity companion, String summary) {
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            summary,
            2,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome("farm_action", false, companion.getWorld().getTime(), companion.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary("farm:failed");
        companion.getMemorySystem().setActionCooldown("farm_action", companion.getWorld().getTime() + 160L);
    }

    static boolean didPrepareFarmland(BlockState state) {
        return state != null && state.isOf(Blocks.FARMLAND);
    }

    static boolean didPlantCrop(BlockState expected, BlockState actual) {
        return expected != null && actual != null && actual.isOf(expected.getBlock());
    }

    static boolean didVerifyHarvestResult(BlockState beforeState, BlockState afterState, boolean replanted) {
        if (beforeState == null || afterState == null) {
            return false;
        }
        if (!(beforeState.getBlock() instanceof CropBlock crop) || !crop.isMature(beforeState)) {
            return false;
        }
        return replanted
            ? afterState.getBlock() instanceof CropBlock && !afterState.isAir()
            : !afterState.isOf(beforeState.getBlock());
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedFarmingAction("");
        companion.getBehaviorSettings().setRequestedFarmingTarget("");
        companion.getBehaviorSettings().setRequestedFarmingReplant(false);
        companion.getBehaviorSettings().setCurrentDirective(companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway()));
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static final class BlockStateUtil {
        private static List<ItemStack> getDroppedStacks(ServerWorld world, BlockPos pos, BlockState state, CompanionEntity companion) {
            return net.minecraft.block.Block.getDroppedStacks(state, world, pos, null, companion, ItemStack.EMPTY);
        }
    }

    private void ensurePreferredCropTarget(CompanionEntity companion) {
        if (!companion.getBehaviorSettings().getRequestedFarmingTarget().isBlank()) {
            return;
        }
        String preferred = preferredCropType(companion);
        if (!preferred.isBlank()) {
            companion.getBehaviorSettings().setRequestedFarmingTarget(preferred);
        }
    }

    private String preferredCropType(CompanionEntity companion) {
        List<String> candidates = List.of("wheat", "carrot", "potato", "beetroot");
        return candidates.stream()
            .max(java.util.Comparator.comparingDouble(crop ->
                preferredCropScore(companion, crop)))
            .orElse("");
    }

    private double preferredCropScore(CompanionEntity companion, String crop) {
        double memoryScore = companion.getMemorySystem().getActionOutcome("farm_harvest_" + crop).successRate()
            + companion.getMemorySystem().getActionOutcome("farm_plant_" + crop).successRate();
        double inventoryBias = crop.equals(this.inventoryController.preferredPlantingTarget()) ? 0.35D : 0.0D;
        double settledBias = "settled".equals(companion.getHabitAnalyzer().snapshot().homeStyle()) ? 0.1D : 0.0D;
        return memoryScore + inventoryBias + settledBias;
    }

    private String cropTypeFor(BlockState state) {
        if (state.isOf(Blocks.WHEAT)) {
            return "wheat";
        }
        if (state.isOf(Blocks.CARROTS)) {
            return "carrot";
        }
        if (state.isOf(Blocks.POTATOES)) {
            return "potato";
        }
        if (state.isOf(Blocks.BEETROOTS)) {
            return "beetroot";
        }
        return "crop";
    }
}
