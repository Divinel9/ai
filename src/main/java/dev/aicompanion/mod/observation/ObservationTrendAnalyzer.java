package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

public final class ObservationTrendAnalyzer {
    private static final long TREND_ANALYSIS_INTERVAL = 2400L;
    private static final int MIN_DATA_POINTS = 5;
    private static final double TREND_THRESHOLD = 0.15D;
    private static final String NBT_KEY = "ObservationTrends";
    private static final long REPORT_COOLDOWN = 6000L;
    private static final double DANGER_SCORE_THRESHOLD = 0.7D;
    private static final int MAX_DATA_POINTS = 16;
    private static final double SNAPSHOT_RADIUS = 16.0D;

    private final ArrayDeque<DataPoint> dataPoints = new ArrayDeque<>();
    private final Map<String, TrendSignal> latestSignals = new LinkedHashMap<>();
    private long lastCollectedTick = Long.MIN_VALUE;
    private long lastReportTick = Long.MIN_VALUE;
    private String lastReportedSignature = "";
    private String latestTrendCode = "";
    private String latestDangerCode = "";
    private String latestSummaryCode = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        long tick = serverWorld.getTime();
        if (this.lastCollectedTick != Long.MIN_VALUE && tick - this.lastCollectedTick < TREND_ANALYSIS_INTERVAL) {
            return;
        }
        this.lastCollectedTick = tick;
        collectDataPoint(companion);
        analyzeTrend(companion);
        reportTrend(companion);
    }

    public void collectDataPoint(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        long tick = serverWorld.getTime();
        int hostileCount = serverWorld.getEntitiesByClass(
                HostileEntity.class,
                companion.getBoundingBox().expand(SNAPSHOT_RADIUS),
                hostile -> hostile.isAlive()
            ).size();
        int lightLevel = companion.getWorld().getLightLevel(companion.getBlockPos());
        int depth = Math.max(0, companion.getWorld().getSeaLevel() - companion.getBlockY());
        long currentDay = Math.max(0L, tick / 24000L);
        int recentCombat = sum(companion.getMemorySystem().getStatsForPeriod("combat", Math.max(0L, currentDay - 2L), currentDay));
        int recentMining = sum(companion.getMemorySystem().getStatsForPeriod("mining", Math.max(0L, currentDay - 2L), currentDay));
        double danger = computeDangerScore(companion, hostileCount, lightLevel, depth, recentCombat, recentMining);
        this.dataPoints.addLast(new DataPoint(tick, hostileCount, lightLevel, depth, recentCombat, recentMining, danger));
        while (this.dataPoints.size() > MAX_DATA_POINTS) {
            this.dataPoints.removeFirst();
        }
    }

    public void analyzeTrend(CompanionEntity companion) {
        this.latestSignals.clear();
        this.latestTrendCode = "";
        this.latestDangerCode = "";
        this.latestSummaryCode = "";
        if (this.dataPoints.size() < MIN_DATA_POINTS) {
            return;
        }
        List<DataPoint> points = List.copyOf(this.dataPoints);
        int midpoint = points.size() / 2;
        List<DataPoint> early = points.subList(0, midpoint);
        List<DataPoint> late = points.subList(midpoint, points.size());

        TrendSignal hostileTrend = buildSignal("hostiles", averageInt(early, DataPoint::hostileCount), averageInt(late, DataPoint::hostileCount), 8.0D);
        TrendSignal lightTrend = buildSignal("light", averageInt(early, DataPoint::lightLevel), averageInt(late, DataPoint::lightLevel), 15.0D);
        TrendSignal depthTrend = buildSignal("depth", averageInt(early, DataPoint::depth), averageInt(late, DataPoint::depth), Math.max(12.0D, averageInt(late, DataPoint::depth) + 4.0D));
        TrendSignal dangerTrend = buildSignal("danger", averageDouble(early, DataPoint::dangerScore), averageDouble(late, DataPoint::dangerScore), 1.0D);
        TrendSignal combatTrend = buildSignal("combat", averageInt(early, DataPoint::recentCombat), averageInt(late, DataPoint::recentCombat), 6.0D);
        TrendSignal miningTrend = buildSignal("mining", averageInt(early, DataPoint::recentMining), averageInt(late, DataPoint::recentMining), 6.0D);

        this.latestSignals.put("hostiles", hostileTrend);
        this.latestSignals.put("light", lightTrend);
        this.latestSignals.put("depth", depthTrend);
        this.latestSignals.put("danger", dangerTrend);
        this.latestSignals.put("combat", combatTrend);
        this.latestSignals.put("mining", miningTrend);

        TrendSignal primary = selectPrimarySignal();
        if (primary != null) {
            this.latestTrendCode = primary.statusCode();
            this.latestSummaryCode = primary.statusCode();
        }
        if (isDangerRising(hostileTrend, depthTrend, lightTrend, dangerTrend, combatTrend)) {
            double dangerScore = Math.max(dangerTrend.strength(), compositeDangerScore(hostileTrend, depthTrend, lightTrend, combatTrend));
            this.latestDangerCode = "observation:trend_danger_warning:level="
                + severity(dangerScore)
                + ":score="
                + formatDecimal(dangerScore);
            if (this.latestSummaryCode.isBlank()) {
                this.latestSummaryCode = this.latestDangerCode;
            }
        }
    }

    public void reportTrend(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        String candidate = !this.latestDangerCode.isBlank() ? this.latestDangerCode : this.latestTrendCode;
        if (candidate.isBlank()) {
            return;
        }
        long tick = companion.getWorld().getTime();
        if (!shouldReportForTest(this.lastReportedSignature, candidate, this.lastReportTick, tick, REPORT_COOLDOWN)) {
            return;
        }
        this.lastReportedSignature = candidate;
        this.lastReportTick = tick;
        companion.getBehaviorSettings().setLastWorkCycleSummary(candidate);
        companion.getBehaviorSettings().setLastDialogueReply(templateFor(candidate));
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, candidate, 2, tick, companion.getBlockPos());
        if (!this.latestDangerCode.isBlank()) {
            companion.getMemorySystem().record(MemoryEventType.EVALUATION, this.latestDangerCode, 2, tick, companion.getBlockPos());
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && companion.getDialogueThrottle().trySpeak(tick, companion.getTarget() != null)) {
            String trendMessage = templateFor(candidate);
            if (!dev.aicompanion.mod.util.StatusCodeBuilder.isStatusCode(trendMessage)) {
                owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + trendMessage), false);
            }
        }
    }

    public void writeNbt(NbtCompound root) {
        if (root == null) {
            return;
        }
        root.putLong("LastCollectedTick", this.lastCollectedTick);
        root.putLong("LastReportTick", this.lastReportTick);
        root.putString("LastReportedSignature", this.lastReportedSignature);
        root.putString("LatestTrendCode", this.latestTrendCode);
        root.putString("LatestDangerCode", this.latestDangerCode);
        root.putString("LatestSummaryCode", this.latestSummaryCode);
        NbtList pointList = new NbtList();
        for (DataPoint point : this.dataPoints) {
            NbtCompound pointNbt = new NbtCompound();
            pointNbt.putLong("Tick", point.tick());
            pointNbt.putInt("Hostiles", point.hostileCount());
            pointNbt.putInt("Light", point.lightLevel());
            pointNbt.putInt("Depth", point.depth());
            pointNbt.putInt("Combat", point.recentCombat());
            pointNbt.putInt("Mining", point.recentMining());
            pointNbt.putDouble("Danger", point.dangerScore());
            pointList.add(pointNbt);
        }
        root.put(NBT_KEY, pointList);
    }

    public void readNbt(NbtCompound root) {
        this.dataPoints.clear();
        this.latestSignals.clear();
        this.lastCollectedTick = Long.MIN_VALUE;
        this.lastReportTick = Long.MIN_VALUE;
        this.lastReportedSignature = "";
        this.latestTrendCode = "";
        this.latestDangerCode = "";
        this.latestSummaryCode = "";
        if (root == null) {
            return;
        }
        this.lastCollectedTick = root.contains("LastCollectedTick") ? root.getLong("LastCollectedTick") : Long.MIN_VALUE;
        this.lastReportTick = root.contains("LastReportTick") ? root.getLong("LastReportTick") : Long.MIN_VALUE;
        this.lastReportedSignature = root.getString("LastReportedSignature");
        this.latestTrendCode = root.getString("LatestTrendCode");
        this.latestDangerCode = root.getString("LatestDangerCode");
        this.latestSummaryCode = root.getString("LatestSummaryCode");
        if (!root.contains(NBT_KEY)) {
            return;
        }
        NbtList pointList = root.getList(NBT_KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < pointList.size(); i++) {
            NbtCompound pointNbt = pointList.getCompound(i);
            this.dataPoints.addLast(new DataPoint(
                pointNbt.getLong("Tick"),
                pointNbt.getInt("Hostiles"),
                pointNbt.getInt("Light"),
                pointNbt.getInt("Depth"),
                pointNbt.getInt("Combat"),
                pointNbt.getInt("Mining"),
                pointNbt.getDouble("Danger")
            ));
        }
    }

    public List<String> dialogueContextCodes(int limit) {
        int max = Math.max(1, limit);
        ArrayList<String> context = new ArrayList<>();
        if (!this.latestSummaryCode.isBlank()) {
            context.add(this.latestSummaryCode);
        }
        if (!this.latestDangerCode.isBlank()) {
            context.add(this.latestDangerCode);
        }
        if (!this.latestTrendCode.isBlank()) {
            context.add(this.latestTrendCode);
        }
        String visualization = getTrendVisualization();
        if (!visualization.isBlank()) {
            context.add("observation:trend_viz=" + sanitize(visualization));
        }
        return context.stream().filter(code -> code != null && !code.isBlank()).distinct().limit(max).toList();
    }

    public String latestSummaryCode() {
        return this.latestSummaryCode;
    }

    public String getTrendVisualization() {
        if (this.dataPoints.isEmpty()) {
            return "";
        }
        String hostileGraph = renderSeries(this.dataPoints.stream().map(point -> point.hostileCount()).toList());
        String lightGraph = renderSeries(this.dataPoints.stream().map(point -> point.lightLevel()).toList());
        String dangerGraph = renderSeries(this.dataPoints.stream().map(point -> Math.round(point.dangerScore() * 10.0D)).toList());
        return "H[" + hostileGraph + "] L[" + lightGraph + "] D[" + dangerGraph + "]";
    }

    static Direction directionForDeltaForTest(double earlyAverage, double lateAverage, double scale) {
        double safeScale = Math.max(1.0D, scale);
        double ratio = (lateAverage - earlyAverage) / safeScale;
        if (ratio >= TREND_THRESHOLD) {
            return Direction.INCREASING;
        }
        if (ratio <= -TREND_THRESHOLD) {
            return Direction.DECREASING;
        }
        return Direction.STABLE;
    }

    static boolean shouldReportForTest(String previousSignature, String candidateSignature, long lastReportTick, long currentTick, long cooldown) {
        if (candidateSignature == null || candidateSignature.isBlank()) {
            return false;
        }
        if (lastReportTick == Long.MIN_VALUE) {
            return true;
        }
        if (!candidateSignature.equals(previousSignature)) {
            return true;
        }
        return currentTick - lastReportTick >= cooldown;
    }

    private TrendSignal buildSignal(String metric, double earlyAverage, double lateAverage, double scale) {
        Direction direction = directionForDeltaForTest(earlyAverage, lateAverage, scale);
        double strength = Math.max(0.0D, Math.abs(lateAverage - earlyAverage) / Math.max(1.0D, scale));
        return new TrendSignal(
            metric,
            direction,
            strength,
            "observation:trend_report:metric=" + sanitize(metric) + ":direction=" + direction.name().toLowerCase(Locale.ROOT) + ":severity=" + severity(strength)
        );
    }

    private TrendSignal selectPrimarySignal() {
        return this.latestSignals.values().stream()
            .filter(signal -> signal.direction() != Direction.STABLE)
            .sorted((left, right) -> Double.compare(right.strength(), left.strength()))
            .findFirst()
            .orElse(null);
    }

    private boolean isDangerRising(TrendSignal hostileTrend, TrendSignal depthTrend, TrendSignal lightTrend, TrendSignal dangerTrend, TrendSignal combatTrend) {
        return dangerTrend.direction() == Direction.INCREASING && dangerTrend.strength() >= TREND_THRESHOLD
            || compositeDangerScore(hostileTrend, depthTrend, lightTrend, combatTrend) >= DANGER_SCORE_THRESHOLD;
    }

    private double compositeDangerScore(TrendSignal hostileTrend, TrendSignal depthTrend, TrendSignal lightTrend, TrendSignal combatTrend) {
        double hostile = hostileTrend.direction() == Direction.INCREASING ? hostileTrend.strength() : 0.0D;
        double depth = depthTrend.direction() == Direction.INCREASING ? depthTrend.strength() : 0.0D;
        double darkness = lightTrend.direction() == Direction.DECREASING ? lightTrend.strength() : 0.0D;
        double combat = combatTrend.direction() == Direction.INCREASING ? combatTrend.strength() : 0.0D;
        return Math.min(1.0D, hostile * 0.35D + depth * 0.20D + darkness * 0.20D + combat * 0.25D);
    }

    private double computeDangerScore(CompanionEntity companion, int hostileCount, int lightLevel, int depth, int recentCombat, int recentMining) {
        double hostileScore = Math.min(1.0D, hostileCount / 8.0D);
        double darknessScore = 1.0D - Math.min(1.0D, lightLevel / 15.0D);
        double depthScore = Math.min(1.0D, depth / 32.0D);
        double combatScore = Math.min(1.0D, recentCombat / 8.0D);
        double miningScore = Math.min(1.0D, recentMining / 12.0D);
        double perceptionBias = 0.0D;
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot != null) {
            perceptionBias = Math.min(1.0D, snapshot.nearbyHostileCount() / 6.0D);
        }
        return Math.min(1.0D, hostileScore * 0.32D + darknessScore * 0.18D + depthScore * 0.16D + combatScore * 0.16D + miningScore * 0.08D + perceptionBias * 0.10D);
    }

    private String templateFor(String statusCode) {
        if (statusCode == null || statusCode.isBlank()) {
            return ResponseTemplateLoader.get("trend_report", "dialogue:trend:report");
        }
        if (statusCode.contains("trend_danger_warning")) {
            return ResponseTemplateLoader.get("trend_danger_rising", "dialogue:trend:danger");
        }
        if (statusCode.contains("metric=hostiles") && statusCode.contains("direction=increasing")) {
            return ResponseTemplateLoader.get("trend_mob_increase", "dialogue:trend:hostiles");
        }
        if (statusCode.contains("metric=depth") && statusCode.contains("direction=increasing")) {
            return ResponseTemplateLoader.get("trend_depth_increase", "dialogue:trend:depth");
        }
        return ResponseTemplateLoader.get("trend_report", "dialogue:trend:report");
    }

    private static double averageInt(List<DataPoint> points, ToInt extractor) {
        if (points.isEmpty()) {
            return 0.0D;
        }
        double total = 0.0D;
        for (DataPoint point : points) {
            total += extractor.read(point);
        }
        return total / points.size();
    }

    private static double averageDouble(List<DataPoint> points, ToDouble extractor) {
        if (points.isEmpty()) {
            return 0.0D;
        }
        double total = 0.0D;
        for (DataPoint point : points) {
            total += extractor.read(point);
        }
        return total / points.size();
    }

    private static int sum(Map<String, Integer> values) {
        return values.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static String renderSeries(List<? extends Number> values) {
        return values.stream()
            .map(value -> String.valueOf(Math.max(0L, Math.round(value.doubleValue()))))
            .reduce((left, right) -> left + ">" + right)
            .orElse("");
    }

    private static String severity(double score) {
        if (score >= 0.75D) {
            return "high";
        }
        if (score >= 0.4D) {
            return "medium";
        }
        return "low";
    }

    private static String formatDecimal(double value) {
        return String.format(Locale.ROOT, "%.2f", Math.max(0.0D, value));
    }

    private static String sanitize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private record DataPoint(long tick, int hostileCount, int lightLevel, int depth, int recentCombat, int recentMining, double dangerScore) {
    }

    private record TrendSignal(String metric, Direction direction, double strength, String statusCode) {
    }

    @FunctionalInterface
    private interface ToInt {
        int read(DataPoint point);
    }

    @FunctionalInterface
    private interface ToDouble {
        double read(DataPoint point);
    }

    enum Direction {
        INCREASING,
        DECREASING,
        STABLE
    }
}
