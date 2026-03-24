package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

final class AnimalCensus {
    static final int CENSUS_DEFAULT_RADIUS = 48;
    static final long CENSUS_INTERVAL = 400L;
    static final double OVERCROWDING_THRESHOLD = 0.8D;
    static final int UNDERPOPULATED_THRESHOLD = 2;
    static final double CENSUS_RADIUS = 64.0D;

    Map<String, Integer> conductCensus(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return Map.of();
        }
        int normalizedRadius = Math.max(1, radius);
        Map<String, Integer> census = new LinkedHashMap<>();
        for (AnimalEntity animal : world.getEntitiesByClass(
            AnimalEntity.class,
            new Box(center).expand(normalizedRadius),
            entity -> entity != null && entity.isAlive()
        )) {
            String key = net.minecraft.registry.Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
            census.merge(key, 1, Integer::sum);
            census.merge(animal.isBaby() ? key + "_baby" : key + "_adult", 1, Integer::sum);
        }
        return Map.copyOf(census);
    }

    Map<String, Integer> conductCensus(Map<String, Integer> counts) {
        if (counts == null || counts.isEmpty()) {
            return Map.of();
        }
        return Map.copyOf(new LinkedHashMap<>(counts));
    }

    String emitCode(Map<String, Integer> census) {
        Map<String, Integer> safeCensus = census == null ? Map.of() : census;
        int species = (int) safeCensus.keySet().stream().filter(key -> !key.endsWith("_baby") && !key.endsWith("_adult")).count();
        int total = safeCensus.entrySet().stream()
            .filter(entry -> !entry.getKey().endsWith("_baby") && !entry.getKey().endsWith("_adult"))
            .mapToInt(Map.Entry::getValue)
            .sum();
        return "animal:census:species=" + species + ":total=" + total;
    }

    int totalAnimals(Map<String, Integer> census) {
        Map<String, Integer> safeCensus = census == null ? Map.of() : census;
        return safeCensus.entrySet().stream()
            .filter(entry -> !entry.getKey().endsWith("_baby") && !entry.getKey().endsWith("_adult"))
            .mapToInt(Map.Entry::getValue)
            .sum();
    }

    boolean isOvercrowded(int count, int capacity) {
        if (capacity <= 0) {
            return count > 0;
        }
        return ((double) Math.max(0, count) / (double) Math.max(1, capacity)) >= OVERCROWDING_THRESHOLD;
    }
}
