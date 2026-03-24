package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import dev.aicompanion.mod.observation.threat.HostileClusterDetector;

public final class EnvironmentRiskMap {
    public static final int RISK_MAP_RADIUS = 8;
    public static final int LAVA_RISK = 100;
    public static final int FIRE_RISK = 80;
    public static final int HOSTILE_RISK = 60;
    public static final int CLIFF_RISK = 40;
    public static final int HIGH_RISK_THRESHOLD = 50;
    private static final int RISK_MAP_UPDATE_INTERVAL = 400;
    private static final int RUN_INTERVAL = 40;
    private static final int OFFSET = 25;
    private static final int MAX_RISK_ENTRIES = 1024;
    private static final double RISK_DECAY_PER_UPDATE = 0.05D;
    private static final double CHANGE_THRESHOLD = 0.05D;
    private final Map<BlockPos, Integer> riskScores = new HashMap<>();
    private final HostileClusterDetector hostileClusterDetector = new HostileClusterDetector();
    private long lastUpdateTick = Long.MIN_VALUE;

    public void putRisk(BlockPos pos, int score) {
        if (pos == null) {
            return;
        }
        this.riskScores.put(pos.toImmutable(), Math.max(0, score));
    }

    public int getRiskScore(BlockPos pos) {
        return pos == null ? 0 : this.riskScores.getOrDefault(pos.toImmutable(), 0);
    }

    public List<BlockPos> getHighRiskZones(BlockPos center, int radius) {
        if (center == null) {
            return List.of();
        }
        int effectiveRadius = Math.min(RISK_MAP_RADIUS, Math.max(0, radius));
        List<BlockPos> results = new ArrayList<>();
        for (Map.Entry<BlockPos, Integer> entry : this.riskScores.entrySet()) {
            if (entry.getValue() >= HIGH_RISK_THRESHOLD && isWithinXZDistance(center, entry.getKey(), effectiveRadius)) {
                results.add(entry.getKey());
            }
        }
        results.sort(Comparator.comparingInt(this::getRiskScore).reversed().thenComparingDouble(center::getSquaredDistance));
        return List.copyOf(results);
    }

    public void update(ServerWorld world, BlockPos center, long currentTick) {
        if (world == null || center == null) {
            return;
        }
        if (!shouldRun(currentTick)) {
            return;
        }
        if (this.lastUpdateTick != Long.MIN_VALUE && currentTick - this.lastUpdateTick < RISK_MAP_UPDATE_INTERVAL) {
            return;
        }
        int before = summarizeRisk();
        decay();
        List<BlockPos> hostilePositions = world.getEntitiesByClass(HostileEntity.class, new Box(center).expand(RISK_MAP_RADIUS, 8.0D, RISK_MAP_RADIUS), HostileEntity::isAlive).stream()
            .map(hostile -> hostile.getBlockPos().toImmutable())
            .toList();
        List<HostileClusterDetector.Cluster> hostileClusters = this.hostileClusterDetector.analyzeClusters(hostilePositions, center);
        for (BlockPos pos : BlockPos.iterate(center.add(-RISK_MAP_RADIUS, -4, -RISK_MAP_RADIUS), center.add(RISK_MAP_RADIUS, 4, RISK_MAP_RADIUS))) {
            int score = sampleRisk(world, pos.toImmutable(), hostileClusters);
            if (score > 0) {
                putRisk(pos.toImmutable(), score);
            }
        }
        trim();
        this.lastUpdateTick = currentTick;
        if (Math.abs(summarizeRisk() - before) < CHANGE_THRESHOLD * 100.0D) {
            return;
        }
    }

    public String summarize(BlockPos center) {
        RiskSummary summary = summarizeAround(center, RISK_MAP_RADIUS);
        return "observation:risk_map:entries=" + this.riskScores.size()
            + ":high_risk=" + summary.highRiskCount()
            + ":peak=" + summary.highestRisk();
    }

    public RiskSummary summarizeAround(BlockPos center, int radius) {
        if (center == null || radius < 0) {
            return new RiskSummary(0, 0, 0, 0.0D, BlockPos.ORIGIN);
        }
        int effectiveRadius = Math.min(RISK_MAP_RADIUS, radius);
        int entries = 0;
        int highRisk = 0;
        int total = 0;
        int highestRisk = 0;
        BlockPos peakPos = center;
        for (Map.Entry<BlockPos, Integer> entry : this.riskScores.entrySet()) {
            if (!isWithinXZDistance(center, entry.getKey(), effectiveRadius)) {
                continue;
            }
            entries++;
            int score = Math.max(0, entry.getValue());
            total += score;
            if (score >= HIGH_RISK_THRESHOLD) {
                highRisk++;
            }
            if (score > highestRisk) {
                highestRisk = score;
                peakPos = entry.getKey();
            }
        }
        double averageRisk = entries <= 0 ? 0.0D : total / (double) entries;
        return new RiskSummary(entries, highRisk, highestRisk, averageRisk, peakPos);
    }

    private void decay() {
        List<BlockPos> toRemove = new ArrayList<>();
        for (Map.Entry<BlockPos, Integer> entry : this.riskScores.entrySet()) {
            int decayed = (int) Math.round(entry.getValue() * (1.0D - RISK_DECAY_PER_UPDATE));
            if (decayed <= 0) {
                toRemove.add(entry.getKey());
            } else {
                entry.setValue(decayed);
            }
        }
        for (BlockPos pos : toRemove) {
            this.riskScores.remove(pos);
        }
    }

    private int sampleRisk(ServerWorld world, BlockPos pos, List<HostileClusterDetector.Cluster> hostileClusters) {
        BlockState state = world.getBlockState(pos);
        int risk = 0;
        if (state.isOf(Blocks.LAVA)) {
            risk += LAVA_RISK;
        }
        if (state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE)) {
            risk += FIRE_RISK;
        }
        if (hasCliff(world, pos)) {
            risk += CLIFF_RISK;
        }
        int hostileCount = world.getEntitiesByClass(HostileEntity.class, new Box(pos).expand(6.0D), HostileEntity::isAlive).size();
        risk += Math.min(HOSTILE_RISK, hostileCount * 15);
        for (HostileClusterDetector.Cluster cluster : hostileClusters) {
            if (cluster.center().isWithinDistance(pos, HostileClusterDetector.CLUSTER_RADIUS + 2.0D)) {
                risk += Math.min(HOSTILE_RISK, (int) Math.round(cluster.threatScore() * 40.0D));
            }
        }
        if (isTrapCandidate(world, pos)) {
            risk += 45;
        }
        return Math.min(100, risk);
    }

    private boolean hasCliff(ServerWorld world, BlockPos pos) {
        int surfaceY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
        if (pos.getY() < surfaceY - 2) {
            return false;
        }
        for (int dy = 1; dy <= 4; dy++) {
            if (world.getBlockState(pos.down(dy)).blocksMovement()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isTrapCandidate(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isOf(Blocks.TNT) || state.isOf(Blocks.TRIPWIRE)) {
            return true;
        }
        if (!state.isOf(Blocks.STONE_PRESSURE_PLATE)) {
            return false;
        }
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(pos.offset(direction)).isOf(Blocks.TNT)) {
                return true;
            }
        }
        return false;
    }

    private void trim() {
        if (this.riskScores.size() <= MAX_RISK_ENTRIES) {
            return;
        }
        List<Map.Entry<BlockPos, Integer>> sorted = new ArrayList<>(this.riskScores.entrySet());
        sorted.sort(Map.Entry.<BlockPos, Integer>comparingByValue().reversed());
        this.riskScores.clear();
        for (int index = 0; index < Math.min(MAX_RISK_ENTRIES, sorted.size()); index++) {
            Map.Entry<BlockPos, Integer> entry = sorted.get(index);
            this.riskScores.put(entry.getKey(), entry.getValue());
        }
    }

    private static boolean isWithinXZDistance(BlockPos a, BlockPos b, int radius) {
        int dx = Math.abs(a.getX() - b.getX());
        int dz = Math.abs(a.getZ() - b.getZ());
        return dx <= radius && dz <= radius;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }

    private int summarizeRisk() {
        return this.riskScores.values().stream().mapToInt(Integer::intValue).sum();
    }

    public record RiskSummary(int entries, int highRiskCount, int highestRisk, double averageRisk, BlockPos peakPos) {
        public RiskSummary {
            entries = Math.max(0, entries);
            highRiskCount = Math.max(0, highRiskCount);
            highestRisk = Math.max(0, Math.min(100, highestRisk));
            averageRisk = Math.max(0.0D, Math.min(100.0D, averageRisk));
            peakPos = peakPos == null ? BlockPos.ORIGIN : peakPos.toImmutable();
        }
    }
}
