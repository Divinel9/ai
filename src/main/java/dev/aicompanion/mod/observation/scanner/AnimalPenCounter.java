package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class AnimalPenCounter {
    public static final int PEN_SEARCH_RADIUS = 32;
    private static final int FENCE_PROXIMITY = 3;

    public List<PenInfo> countAnimalPens(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        Box box = Box.of(center.toCenterPos(), safeRadius * 2.0D, safeRadius * 2.0D, safeRadius * 2.0D);
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, BlockPos> anchors = new LinkedHashMap<>();
        for (AnimalEntity animal : world.getEntitiesByClass(AnimalEntity.class, box, AnimalEntity::isAlive)) {
            if (!hasFenceNearby(world, animal.getBlockPos(), FENCE_PROXIMITY)) {
                continue;
            }
            String species = Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
            counts.merge(species, 1, Integer::sum);
            anchors.putIfAbsent(species, animal.getBlockPos().toImmutable());
        }
        return countAnimalPens(counts, anchors);
    }

    static List<PenInfo> countAnimalPens(Map<String, Integer> counts, Map<String, BlockPos> anchors) {
        if (counts == null || counts.isEmpty()) {
            return List.of();
        }
        List<PenInfo> pens = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            pens.add(new PenInfo(
                anchors == null ? BlockPos.ORIGIN : anchors.getOrDefault(entry.getKey(), BlockPos.ORIGIN),
                entry.getKey(),
                Math.max(0, entry.getValue())));
        }
        return List.copyOf(pens);
    }

    private static boolean hasFenceNearby(ServerWorld world, BlockPos origin, int proximity) {
        for (int dx = -proximity; dx <= proximity; dx++) {
            for (int dz = -proximity; dz <= proximity; dz++) {
                BlockState state = world.getBlockState(origin.add(dx, 0, dz));
                if (state.isOf(Blocks.OAK_FENCE)
                    || state.isOf(Blocks.SPRUCE_FENCE)
                    || state.isOf(Blocks.BIRCH_FENCE)
                    || state.isOf(Blocks.JUNGLE_FENCE)
                    || state.isOf(Blocks.ACACIA_FENCE)
                    || state.isOf(Blocks.DARK_OAK_FENCE)
                    || state.isOf(Blocks.MANGROVE_FENCE)
                    || state.isOf(Blocks.BAMBOO_FENCE)
                    || state.isOf(Blocks.NETHER_BRICK_FENCE)
                    || state.isOf(Blocks.CHERRY_FENCE)
                    || state.isOf(Blocks.CRIMSON_FENCE)
                    || state.isOf(Blocks.WARPED_FENCE)) {
                    return true;
                }
            }
        }
        return false;
    }

    public record PenInfo(BlockPos center, String animalType, int animalCount) {
        public PenInfo {
            center = center == null ? BlockPos.ORIGIN : center.toImmutable();
            animalType = animalType == null || animalType.isBlank() ? "unknown" : animalType;
            animalCount = Math.max(0, animalCount);
        }
    }
}
