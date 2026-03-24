package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class PassiveMobMigrationTracker {
    public static final int MIGRATION_WINDOW_TICKS = 6000;
    private static final double MIGRATION_DISTANCE_THRESHOLD = 8.0D;
    private static final int RUN_INTERVAL = 40;
    private static final int OFFSET = 5;
    private static final int CACHE_VALID_TICKS = 40;

    private final Map<String, List<BlockPos>> lastSeenBySpecies = new LinkedHashMap<>();
    private long lastTrackTick = Long.MIN_VALUE;
    private List<MigrationEvent> cachedEvents = List.of();

    public List<MigrationEvent> trackMigrations(ServerWorld world, BlockPos center, int radius, int windowTicks) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastTrackTick <= CACHE_VALID_TICKS) {
            return this.cachedEvents;
        }
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        Box scanBox = Box.of(center.toCenterPos(), safeRadius * 2.0D, safeRadius * 2.0D, safeRadius * 2.0D);
        Map<String, List<BlockPos>> currentBySpecies = new LinkedHashMap<>();
        for (AnimalEntity animal : world.getEntitiesByClass(AnimalEntity.class, scanBox, AnimalEntity::isAlive)) {
            currentBySpecies.computeIfAbsent(speciesId(animal), ignored -> new ArrayList<>())
                .add(animal.getBlockPos().toImmutable());
        }

        List<MigrationEvent> events = new ArrayList<>();
        for (Map.Entry<String, List<BlockPos>> entry : currentBySpecies.entrySet()) {
            MigrationEvent event = trackMigration(entry.getKey(), this.lastSeenBySpecies.get(entry.getKey()), entry.getValue(), windowTicks);
            if (event.distanceMoved() > 0.0D) {
                events.add(event);
            }
        }
        this.lastSeenBySpecies.clear();
        currentBySpecies.forEach((species, positions) -> this.lastSeenBySpecies.put(species, List.copyOf(positions)));
        this.lastTrackTick = tick;
        this.cachedEvents = List.copyOf(events);
        return this.cachedEvents;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }

    static MigrationEvent trackMigration(String species, List<BlockPos> previousPositions, List<BlockPos> currentPositions, int windowTicks) {
        List<BlockPos> previous = sanitize(previousPositions);
        List<BlockPos> current = sanitize(currentPositions);
        if (species == null || species.isBlank() || previous.isEmpty() || current.isEmpty()) {
            return new MigrationEvent(defaultSpecies(species), BlockPos.ORIGIN, BlockPos.ORIGIN, 0.0D, Math.max(0, windowTicks));
        }
        BlockPos from = centroid(previous);
        BlockPos to = centroid(current);
        double distance = Math.sqrt(from.getSquaredDistance(to));
        if (distance < MIGRATION_DISTANCE_THRESHOLD) {
            distance = 0.0D;
        }
        return new MigrationEvent(defaultSpecies(species), from, to, distance, Math.max(0, windowTicks));
    }

    private static List<BlockPos> sanitize(List<BlockPos> positions) {
        if (positions == null || positions.isEmpty()) {
            return List.of();
        }
        List<BlockPos> sanitized = new ArrayList<>();
        for (BlockPos position : positions) {
            if (position != null) {
                sanitized.add(position.toImmutable());
            }
        }
        return sanitized;
    }

    private static BlockPos centroid(List<BlockPos> positions) {
        int sumX = 0;
        int sumY = 0;
        int sumZ = 0;
        for (BlockPos position : positions) {
            sumX += position.getX();
            sumY += position.getY();
            sumZ += position.getZ();
        }
        int count = positions.size();
        return new BlockPos(sumX / count, sumY / count, sumZ / count);
    }

    private static String speciesId(AnimalEntity animal) {
        return Registries.ENTITY_TYPE.getId(animal.getType()).getPath();
    }

    private static String defaultSpecies(String species) {
        return species == null || species.isBlank() ? "unknown" : species;
    }

    public record MigrationEvent(String species, BlockPos from, BlockPos to, double distanceMoved, int windowTicks) {
        public MigrationEvent {
            species = defaultSpecies(species);
            from = from == null ? BlockPos.ORIGIN : from.toImmutable();
            to = to == null ? BlockPos.ORIGIN : to.toImmutable();
            distanceMoved = Math.max(0.0D, distanceMoved);
            windowTicks = Math.max(0, windowTicks);
        }
    }
}
