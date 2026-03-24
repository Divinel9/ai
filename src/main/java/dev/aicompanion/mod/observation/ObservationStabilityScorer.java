package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.scanner.WeatherImpactAnalyzer;
import dev.aicompanion.mod.observation.threat.ChunkDangerRater;
import dev.aicompanion.mod.observation.threat.CombatThreatScorer;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;

public final class ObservationStabilityScorer {
    public static final int STABILITY_UNSTABLE_THRESHOLD = 30;
    private static final int RUN_INTERVAL = 100;
    private static final int OFFSET = 30;
    private static final int CACHE_VALID_TICKS = 100;

    private final CombatThreatScorer combatThreatScorer = new CombatThreatScorer();
    private final WeatherImpactAnalyzer weatherImpactAnalyzer = new WeatherImpactAnalyzer();
    private final ChunkDangerRater chunkDangerRater = new ChunkDangerRater();
    private long lastScoreTick = Long.MIN_VALUE;
    private int cachedScore = 100;

    public int calculateStabilityScore(CompanionEntity companion, ServerWorld world) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastScoreTick <= CACHE_VALID_TICKS) {
            return this.cachedScore;
        }
        if (companion == null || world == null) {
            return 100;
        }
        List<LivingEntity> hostiles = world.getEntitiesByClass(
            LivingEntity.class,
            companion.getBoundingBox().expand(16.0D),
            entity -> entity.isAlive() && entity != companion);
        int threatScore = this.combatThreatScorer.calculateThreatScore(companion, hostiles);
        int weatherRisk = this.weatherImpactAnalyzer.analyzeImpact(world, companion).riskScore();
        int chunkDanger = this.chunkDangerRater.rateChunkDanger(world, new ChunkPos(companion.getBlockPos()));
        this.lastScoreTick = tick;
        this.cachedScore = calculateStabilityScore(threatScore, weatherRisk, chunkDanger);
        return this.cachedScore;
    }

    static int calculateStabilityScore(int threatScore, int weatherRisk, int chunkDanger) {
        int penalty = Math.max(0, Math.min(100, (threatScore * 2 + weatherRisk + chunkDanger) / 4));
        return Math.max(0, 100 - penalty);
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
