package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class NetherHazardDetector {
    public static final double SCAN_RADIUS = 8.0D;
    public static final double LAVA_DANGER_WEIGHT = 0.4D;
    public static final double GHAST_DANGER_WEIGHT = 0.3D;
    public static final double CLIFF_DANGER_WEIGHT = 0.3D;
    private static final String HAZARD_LAVA = "lava";
    private static final String HAZARD_GHAST = "ghast";
    private static final String HAZARD_SOUL_SAND = "soul_sand_valley";
    private static final String HAZARD_BLAZE_SPAWNER = "blaze_spawner";
    private static final int CLIFF_DEPTH_CHECK = 10;
    private static final int MAX_CONSECUTIVE_ERRORS = 5;
    private static final long ERROR_COOLDOWN_TICKS = 100L;
    private static final int RUN_INTERVAL = 5;
    private static final int CACHE_VALID_TICKS = 5;
    private long lastScanTick = Long.MIN_VALUE;
    private long lastErrorTick = Long.MIN_VALUE;
    private int consecutiveErrors;
    private HazardReport cachedReport = new HazardReport(List.of(), 0.0D, "low");

    public Optional<String> detect(boolean inNether, String hazardType, String severity) {
        if (!inNether || hazardType == null || hazardType.isBlank()) {
            return Optional.empty();
        }
        String safeSeverity = severity == null || severity.isBlank() ? "medium" : severity;
        return Optional.of("observation:nether_hazard:type=" + hazardType + ":severity=" + safeSeverity);
    }

    public HazardReport scan(ServerWorld world, BlockPos center) {
        return scan(world, center, world == null ? 0L : world.getTime());
    }

    public HazardReport scan(ServerWorld world, BlockPos center, long tick) {
        if (this.consecutiveErrors >= MAX_CONSECUTIVE_ERRORS && tick - this.lastErrorTick < ERROR_COOLDOWN_TICKS) {
            return new HazardReport(List.of(), 0.0D, "low");
        }
        if (!shouldRun(tick) && tick - this.lastScanTick <= CACHE_VALID_TICKS) {
            return this.cachedReport;
        }
        if (world == null || center == null) {
            return new HazardReport(List.of(), 0.0D, "low");
        }
        try {
            HazardReport report = unsafeScan(world, center, tick);
            this.consecutiveErrors = 0;
            return report;
        } catch (RuntimeException exception) {
            this.consecutiveErrors++;
            this.lastErrorTick = Math.max(0L, tick);
            return new HazardReport(List.of(), 0.0D, "low");
        }
    }

    private HazardReport unsafeScan(ServerWorld world, BlockPos center, long tick) {
        List<String> hazards = new ArrayList<>();
        int lavaBlocks = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-8, -2, -8), center.add(8, 2, 8))) {
            if (center.getSquaredDistance(pos) > (SCAN_RADIUS * SCAN_RADIUS)) {
                continue;
            }
            if (world.getBlockState(pos).isOf(Blocks.LAVA)) {
                lavaBlocks++;
            }
        }
        if (lavaBlocks > 0) {
            hazards.add(HAZARD_LAVA);
        }
        long ghasts = world.getOtherEntities(null, new Box(center).expand(SCAN_RADIUS), this::isGhast).size();
        if (ghasts > 0L) {
            hazards.add(HAZARD_GHAST);
        }
        String biomeId = world.getBiome(center).getKey().map(key -> key.getValue().getPath()).orElse("unknown");
        boolean soulSandValley = biomeId.contains("soul_sand_valley");
        if (soulSandValley) {
            hazards.add(HAZARD_SOUL_SAND);
        }
        boolean cliff = hasBottomlessCliff(world, center);
        if (cliff) {
            hazards.add("cliff");
        }
        double risk = Math.min(1.0D,
            Math.min(1.0D, lavaBlocks / 20.0D) * LAVA_DANGER_WEIGHT
                + Math.min(1.0D, ghasts / 2.0D) * GHAST_DANGER_WEIGHT
                + (cliff ? CLIFF_DANGER_WEIGHT : 0.0D)
                + (soulSandValley ? 0.1D : 0.0D));
        this.lastScanTick = Math.max(0L, tick);
        this.cachedReport = new HazardReport(List.copyOf(hazards), risk, severity(risk));
        return this.cachedReport;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick, RUN_INTERVAL) == 0L;
    }

    public java.util.List<String> detectHazards(boolean nearLava, boolean nearGhast, boolean onSoulSand, boolean nearBlazeSpawner) {
        java.util.List<String> hazards = new java.util.ArrayList<>();
        if (nearLava) {
            hazards.add(HAZARD_LAVA);
        }
        if (nearGhast) {
            hazards.add(HAZARD_GHAST);
        }
        if (onSoulSand) {
            hazards.add(HAZARD_SOUL_SAND);
        }
        if (nearBlazeSpawner) {
            hazards.add(HAZARD_BLAZE_SPAWNER);
        }
        return java.util.List.copyOf(hazards);
    }

    public String getThreatLevel(int hazardCount) {
        if (hazardCount >= 4) {
            return "extreme";
        }
        if (hazardCount >= 3) {
            return "high";
        }
        if (hazardCount >= 2) {
            return "medium";
        }
        return "low";
    }

    public String getRecommendation(String hazardType) {
        String safeType = hazardType == null ? "generic" : hazardType;
        return switch (safeType) {
            case HAZARD_LAVA -> "observation:nether_recommendation:action=avoid_lava";
            case HAZARD_GHAST -> "observation:nether_recommendation:action=take_cover";
            case HAZARD_SOUL_SAND -> "observation:nether_recommendation:action=slow_step";
            case HAZARD_BLAZE_SPAWNER -> "observation:nether_recommendation:action=disable_spawner";
            default -> "observation:nether_recommendation:action=retreat";
        };
    }

    private boolean isGhast(Entity entity) {
        if (entity == null || !entity.isAlive()) {
            return false;
        }
        String entityId = net.minecraft.registry.Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
        return entityId.contains("ghast");
    }

    private boolean hasBottomlessCliff(ServerWorld world, BlockPos center) {
        for (int dy = 1; dy <= CLIFF_DEPTH_CHECK; dy++) {
            if (world.getBlockState(center.down(dy)).blocksMovement()) {
                return false;
            }
        }
        return true;
    }

    private static String severity(double risk) {
        if (risk >= 0.8D) {
            return "extreme";
        }
        if (risk >= 0.6D) {
            return "high";
        }
        if (risk >= 0.3D) {
            return "medium";
        }
        return "low";
    }

    public record HazardReport(List<String> hazards, double riskScore, String severity) {
        public HazardReport {
            hazards = hazards == null ? List.of() : List.copyOf(hazards);
            riskScore = Math.max(0.0D, Math.min(1.0D, riskScore));
            severity = severity == null || severity.isBlank() ? "low" : severity;
        }
    }
}
