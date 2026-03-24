package dev.aicompanion.mod.observation.hazard;

import java.util.List;
import java.util.Optional;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;

public final class SafeZoneDetector {
    public static final int SAFE_ZONE_MIN_SIZE = 3;
    public static final int SAFE_ZONE_SCAN_RADIUS = 32;
    private static final int MIN_LIGHT_LEVEL = 7;
    private static final int MIN_SAFE_AREA_SIZE = 9;
    private static final int MAX_SAFETY_SCORE = 100;
    private static final int SHELTER_SCORE = 35;
    private static final int WALL_SCORE = 25;
    private static final int HOSTILE_PENALTY = 20;
    private static final int LIGHT_MULTIPLIER = 5;
    private static final double HOSTILE_CLEAR_RADIUS = 10.0D;

    public Optional<String> detect(BlockPos center, EnvironmentRiskMap riskMap) {
        if (center == null || riskMap == null) {
            return Optional.empty();
        }
        if (riskMap.getRiskScore(center) >= EnvironmentRiskMap.HIGH_RISK_THRESHOLD) {
            return Optional.empty();
        }
        int safeTiles = 0;
        int nearbyHighRisk = 0;
        int totalRisk = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int risk = riskMap.getRiskScore(center.add(dx, 0, dz));
                totalRisk += risk;
                if (risk >= EnvironmentRiskMap.HIGH_RISK_THRESHOLD) {
                    nearbyHighRisk++;
                } else {
                    safeTiles++;
                }
            }
        }
        if (safeTiles < 5) {
            return Optional.empty();
        }
        int averageRisk = totalRisk / MIN_SAFE_AREA_SIZE;
        int effectiveLight = Math.max(MIN_LIGHT_LEVEL, 15 - (averageRisk / 8));
        int score = Math.max(0, getSafetyScore(effectiveLight, nearbyHighRisk == 0, nearbyHighRisk) - averageRisk - (nearbyHighRisk * 8));
        return Optional.of("observation:safe_zone:pos="
            + center.getX() + "," + center.getY() + "," + center.getZ()
            + ":size=" + safeTiles
            + ":score=" + score
            + ":risk=" + averageRisk);
    }

    public List<BlockPos> findSafeZones(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return List.of();
        }
        java.util.List<BlockPos> zones = new java.util.ArrayList<>();
        for (int dx = -SAFE_ZONE_SCAN_RADIUS; dx <= SAFE_ZONE_SCAN_RADIUS; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -SAFE_ZONE_SCAN_RADIUS; dz <= SAFE_ZONE_SCAN_RADIUS; dz++) {
                    BlockPos candidate = center.add(dx, dy, dz);
                    if (evaluateSafety(world, candidate) < 0.55D) {
                        continue;
                    }
                    if (zones.stream().noneMatch(existing -> existing.isWithinDistance(candidate, 3.0D))) {
                        zones.add(candidate.toImmutable());
                    }
                }
            }
        }
        zones.sort(java.util.Comparator
            .comparingDouble((BlockPos pos) -> center.getSquaredDistance(pos))
            .thenComparing((left, right) -> Double.compare(evaluateSafety(world, right), evaluateSafety(world, left))));
        return List.copyOf(zones);
    }

    public boolean isSafeZone(int lightLevel, boolean hasShelter, boolean hasWalls, int nearbyHostiles) {
        return lightLevel >= MIN_LIGHT_LEVEL && hasShelter && hasWalls && nearbyHostiles <= 0;
    }

    public int getSafetyScore(int light, boolean shelter, int hostiles) {
        int normalizedLight = Math.max(0, Math.min(MIN_LIGHT_LEVEL * 2, light));
        int score = Math.min(MAX_SAFETY_SCORE, normalizedLight * LIGHT_MULTIPLIER);
        if (shelter) {
            score += SHELTER_SCORE;
        }
        if (hostiles <= 0) {
            score += WALL_SCORE;
        } else {
            score -= Math.min(MAX_SAFETY_SCORE, hostiles * HOSTILE_PENALTY);
        }
        return Math.max(0, Math.min(MAX_SAFETY_SCORE, score));
    }

    public BlockPos findNearestSafe(BlockPos current, List<BlockPos> candidates) {
        if (current == null || candidates == null || candidates.isEmpty()) {
            return current;
        }
        BlockPos nearest = current;
        long bestDistance = Long.MAX_VALUE;
        for (BlockPos candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            long distance = (long) current.getSquaredDistance(candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = candidate;
            }
        }
        return nearest;
    }

    public double evaluateSafety(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return 0.0D;
        }
        int safeTiles = 0;
        int litTiles = 0;
        int roofTiles = 0;
        int wallTiles = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos floor = center.add(dx, -1, dz);
                BlockPos feet = center.add(dx, 0, dz);
                BlockPos head = center.add(dx, 1, dz);
                if (!world.getBlockState(floor).blocksMovement()) {
                    return 0.0D;
                }
                if (!world.getBlockState(feet).isAir() || !world.getBlockState(head).isAir()) {
                    return 0.0D;
                }
                if (world.getLightLevel(LightType.BLOCK, feet) >= MIN_LIGHT_LEVEL) {
                    litTiles++;
                }
                if (hasRoof(world, feet)) {
                    roofTiles++;
                }
                if (wallCount(world, feet) >= 2) {
                    wallTiles++;
                }
                safeTiles++;
            }
        }
        if (safeTiles < MIN_SAFE_AREA_SIZE) {
            return 0.0D;
        }
        int hostileCount = world.getEntitiesByClass(HostileEntity.class, new Box(center).expand(HOSTILE_CLEAR_RADIUS), HostileEntity::isAlive).size();
        if (hostileCount > 0) {
            return 0.0D;
        }
        int surfaceY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, center.getX(), center.getZ()) - 1;
        double lightScore = litTiles / (double) MIN_SAFE_AREA_SIZE;
        double roofScore = roofTiles / (double) MIN_SAFE_AREA_SIZE;
        double wallScore = wallTiles / (double) MIN_SAFE_AREA_SIZE;
        double undergroundBonus = center.getY() < surfaceY - 3 ? 0.05D : 0.0D;
        return Math.max(0.0D, Math.min(1.0D, (lightScore * 0.4D) + (roofScore * 0.35D) + (wallScore * 0.2D) + undergroundBonus));
    }

    private boolean hasRoof(ServerWorld world, BlockPos center) {
        for (int dy = 2; dy <= 4; dy++) {
            if (world.getBlockState(center.up(dy)).blocksMovement()) {
                return true;
            }
        }
        return false;
    }

    private static int wallCount(ServerWorld world, BlockPos center) {
        int walls = 0;
        if (world.getBlockState(center.north()).blocksMovement()) {
            walls++;
        }
        if (world.getBlockState(center.south()).blocksMovement()) {
            walls++;
        }
        if (world.getBlockState(center.east()).blocksMovement()) {
            walls++;
        }
        if (world.getBlockState(center.west()).blocksMovement()) {
            walls++;
        }
        return walls;
    }
}
