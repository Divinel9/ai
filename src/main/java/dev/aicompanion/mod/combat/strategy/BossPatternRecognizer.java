package dev.aicompanion.mod.combat.strategy;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.util.math.Vec3d;

public final class BossPatternRecognizer {
    public static final int PATTERN_SAMPLE_SIZE = 10;
    public static final int PATTERN_RECORD_INTERVAL_TICKS = 5;
    public static final int MAX_TIMING_HISTORY = 20;
    public static final double DEFAULT_BOSS_SAFE_DISTANCE = 8.0D;
    public static final double WITHER_SAFE_DISTANCE = 12.0D;
    public static final double ENDER_DRAGON_SAFE_DISTANCE = 15.0D;
    public static final int VULNERABILITY_WINDOW_TICKS = 20;
    public static final double WITHER_PHASE2_THRESHOLD = 0.5D;
    public static final int DRAGON_PERCH_ATTACK_WINDOW_TICKS = 200;
    public static final int DRAGON_TRACK_WINDOW = 10;

    private final Deque<PatternSample> patternSamples = new ArrayDeque<>();
    private final Deque<Long> attackTimings = new ArrayDeque<>();
    private final Deque<FlightPoint> dragonFlightTrail = new ArrayDeque<>();
    private long lastAttackTick = Long.MIN_VALUE;
    private long lastAttackInterval = Long.MAX_VALUE;
    private long lastPatternRecordTick = Long.MIN_VALUE;
    private boolean witherPhase2Active;
    private long dragonPerchStartTick = Long.MIN_VALUE;

    public void recordPattern(String patternCode, long gameTick) {
        String normalized = patternCode == null || patternCode.isBlank() ? "boss.pattern.unknown" : patternCode;
        if (this.lastPatternRecordTick != Long.MIN_VALUE
            && gameTick - this.lastPatternRecordTick < PATTERN_RECORD_INTERVAL_TICKS) {
            return;
        }
        this.patternSamples.addLast(new PatternSample(normalized, gameTick));
        while (this.patternSamples.size() > PATTERN_SAMPLE_SIZE) {
            this.patternSamples.removeFirst();
        }
        this.lastPatternRecordTick = gameTick;
    }

    public List<String> getRecentPatterns() {
        return this.patternSamples.stream().map(PatternSample::patternCode).toList();
    }

    public void recordAttackTiming(long gameTick) {
        if (this.lastAttackTick != Long.MIN_VALUE) {
            this.lastAttackInterval = Math.max(0L, gameTick - this.lastAttackTick);
            this.attackTimings.addLast(this.lastAttackInterval);
            while (this.attackTimings.size() > MAX_TIMING_HISTORY) {
                this.attackTimings.removeFirst();
            }
        }
        this.lastAttackTick = gameTick;
    }

    public double getAverageAttackInterval() {
        if (this.attackTimings.isEmpty()) {
            return 0.0D;
        }
        long sum = 0L;
        for (Long interval : this.attackTimings) {
            sum += interval.longValue();
        }
        return sum / (double) this.attackTimings.size();
    }

    public double calculateSafeDistance(String bossType) {
        String normalized = bossType == null ? "" : bossType.toLowerCase();
        if (normalized.contains("dragon")) {
            return ENDER_DRAGON_SAFE_DISTANCE;
        }
        if (normalized.contains("wither")) {
            return WITHER_SAFE_DISTANCE;
        }
        return DEFAULT_BOSS_SAFE_DISTANCE;
    }

    public boolean isVulnerableWindow(long currentTick) {
        if (this.lastAttackTick == Long.MIN_VALUE || this.lastAttackInterval == Long.MAX_VALUE) {
            return false;
        }
        long elapsed = currentTick - this.lastAttackTick;
        return elapsed >= 0L && elapsed <= VULNERABILITY_WINDOW_TICKS;
    }

    public BossStrategy selectBossStrategy(String bossType) {
        String normalized = bossType == null ? "" : bossType.toLowerCase();
        if (normalized.contains("dragon") || normalized.contains("wither")) {
            return BossStrategy.RANGE_KITE;
        }
        if (isVulnerableWindow(this.lastAttackTick + Math.max(1L, this.lastAttackInterval))) {
            return BossStrategy.HIT_AND_RUN;
        }
        return BossStrategy.TANK_AND_HEAL;
    }

    public WitherPhaseInfo recognizeWitherPhase(int currentHealth, int maxHealth) {
        double ratio = maxHealth <= 0 ? 0.0D : currentHealth / (double) maxHealth;
        this.witherPhase2Active = ratio <= WITHER_PHASE2_THRESHOLD;
        return new WitherPhaseInfo(this.witherPhase2Active ? "boss.wither.phase2" : "boss.wither.phase1", this.witherPhase2Active);
    }

    public DragonPhaseInfo recognizeDragonPhase(boolean isPerching, boolean isDiving) {
        if (isPerching) {
            if (this.dragonPerchStartTick == Long.MIN_VALUE) {
                this.dragonPerchStartTick = this.lastPatternRecordTick == Long.MIN_VALUE ? 0L : this.lastPatternRecordTick;
            }
            return new DragonPhaseInfo("boss.dragon.perch", true);
        }
        this.dragonPerchStartTick = Long.MIN_VALUE;
        if (isDiving) {
            return new DragonPhaseInfo("boss.dragon.dive", false);
        }
        return new DragonPhaseInfo("boss.dragon.flight", false);
    }

    public FlightPrediction trackDragonFlight(double x, double z, long tick) {
        this.dragonFlightTrail.addLast(new FlightPoint(x, z, tick));
        while (this.dragonFlightTrail.size() > DRAGON_TRACK_WINDOW) {
            this.dragonFlightTrail.removeFirst();
        }
        if (this.dragonFlightTrail.size() < 2) {
            return new FlightPrediction(x, z, tick);
        }
        FlightPoint previous = null;
        double dx = 0.0D;
        double dz = 0.0D;
        int samples = 0;
        for (FlightPoint point : this.dragonFlightTrail) {
            if (previous != null) {
                dx += point.x() - previous.x();
                dz += point.z() - previous.z();
                samples++;
            }
            previous = point;
        }
        double avgDx = samples == 0 ? 0.0D : dx / samples;
        double avgDz = samples == 0 ? 0.0D : dz / samples;
        return new FlightPrediction(x + avgDx, z + avgDz, tick + 1L);
    }

    public boolean isWitherPhase2Active() {
        return this.witherPhase2Active;
    }

    public enum BossStrategy {
        HIT_AND_RUN,
        RANGE_KITE,
        TANK_AND_HEAL
    }

    public record WitherPhaseInfo(String phaseCode, boolean meleeEvade) {
    }

    public record DragonPhaseInfo(String phaseCode, boolean attackSignal) {
    }

    public record FlightPrediction(double nextX, double nextZ, long predictedTick) {
        public Vec3d asVec3d(double y) {
            return new Vec3d(this.nextX, y, this.nextZ);
        }
    }

    private record PatternSample(String patternCode, long tick) {
    }

    private record FlightPoint(double x, double z, long tick) {
    }
}
