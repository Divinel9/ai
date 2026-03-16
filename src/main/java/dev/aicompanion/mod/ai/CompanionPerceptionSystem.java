package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class CompanionPerceptionSystem {
    private static final double ENTITY_SCAN_RANGE = 16.0D;
    private static final int BLOCK_SCAN_HORIZONTAL_RANGE = 8;
    private static final int BLOCK_SCAN_VERTICAL_RANGE = 3;

    public CompanionPerceptionSnapshot capture(CompanionEntity companion) {
        List<Entity> nearby = companion.getWorld()
            .getOtherEntities(companion, companion.getBoundingBox().expand(ENTITY_SCAN_RANGE), Entity::isAlive);
        List<String> nearbyEntities = nearby.stream()
            .map(entity -> entity.getType().getTranslationKey())
            .limit(8)
            .toList();
        EntityScanResult entityScan = analyzeNearbyEntities(companion, nearby);
        BlockScanResult blockScan = scanNearbyBlocks(companion.getWorld(), companion.getBlockPos());
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        Optional<PlayerStateSnapshot> playerState = Optional.ofNullable(owner).map(this::capturePlayerState);
        return new CompanionPerceptionSnapshot(
            nearbyEntities,
            blockScan.interactableBlocks(),
            entityScan.nearbyHostiles(),
            entityScan.nearbyPassiveAnimals(),
            entityScan.nearbyVillagers(),
            entityScan.nearbyDroppedItems(),
            blockScan.hazardBlocks(),
            blockScan.cropBlocks(),
            blockScan.farmlandBlocks(),
            blockScan.containerBlocks(),
            blockScan.workstationBlocks(),
            companion.getWorld().isRaining() ? "rain" : "clear",
            companion.getWorld().isNight(),
            companion.getHealth(),
            playerState.map(PlayerStateSnapshot::foodLevel).orElse(20),
            owner == null ? 0.0D : companion.distanceTo(owner),
            owner != null && owner.getBlockPos().isWithinDistance(companion.getBlockPos(), ENTITY_SCAN_RANGE + 2.0D),
            playerState,
            blockScan.nearestCropPos(),
            blockScan.nearestContainerPos(),
            blockScan.nearestWorkstationPos(),
            blockScan.nearestHazardPos(),
            entityScan.nearestPassiveAnimalPos(),
            entityScan.nearestDroppedItemPos(),
            companion.getBlockPos()
        );
    }

    private PlayerStateSnapshot capturePlayerState(ServerPlayerEntity player) {
        return new PlayerStateSnapshot(
            player.getBlockPos(),
            player.getHealth(),
            player.getHungerManager().getFoodLevel(),
            player.isSneaking(),
            player.isSprinting()
        );
    }

    private EntityScanResult analyzeNearbyEntities(CompanionEntity companion, List<Entity> entities) {
        int hostiles = 0;
        int passives = 0;
        int villagers = 0;
        int droppedItems = 0;
        BlockPos nearestPassiveAnimalPos = null;
        double nearestPassiveDistance = Double.MAX_VALUE;
        BlockPos nearestDroppedItemPos = null;
        double nearestDroppedDistance = Double.MAX_VALUE;

        for (Entity entity : entities) {
            if (entity instanceof HostileEntity) {
                hostiles++;
                continue;
            }
            if (entity instanceof MerchantEntity) {
                villagers++;
                continue;
            }
            if (entity instanceof AnimalEntity animal) {
                passives++;
                double distance = companion.squaredDistanceTo(animal);
                if (distance < nearestPassiveDistance) {
                    nearestPassiveDistance = distance;
                    nearestPassiveAnimalPos = animal.getBlockPos().toImmutable();
                }
                continue;
            }
            if (entity instanceof ItemEntity) {
                droppedItems++;
                double distance = companion.squaredDistanceTo(entity);
                if (distance < nearestDroppedDistance) {
                    nearestDroppedDistance = distance;
                    nearestDroppedItemPos = entity.getBlockPos().toImmutable();
                }
            }
        }

        return new EntityScanResult(
            hostiles,
            passives,
            villagers,
            droppedItems,
            Optional.ofNullable(nearestPassiveAnimalPos),
            Optional.ofNullable(nearestDroppedItemPos)
        );
    }

    private BlockScanResult scanNearbyBlocks(World world, BlockPos center) {
        java.util.ArrayList<String> interactables = new java.util.ArrayList<>();
        int hazards = 0;
        int crops = 0;
        int farmland = 0;
        int containers = 0;
        int workstations = 0;
        BlockPos nearestCropPos = null;
        BlockPos nearestContainerPos = null;
        BlockPos nearestWorkstationPos = null;
        BlockPos nearestHazardPos = null;

        for (BlockPos pos : BlockPos.iterate(
            center.add(-BLOCK_SCAN_HORIZONTAL_RANGE, -1, -BLOCK_SCAN_HORIZONTAL_RANGE),
            center.add(BLOCK_SCAN_HORIZONTAL_RANGE, BLOCK_SCAN_VERTICAL_RANGE, BLOCK_SCAN_HORIZONTAL_RANGE)
        )) {
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }

            if (isHazard(state)) {
                hazards++;
                if (nearestHazardPos == null) {
                    nearestHazardPos = pos.toImmutable();
                }
            }
            if (state.getBlock() instanceof CropBlock) {
                crops++;
                if (nearestCropPos == null) {
                    nearestCropPos = pos.toImmutable();
                }
            }
            if (state.getBlock() instanceof FarmlandBlock) {
                farmland++;
            }
            if (isContainerBlock(world, pos, state)) {
                containers++;
                if (nearestContainerPos == null) {
                    nearestContainerPos = pos.toImmutable();
                }
            }
            if (isWorkstation(state)) {
                workstations++;
                if (nearestWorkstationPos == null) {
                    nearestWorkstationPos = pos.toImmutable();
                }
            }
            if (interactables.size() < 12 && isInterestingBlock(world, pos, state)) {
                interactables.add(state.getBlock().getTranslationKey());
            }
        }

        return new BlockScanResult(
            List.copyOf(interactables),
            hazards,
            crops,
            farmland,
            containers,
            workstations,
            Optional.ofNullable(nearestCropPos),
            Optional.ofNullable(nearestContainerPos),
            Optional.ofNullable(nearestWorkstationPos),
            Optional.ofNullable(nearestHazardPos)
        );
    }

    private boolean isInterestingBlock(World world, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity != null) {
            return true;
        }
        return state.isOf(Blocks.CHEST)
            || state.isOf(Blocks.BARREL)
            || state.isOf(Blocks.CRAFTING_TABLE)
            || state.isOf(Blocks.FURNACE)
            || state.isOf(Blocks.BLAST_FURNACE)
            || state.isOf(Blocks.SMOKER)
            || state.getBlock() instanceof BedBlock
            || state.getBlock() instanceof DoorBlock
            || state.getBlock() instanceof TrapdoorBlock
            || state.getBlock() instanceof FenceGateBlock
            || state.getBlock() instanceof LeverBlock
            || state.getBlock() instanceof ButtonBlock
            || state.isOf(Blocks.BELL)
            || state.isOf(Blocks.LECTERN)
            || state.isOf(Blocks.JUKEBOX)
            || state.getBlock() instanceof FarmlandBlock
            || state.getBlock() instanceof CropBlock
            || state.isOf(Blocks.COMPOSTER)
            || state.getBlock() instanceof CampfireBlock
            || state.isOf(Blocks.FIRE)
            || state.getBlock() instanceof NetherPortalBlock;
    }

    private boolean isHazard(BlockState state) {
        return state.isOf(Blocks.LAVA)
            || state.isOf(Blocks.FIRE)
            || state.isOf(Blocks.CAMPFIRE)
            || state.isOf(Blocks.SOUL_CAMPFIRE)
            || state.isOf(Blocks.CACTUS);
    }

    private boolean isContainerBlock(World world, BlockPos pos, BlockState state) {
        return world.getBlockEntity(pos) != null
            || state.isOf(Blocks.CHEST)
            || state.isOf(Blocks.BARREL)
            || state.isOf(Blocks.HOPPER)
            || state.isOf(Blocks.DISPENSER)
            || state.isOf(Blocks.DROPPER);
    }

    private boolean isWorkstation(BlockState state) {
        return state.isOf(Blocks.CRAFTING_TABLE)
            || state.getBlock() instanceof AbstractFurnaceBlock
            || state.isOf(Blocks.SMITHING_TABLE)
            || state.isOf(Blocks.STONECUTTER)
            || state.isOf(Blocks.GRINDSTONE)
            || state.isOf(Blocks.LOOM)
            || state.isOf(Blocks.CARTOGRAPHY_TABLE)
            || state.isOf(Blocks.BREWING_STAND)
            || state.isOf(Blocks.ENCHANTING_TABLE)
            || state.isOf(Blocks.ANVIL)
            || state.isOf(Blocks.CHIPPED_ANVIL)
            || state.isOf(Blocks.DAMAGED_ANVIL);
    }

    private record EntityScanResult(
        int nearbyHostiles,
        int nearbyPassiveAnimals,
        int nearbyVillagers,
        int nearbyDroppedItems,
        Optional<BlockPos> nearestPassiveAnimalPos,
        Optional<BlockPos> nearestDroppedItemPos
    ) {
    }

    private record BlockScanResult(
        List<String> interactableBlocks,
        int hazardBlocks,
        int cropBlocks,
        int farmlandBlocks,
        int containerBlocks,
        int workstationBlocks,
        Optional<BlockPos> nearestCropPos,
        Optional<BlockPos> nearestContainerPos,
        Optional<BlockPos> nearestWorkstationPos,
        Optional<BlockPos> nearestHazardPos
    ) {
    }
}
