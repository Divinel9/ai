package dev.aicompanion.mod.observation.threat;

public final class ThreatPredictor {
    public static final long NIGHT_START = 13000L;
    public static final long NIGHT_END = 23000L;
    public static final int LOW_LIGHT_THRESHOLD = 7;
    public static final double NIGHT_THREAT_MULTIPLIER = 2.0D;
    public static final int CAUTION_SCORE_THRESHOLD = 35;
    public static final int DANGER_SCORE_THRESHOLD = 70;
    private static final int PREDICTION_HORIZON_TICKS = 100;
    private static final int HIGH_THREAT_ARRIVAL_TICKS = 40;
    private static final int RUN_INTERVAL = 10;
    private static final int OFFSET = 5;

    public ThreatForecast predictThreat(long timeOfDay, int lightLevel) {
        return predictThreatDetailed(timeOfDay, lightLevel).forecast();
    }

    public ThreatAssessment predictThreatDetailed(long timeOfDay, int lightLevel) {
        return predictThreatDetailed(timeOfDay, lightLevel, 0, 0, 0, 0, false, false, false, 0, 0, 0, 0);
    }

    public ThreatAssessment predictThreatDetailed(
        long timeOfDay,
        int lightLevel,
        int hostileCount,
        int densityHotspots,
        int regionalDanger,
        int patrolRisk,
        boolean raidActive,
        boolean badOmenNearby,
        boolean hasTorch
    ) {
        return predictThreatDetailed(
            timeOfDay,
            lightLevel,
            hostileCount,
            densityHotspots,
            regionalDanger,
            patrolRisk,
            raidActive,
            badOmenNearby,
            hasTorch,
            0,
            0,
            0,
            0
        );
    }

    public ThreatAssessment predictThreatDetailed(
        long timeOfDay,
        int lightLevel,
        int hostileCount,
        int densityHotspots,
        int regionalDanger,
        int patrolRisk,
        boolean raidActive,
        boolean badOmenNearby,
        boolean hasTorch,
        int wardenSeverity,
        int spawnerThreat,
        int phantomRisk,
        int terrainRisk
    ) {
        boolean night = isNight(timeOfDay);
        boolean lowLight = lightLevel < LOW_LIGHT_THRESHOLD;
        int score = 0;
        if (night) {
            score += 28;
        }
        if (lowLight) {
            score += 42;
        }
        score += Math.min(20, Math.max(0, hostileCount) * 4);
        score += Math.min(20, Math.max(0, densityHotspots) * 8);
        score += Math.min(20, Math.max(0, patrolRisk) / 5);
        score += Math.min(25, Math.max(0, regionalDanger) / 4);
        if (raidActive) {
            score += 35;
        }
        if (badOmenNearby) {
            score += 12;
        }
        score += Math.min(55, Math.max(0, wardenSeverity));
        score += Math.min(18, Math.max(0, spawnerThreat) / 4);
        score += Math.min(14, Math.max(0, phantomRisk) / 5);
        score += Math.min(20, Math.max(0, terrainRisk) / 4);
        if (hasTorch && !night) {
            score -= 6;
        } else if (hasTorch && lightLevel >= LOW_LIGHT_THRESHOLD) {
            score -= 4;
        }
        int severity = Math.max(0, Math.min(100, score));
        return new ThreatAssessment(
            forecastForScore(severity),
            reasonFor(
                severity,
                night,
                lowLight,
                hostileCount,
                densityHotspots,
                patrolRisk,
                raidActive,
                badOmenNearby,
                wardenSeverity,
                spawnerThreat,
                phantomRisk,
                terrainRisk
            ),
            severity
        );
    }

    public String emitThreatCode(long timeOfDay, int lightLevel) {
        ThreatAssessment assessment = predictThreatDetailed(timeOfDay, lightLevel);
        return "observation:threat_prediction:level=" + assessment.forecast().name().toLowerCase(java.util.Locale.ROOT)
            + ":reason=" + assessment.reason()
            + ":severity=" + assessment.severity();
    }

    public float spawnThreatMultiplier(long timeOfDay, int lightLevel) {
        return (float) spawnThreatMultiplierDouble(timeOfDay, lightLevel);
    }

    public double spawnThreatMultiplierDouble(long timeOfDay, int lightLevel) {
        return isNight(timeOfDay) && lightLevel < LOW_LIGHT_THRESHOLD ? NIGHT_THREAT_MULTIPLIER : 1.0D;
    }

    public boolean isNight(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return normalized >= NIGHT_START && normalized < NIGHT_END;
    }

    public ThreatForecast predictApproach(double distance, double speedPerTick) {
        if (speedPerTick <= 0.0D) {
            return ThreatForecast.SAFE;
        }
        double arrival = distance / speedPerTick;
        if (arrival <= HIGH_THREAT_ARRIVAL_TICKS) {
            return ThreatForecast.DANGER;
        }
        if (arrival <= PREDICTION_HORIZON_TICKS) {
            return ThreatForecast.CAUTION;
        }
        return ThreatForecast.SAFE;
    }

    public int estimateArrivalTicks(double distance, double speedPerTick) {
        if (distance <= 0.0D) {
            return 0;
        }
        if (speedPerTick <= 0.0D) {
            return PREDICTION_HORIZON_TICKS;
        }
        return (int) Math.max(0L, Math.round(distance / speedPerTick));
    }

    private ThreatForecast forecastForScore(int severity) {
        if (severity >= DANGER_SCORE_THRESHOLD) {
            return ThreatForecast.DANGER;
        }
        if (severity >= CAUTION_SCORE_THRESHOLD) {
            return ThreatForecast.CAUTION;
        }
        return ThreatForecast.SAFE;
    }

    private String reasonFor(
        int severity,
        boolean night,
        boolean lowLight,
        int hostileCount,
        int densityHotspots,
        int patrolRisk,
        boolean raidActive,
        boolean badOmenNearby,
        int wardenSeverity,
        int spawnerThreat,
        int phantomRisk,
        int terrainRisk
    ) {
        if (wardenSeverity >= 60) {
            return "warden_imminent";
        }
        if (raidActive) {
            return badOmenNearby ? "raid_omen" : "raid_active";
        }
        if (spawnerThreat >= 55) {
            return "spawner_hazard";
        }
        if (phantomRisk >= 55) {
            return "phantom_insomnia";
        }
        if (terrainRisk >= 60) {
            return "environment_hazard";
        }
        if (densityHotspots > 0 && night && lowLight) {
            return "night_density";
        }
        if (patrolRisk >= 50) {
            return "patrol_intercept";
        }
        if (hostileCount >= 4) {
            return "hostile_cluster";
        }
        if (night && lowLight) {
            return "night_low_light";
        }
        if (severity >= CAUTION_SCORE_THRESHOLD && densityHotspots > 0) {
            return "dense_spawn_area";
        }
        if (night) {
            return "night";
        }
        if (lowLight) {
            return "low_light";
        }
        return "clear";
    }

    public record ThreatAssessment(ThreatForecast forecast, String reason, int severity) {
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }

    public enum ThreatForecast {
        SAFE,
        CAUTION,
        DANGER
    }
}
