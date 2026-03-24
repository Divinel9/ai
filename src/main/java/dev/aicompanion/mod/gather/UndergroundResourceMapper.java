package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SpawnerBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class UndergroundResourceMapper {
    static final int SCAN_RADIUS = 24;
    static final int SCAN_DEPTH = 32;
    static final int CAVE_AIR_THRESHOLD = 10;
    static final int MAX_MAPPED_FEATURES = 128;

    enum FeatureType { CAVE, ORE_VEIN, SPAWNER, LAVA_POOL, WATER_POOL, MINESHAFT }
    record MappedFeature(BlockPos position, FeatureType type, String detail, int size) {}
    record UndergroundMap(List<MappedFeature> features, int caveCount, int oreVeinCount, int spawnerCount, String statusCode) {}

    UndergroundMap mapArea(ServerWorld world, BlockPos center) {
        try {
            if (world == null || center == null) {
                return new UndergroundMap(List.of(), 0, 0, 0, "underground:error:null");
            }
            List<MappedFeature> features = new ArrayList<>();
            int caves = 0;
            int ores = 0;
            int spawners = 0;
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 4) {
                for (int dy = -SCAN_DEPTH; dy <= 0; dy += 4) {
                    for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 4) {
                        if (features.size() >= MAX_MAPPED_FEATURES) {
                            break;
                        }
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = world.getBlockState(pos);
                        if (state.isAir()) {
                            int airCount = countAir(world, pos);
                            if (airCount >= CAVE_AIR_THRESHOLD) {
                                features.add(new MappedFeature(pos, FeatureType.CAVE, "cave_system", airCount));
                                caves++;
                            }
                        } else if (isOre(state)) {
                            String oreName = classifyOre(state);
                            features.add(new MappedFeature(pos, FeatureType.ORE_VEIN, oreName, 1));
                            ores++;
                        } else if (state.getBlock() instanceof SpawnerBlock) {
                            features.add(new MappedFeature(pos, FeatureType.SPAWNER, "mob_spawner", 1));
                            spawners++;
                        } else if (state.isOf(Blocks.LAVA)) {
                            features.add(new MappedFeature(pos, FeatureType.LAVA_POOL, "lava", 1));
                        }
                    }
                }
            }
            return new UndergroundMap(features, caves, ores, spawners,
                "underground:ok:caves=" + caves + ":ores=" + ores + ":spawners=" + spawners);
        } catch (Exception e) {
            return new UndergroundMap(List.of(), 0, 0, 0, "underground:error:" + e.getMessage());
        }
    }

    List<MappedFeature> findOreVeins(ServerWorld world, BlockPos center) {
        try {
            UndergroundMap map = mapArea(world, center);
            List<MappedFeature> ores = new ArrayList<>();
            for (MappedFeature feature : map.features()) {
                if (feature.type() == FeatureType.ORE_VEIN) {
                    ores.add(feature);
                }
            }
            return ores;
        } catch (Exception e) {
            return List.of();
        }
    }

    List<MappedFeature> findSpawners(ServerWorld world, BlockPos center) {
        try {
            UndergroundMap map = mapArea(world, center);
            List<MappedFeature> result = new ArrayList<>();
            for (MappedFeature feature : map.features()) {
                if (feature.type() == FeatureType.SPAWNER) {
                    result.add(feature);
                }
            }
            return result;
        } catch (Exception e) {
            return List.of();
        }
    }

    String emitCode(UndergroundMap map) {
        if (map == null) return "underground:none";
        return map.statusCode();
    }

    private int countAir(ServerWorld world, BlockPos pos) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (world.getBlockState(pos.add(dx, dy, dz)).isAir()) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private boolean isOre(BlockState state) {
        return state.isOf(Blocks.IRON_ORE) || state.isOf(Blocks.DEEPSLATE_IRON_ORE)
            || state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE)
            || state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)
            || state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE)
            || state.isOf(Blocks.COPPER_ORE) || state.isOf(Blocks.DEEPSLATE_COPPER_ORE)
            || state.isOf(Blocks.LAPIS_ORE) || state.isOf(Blocks.DEEPSLATE_LAPIS_ORE)
            || state.isOf(Blocks.REDSTONE_ORE) || state.isOf(Blocks.DEEPSLATE_REDSTONE_ORE)
            || state.isOf(Blocks.EMERALD_ORE) || state.isOf(Blocks.DEEPSLATE_EMERALD_ORE);
    }

    private String classifyOre(BlockState state) {
        if (state.isOf(Blocks.IRON_ORE) || state.isOf(Blocks.DEEPSLATE_IRON_ORE)) return "iron";
        if (state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE)) return "gold";
        if (state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)) return "diamond";
        if (state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE)) return "coal";
        if (state.isOf(Blocks.COPPER_ORE) || state.isOf(Blocks.DEEPSLATE_COPPER_ORE)) return "copper";
        if (state.isOf(Blocks.LAPIS_ORE) || state.isOf(Blocks.DEEPSLATE_LAPIS_ORE)) return "lapis";
        if (state.isOf(Blocks.REDSTONE_ORE) || state.isOf(Blocks.DEEPSLATE_REDSTONE_ORE)) return "redstone";
        if (state.isOf(Blocks.EMERALD_ORE) || state.isOf(Blocks.DEEPSLATE_EMERALD_ORE)) return "emerald";
        return "unknown";
    }
}
