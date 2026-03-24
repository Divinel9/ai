package dev.aicompanion.mod.task.actionloop;

import dev.aicompanion.mod.ai.CompanionPerceptionSystem;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class ScanPhase {
    private static final int BLOCK_SCAN_HORIZONTAL = 8;
    private static final int BLOCK_SCAN_VERTICAL = 4;
    private static final double ENTITY_SCAN_RANGE = 8.0D;

    private final CompanionPerceptionSystem perceptionSystem = new CompanionPerceptionSystem();

    public ScanResult execute(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return ScanResult.empty();
        }
        Box scanBox = new Box(companion.getBlockPos()).expand(ENTITY_SCAN_RANGE, BLOCK_SCAN_VERTICAL, ENTITY_SCAN_RANGE);
        List<LivingEntity> visibleLiving = companion.getWorld().getEntitiesByClass(
            LivingEntity.class,
            scanBox,
            entity -> entity != null
                && entity.isAlive()
                && entity != companion
                && companion.canSee(entity)
                && this.perceptionSystem.hasLineOfSight(companion, entity)
        );
        List<HostileEntity> hostiles = visibleLiving.stream()
            .filter(HostileEntity.class::isInstance)
            .map(HostileEntity.class::cast)
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .toList();
        List<VillagerEntity> villagers = visibleLiving.stream()
            .filter(VillagerEntity.class::isInstance)
            .map(VillagerEntity.class::cast)
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .toList();
        List<ItemEntity> drops = companion.getWorld().getEntitiesByClass(
            ItemEntity.class,
            scanBox,
            entity -> entity != null && entity.isAlive()
        ).stream()
            .sorted(Comparator.comparingDouble(companion::squaredDistanceTo))
            .toList();

        List<VisibleBlock> visibleBlocks = new ArrayList<>();
        BlockPos center = companion.getBlockPos();
        for (BlockPos cursor : BlockPos.iterate(
            center.add(-BLOCK_SCAN_HORIZONTAL, -BLOCK_SCAN_VERTICAL, -BLOCK_SCAN_HORIZONTAL),
            center.add(BLOCK_SCAN_HORIZONTAL, BLOCK_SCAN_VERTICAL, BLOCK_SCAN_HORIZONTAL)
        )) {
            BlockPos candidate = cursor.toImmutable();
            if (!this.perceptionSystem.canSeeBlock(companion, candidate)) {
                continue;
            }
            BlockState state = companion.getWorld().getBlockState(candidate);
            if (state.isAir()) {
                continue;
            }
            String blockId = Registries.BLOCK.getId(state.getBlock()).getPath().toLowerCase(Locale.ROOT);
            String blockKind = classifyBlock(blockId, state);
            if (blockKind.isBlank()) {
                continue;
            }
            visibleBlocks.add(new VisibleBlock(candidate, state, blockKind));
        }
        visibleBlocks.sort(Comparator.comparingDouble(block -> center.getSquaredDistance(block.pos())));
        return new ScanResult(List.copyOf(hostiles), List.copyOf(villagers), List.copyOf(drops), List.copyOf(visibleBlocks));
    }

    private static String classifyBlock(String blockId, BlockState state) {
        if (state.isOf(Blocks.LAVA) || state.isOf(Blocks.LAVA_CAULDRON)) {
            return "lava";
        }
        if (blockId.contains("portal")) {
            return "portal";
        }
        if (blockId.contains("ore")) {
            return "ore";
        }
        if (blockId.contains("log") || blockId.contains("stem") || "wood".equals(RegistryLexicon.resolveBlock(blockId))) {
            return "wood";
        }
        if (state.getBlock() instanceof net.minecraft.block.CropBlock) {
            return "crop";
        }
        if (state.isOf(Blocks.FARMLAND) || state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK)) {
            return "farm_ground";
        }
        return "";
    }

    public record ScanResult(
        List<HostileEntity> hostiles,
        List<VillagerEntity> villagers,
        List<ItemEntity> drops,
        List<VisibleBlock> blocks
    ) {
        public static ScanResult empty() {
            return new ScanResult(List.of(), List.of(), List.of(), List.of());
        }

        public Optional<HostileEntity> nearestHostile() {
            return this.hostiles.stream().findFirst();
        }

        public Optional<ItemEntity> nearestDrop() {
            return this.drops.stream().findFirst();
        }

        public Optional<VisibleBlock> nearestBlockOfKind(String kind) {
            if (kind == null || kind.isBlank()) {
                return Optional.empty();
            }
            return this.blocks.stream()
                .filter(block -> kind.equals(block.kind()))
                .findFirst();
        }
    }

    public record VisibleBlock(BlockPos pos, BlockState state, String kind) {
    }
}
