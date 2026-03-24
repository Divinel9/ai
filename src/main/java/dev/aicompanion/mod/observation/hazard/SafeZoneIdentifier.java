package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluids;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;

public final class SafeZoneIdentifier {
    public static final int SAFE_ZONE_MIN_LIGHT = 7;
    private static final double INDOOR_SCORE_BONUS = 0.3D;
    private static final double UNDERGROUND_PENALTY = 0.1D;
    private static final double WATER_PENALTY = 0.2D;
    private final SafeZoneDetector safeZoneDetector = new SafeZoneDetector();

    public List<SafeZone> identifySafeZones(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return List.of();
        }
        int safeRadius = Math.max(1, radius);
        List<SafeZone> zones = new ArrayList<>();
        for (BlockPos candidate : this.safeZoneDetector.findSafeZones(world, center)) {
            if (center.getSquaredDistance(candidate) > (long) safeRadius * safeRadius) {
                continue;
            }
            if (isSafe(world, candidate)) {
                String classification = classifyZone(world, candidate);
                double hostileDistance = nearestHostileDistance(world, candidate);
                zones.add(new SafeZone(
                    candidate.toImmutable(),
                    world.getLightLevel(LightType.BLOCK, candidate),
                    isEnclosed(world, candidate),
                    hostileDistance > 6.0D,
                    classification,
                    computeSafetyScore(world, candidate, classification, hostileDistance),
                    hostileDistance
                ));
            }
        }
        zones.sort(java.util.Comparator
            .comparingDouble(SafeZone::safetyScore).reversed()
            .thenComparingDouble(zone -> center.getSquaredDistance(zone.pos())));
        return List.copyOf(zones);
    }

    public SafeZone getBestZone(List<SafeZone> zones) {
        if (zones == null || zones.isEmpty()) {
            return null;
        }
        return zones.stream()
            .max(java.util.Comparator
                .comparingDouble(SafeZone::safetyScore)
                .thenComparingInt(SafeZone::lightLevel)
                .thenComparing(zone -> zone.enclosed() ? 1 : 0)
                .thenComparing(zone -> zone.mobFree() ? 1 : 0))
            .orElse(null);
    }

    public String summarize(List<SafeZone> zones) {
        SafeZone best = getBestZone(zones);
        if (best == null) {
            return "observation:safe_zones:count=0:best=none";
        }
        return "observation:safe_zones:count=" + zones.size()
            + ":best=" + best.pos().getX() + "," + best.pos().getY() + "," + best.pos().getZ()
            + ":light=" + best.lightLevel()
            + ":type=" + best.classification()
            + ":score=" + String.format(java.util.Locale.ROOT, "%.2f", best.safetyScore());
    }

    static boolean isSafe(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        if (!state.isAir()) {
            return false;
        }
        if (world.getLightLevel(LightType.BLOCK, pos) < SAFE_ZONE_MIN_LIGHT) {
            return false;
        }
        if (!world.getBlockState(pos.down()).blocksMovement()) {
            return false;
        }
        return isEnclosed(world, pos) || !world.isSkyVisible(pos);
    }

    public String classify(SafeZone zone, int yLevel, boolean underwater) {
        if (zone == null) {
            return "none";
        }
        if (zone.classification() != null && !zone.classification().isBlank()) {
            return zone.classification();
        }
        if (underwater) {
            return "underwater";
        }
        if (yLevel < 50) {
            return "underground";
        }
        return zone.enclosed() ? "indoor" : "outdoor";
    }

    public double safetyScore(SafeZone zone, int yLevel, boolean underwater) {
        if (zone == null) {
            return 0.0D;
        }
        if (zone.safetyScore() > 0.0D) {
            return zone.safetyScore();
        }
        double score = Math.min(1.0D, zone.lightLevel() / 15.0D);
        if (zone.enclosed()) {
            score += INDOOR_SCORE_BONUS;
        }
        if (!zone.mobFree()) {
            score -= 0.25D;
        }
        if (yLevel < 50) {
            score -= UNDERGROUND_PENALTY;
        }
        if (underwater) {
            score -= WATER_PENALTY;
        }
        return Math.max(0.0D, Math.min(1.0D, score));
    }

    private static boolean isEnclosed(ServerWorld world, BlockPos pos) {
        return !world.getBlockState(pos.north()).isAir()
            && !world.getBlockState(pos.south()).isAir()
            && !world.getBlockState(pos.east()).isAir()
            && !world.getBlockState(pos.west()).isAir();
    }

    private static boolean isMobFree(ServerWorld world, BlockPos pos) {
        return world.getOtherEntities(null, new Box(pos).expand(6.0D), entity -> entity instanceof net.minecraft.entity.mob.HostileEntity && entity.isAlive()).isEmpty();
    }

    private static String classifyZone(ServerWorld world, BlockPos pos) {
        if (world.getFluidState(pos).isOf(Fluids.WATER)) {
            return "underwater";
        }
        int surfaceY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
        if (!world.isSkyVisible(pos) && pos.getY() < surfaceY - 4) {
            return "underground";
        }
        return world.isSkyVisible(pos) ? "outdoor" : "indoor";
    }

    private static double computeSafetyScore(ServerWorld world, BlockPos pos, String classification, double hostileDistance) {
        double lightScore = Math.min(1.0D, world.getLightLevel(LightType.BLOCK, pos) / 15.0D);
        double wallScore = isEnclosed(world, pos) ? 0.2D : 0.0D;
        double roofScore = world.isSkyVisible(pos) ? 0.0D : 0.2D;
        double hostileScore = Math.min(0.2D, hostileDistance / 40.0D);
        double total = lightScore * 0.4D + wallScore + roofScore + hostileScore;
        if ("indoor".equals(classification)) {
            total += INDOOR_SCORE_BONUS;
        }
        if ("underground".equals(classification)) {
            total -= UNDERGROUND_PENALTY;
        }
        if ("underwater".equals(classification)) {
            total -= WATER_PENALTY;
        }
        return Math.max(0.0D, Math.min(1.0D, total));
    }

    private static double nearestHostileDistance(ServerWorld world, BlockPos pos) {
        return world.getOtherEntities(null, new Box(pos).expand(24.0D), entity -> entity instanceof net.minecraft.entity.mob.HostileEntity && entity.isAlive()).stream()
            .mapToDouble(entity -> Math.sqrt(entity.squaredDistanceTo(pos.getX(), pos.getY(), pos.getZ())))
            .min()
            .orElse(Double.POSITIVE_INFINITY);
    }

    public record SafeZone(BlockPos pos, int lightLevel, boolean enclosed, boolean mobFree, String classification, double safetyScore, double hostileDistance) {
        public SafeZone {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            lightLevel = Math.max(0, lightLevel);
            classification = classification == null || classification.isBlank() ? "indoor" : classification;
            safetyScore = Math.max(0.0D, Math.min(1.0D, safetyScore));
            hostileDistance = Math.max(0.0D, hostileDistance);
        }
    }
}
