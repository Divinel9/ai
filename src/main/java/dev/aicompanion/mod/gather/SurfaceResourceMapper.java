package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import dev.aicompanion.mod.AiCompanionMod;

public final class SurfaceResourceMapper {
    static final int SCAN_RADIUS = 48;
    static final int SCAN_HEIGHT = 10;
    static final int MAX_MAPPED_FEATURES = 128;
    static final int FOREST_TREE_THRESHOLD = 5;
    static final int VILLAGE_BUILDING_THRESHOLD = 3;

    enum SurfaceFeatureType { FOREST, FLOWER_FIELD, ANIMAL_HERD, VILLAGE, WATER_BODY, DESERT, MUSHROOM_PATCH }
    record SurfaceFeature(BlockPos position, SurfaceFeatureType type, String detail, int size) {}
    record SurfaceMap(List<SurfaceFeature> features, int forestCount, int villageCount, int animalHerdCount, String statusCode) {}

    SurfaceMap mapArea(ServerWorld world, BlockPos center) {
        try {
            if (world == null || center == null) {
                return new SurfaceMap(List.of(), 0, 0, 0, "surface:error:null");
            }
            List<SurfaceFeature> features = new ArrayList<>();
            int forests = 0;
            int villages = 0;
            int herds = 0;

            forests = scanForests(world, center, features);
            villages = scanVillages(world, center, features);
            herds = scanAnimalHerds(world, center, features);
            scanFlowerFields(world, center, features);
            scanWaterBodies(world, center, features);

            return new SurfaceMap(features, forests, villages, herds,
                "surface:ok:forests=" + forests + ":villages=" + villages + ":herds=" + herds);
        } catch (Exception e) {
            return new SurfaceMap(List.of(), 0, 0, 0, "surface:error:" + e.getMessage());
        }
    }

    Map<String, Integer> countAnimalsByType(ServerWorld world, BlockPos center) {
        try {
            if (world == null || center == null) return Map.of();
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (AnimalEntity animal : world.getEntitiesByClass(
                AnimalEntity.class,
                new Box(center).expand(SCAN_RADIUS),
                e -> e != null && e.isAlive()
            )) {
                String type = Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
                counts.merge(type, 1, Integer::sum);
            }
            return Map.copyOf(counts);
        } catch (Exception e) {
            return Map.of();
        }
    }

    String emitCode(SurfaceMap map) {
        if (map == null) return "surface:none";
        return map.statusCode();
    }

    private int scanForests(ServerWorld world, BlockPos center, List<SurfaceFeature> features) {
        int forests = 0;
        try {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 16) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 16) {
                    if (features.size() >= MAX_MAPPED_FEATURES) return forests;
                    BlockPos pos = center.add(dx, 0, dz);
                    int treeCount = 0;
                    for (int tx = -8; tx <= 8; tx += 3) {
                        for (int tz = -8; tz <= 8; tz += 3) {
                            for (int ty = 0; ty <= SCAN_HEIGHT; ty++) {
                                if (world.getBlockState(pos.add(tx, ty, tz)).isIn(BlockTags.LOGS)) {
                                    treeCount++;
                                    break;
                                }
                            }
                        }
                    }
                    if (treeCount >= FOREST_TREE_THRESHOLD) {
                        features.add(new SurfaceFeature(pos, SurfaceFeatureType.FOREST, "forest:" + treeCount, treeCount));
                        forests++;
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SurfaceResourceMapper] Swallowed exception", ignored);
        }
        return forests;
    }

    private int scanVillages(ServerWorld world, BlockPos center, List<SurfaceFeature> features) {
        int villages = 0;
        try {
            List<VillagerEntity> villagers = world.getEntitiesByClass(
                VillagerEntity.class,
                new Box(center).expand(SCAN_RADIUS),
                e -> e != null && e.isAlive()
            );
            if (villagers.size() >= VILLAGE_BUILDING_THRESHOLD) {
                BlockPos villageCenter = villagers.get(0).getBlockPos();
                features.add(new SurfaceFeature(villageCenter, SurfaceFeatureType.VILLAGE, "village:" + villagers.size(), villagers.size()));
                villages++;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SurfaceResourceMapper] Swallowed exception", ignored);
        }
        return villages;
    }

    private int scanAnimalHerds(ServerWorld world, BlockPos center, List<SurfaceFeature> features) {
        int herds = 0;
        try {
            Map<String, List<BlockPos>> groups = new LinkedHashMap<>();
            for (AnimalEntity animal : world.getEntitiesByClass(
                AnimalEntity.class,
                new Box(center).expand(SCAN_RADIUS),
                e -> e != null && e.isAlive()
            )) {
                String type = Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
                groups.computeIfAbsent(type, k -> new ArrayList<>()).add(animal.getBlockPos());
            }
            for (Map.Entry<String, List<BlockPos>> entry : groups.entrySet()) {
                if (entry.getValue().size() >= 3 && features.size() < MAX_MAPPED_FEATURES) {
                    BlockPos herdCenter = entry.getValue().get(0);
                    features.add(new SurfaceFeature(herdCenter, SurfaceFeatureType.ANIMAL_HERD,
                        entry.getKey() + ":" + entry.getValue().size(), entry.getValue().size()));
                    herds++;
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SurfaceResourceMapper] Swallowed exception", ignored);
        }
        return herds;
    }

    private void scanFlowerFields(ServerWorld world, BlockPos center, List<SurfaceFeature> features) {
        try {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 16) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 16) {
                    if (features.size() >= MAX_MAPPED_FEATURES) return;
                    BlockPos pos = center.add(dx, 0, dz);
                    int flowers = 0;
                    for (int fx = -8; fx <= 8; fx += 2) {
                        for (int fz = -8; fz <= 8; fz += 2) {
                            for (int fy = -2; fy <= 4; fy++) {
                                if (world.getBlockState(pos.add(fx, fy, fz)).isIn(BlockTags.FLOWERS)) {
                                    flowers++;
                                }
                            }
                        }
                    }
                    if (flowers >= 5) {
                        features.add(new SurfaceFeature(pos, SurfaceFeatureType.FLOWER_FIELD, "flowers:" + flowers, flowers));
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SurfaceResourceMapper] Swallowed exception", ignored);
        }
    }

    private void scanWaterBodies(ServerWorld world, BlockPos center, List<SurfaceFeature> features) {
        try {
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 16) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 16) {
                    if (features.size() >= MAX_MAPPED_FEATURES) return;
                    BlockPos pos = center.add(dx, 0, dz);
                    int water = 0;
                    for (int wx = -4; wx <= 4; wx++) {
                        for (int wz = -4; wz <= 4; wz++) {
                            if (world.getBlockState(pos.add(wx, 0, wz)).isOf(Blocks.WATER)) {
                                water++;
                            }
                        }
                    }
                    if (water >= 10) {
                        features.add(new SurfaceFeature(pos, SurfaceFeatureType.WATER_BODY, "water:" + water, water));
                    }
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SurfaceResourceMapper] Swallowed exception", ignored);
        }
    }
}
