package dev.aicompanion.mod.observation.threat;

import dev.aicompanion.mod.observation.scanner.SkyExposureCalculator;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.math.BlockPos;

public final class PhantomSpawnRiskCalculator {
    public static final long PHANTOM_INSOMNIA_THRESHOLD = 72000L;
    private static final double MAX_SPAWN_CHANCE = 0.5D;

    private final SkyExposureCalculator skyExposureCalculator = new SkyExposureCalculator();

    public double calculatePhantomRisk(PlayerEntity player, ServerWorld world) {
        if (player == null || world == null) {
            return 0.0D;
        }
        long insomniaTicks = (player instanceof ServerPlayerEntity sp)
            ? sp.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_REST))
            : 0L;
        double exposure = this.skyExposureCalculator.calculateExposure(world, player.getBlockPos());
        return calculatePhantomRisk(insomniaTicks, exposure >= 0.5D);
    }

    static double calculatePhantomRisk(long insomniaTicks, boolean skyExposed) {
        if (!skyExposed) {
            return 0.0D;
        }
        double insomniaRatio = Math.min(1.0D, insomniaTicks / (double) PHANTOM_INSOMNIA_THRESHOLD);
        return Math.max(0.0D, Math.min(1.0D, insomniaRatio));
    }

    public double spawnChance(long insomniaTicks, boolean skyExposed) {
        if (!skyExposed || insomniaTicks < PHANTOM_INSOMNIA_THRESHOLD) {
            return 0.0D;
        }
        double ratio = Math.min(1.0D, insomniaTicks / (double) PHANTOM_INSOMNIA_THRESHOLD);
        return Math.max(0.0D, Math.min(MAX_SPAWN_CHANCE, ratio * MAX_SPAWN_CHANCE));
    }

    public PhantomRiskAssessment assessThreat(PlayerEntity player, ServerWorld world) {
        if (player == null || world == null) {
            return new PhantomRiskAssessment(0.0D, 0, 0, false, false);
        }
        long insomniaTicks = (player instanceof ServerPlayerEntity sp)
            ? sp.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_REST))
            : 0L;
        boolean skyExposed = this.skyExposureCalculator.calculateExposure(world, player.getBlockPos()) >= 0.5D;
        int coverDistance = skyExposed ? this.skyExposureCalculator.distanceToCover(world, player.getBlockPos()) : 0;
        return assessThreat(insomniaTicks, skyExposed, coverDistance, new ThreatPredictor().isNight(world.getTimeOfDay()));
    }

    public PhantomRiskAssessment assessThreat(long insomniaTicks, boolean skyExposed, int coverDistance, boolean night) {
        double risk = calculatePhantomRisk(insomniaTicks, skyExposed);
        int severity = (int) Math.round(risk * 100.0D);
        if (night) {
            severity += 10;
        }
        if (skyExposed) {
            severity += Math.min(10, Math.max(0, coverDistance) / 4);
        } else {
            severity -= 20;
        }
        if (coverDistance <= 2) {
            severity -= 12;
        }
        return new PhantomRiskAssessment(
            Math.max(0.0D, Math.min(1.0D, risk)),
            Math.max(0, Math.min(100, severity)),
            Math.max(0, coverDistance),
            skyExposed,
            night
        );
    }

    public String emitRiskCode(PhantomRiskAssessment assessment) {
        return emitRiskCode(assessment, null, 0, 0.0D);
    }

    public String emitRiskCode(PhantomRiskAssessment assessment, BlockPos retreatPos, int pathLength, double pathScore) {
        if (assessment == null) {
            return "observation:phantom_risk:level=safe:severity=0:cover=0:sky=false:retreat=none:path_len=0:path_score=0.0";
        }
        String level = assessment.severity() >= 70 ? "danger" : assessment.severity() >= 35 ? "caution" : "safe";
        String retreat = retreatPos == null ? "none" : retreatPos.getX() + "," + retreatPos.getY() + "," + retreatPos.getZ();
        return "observation:phantom_risk:level=" + level
            + ":severity=" + assessment.severity()
            + ":cover=" + assessment.coverDistance()
            + ":sky=" + assessment.skyExposed()
            + ":retreat=" + retreat
            + ":path_len=" + Math.max(0, pathLength)
            + ":path_score=" + String.format(java.util.Locale.ROOT, "%.1f", Math.max(0.0D, pathScore));
    }

    public record PhantomRiskAssessment(double risk, int severity, int coverDistance, boolean skyExposed, boolean night) {
        public PhantomRiskAssessment {
            risk = Math.max(0.0D, Math.min(1.0D, risk));
            severity = Math.max(0, Math.min(100, severity));
            coverDistance = Math.max(0, coverDistance);
        }
    }
}
