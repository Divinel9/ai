package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class MemoryImportanceScorer {
    public static final float IMPORTANCE_COMBAT = (float) 0.9D;
    public static final float IMPORTANCE_DISCOVERY = (float) 0.8D;
    public static final float IMPORTANCE_BUILD = (float) 0.6D;
    public static final float IMPORTANCE_ROUTINE = (float) 0.2D;
    public static final float RETENTION_THRESHOLD = (float) 0.3D;
    public static final float AGE_DECAY_RATE = (float) 0.001D;
    public static final long RECALC_INTERVAL = 24000L;
    public static final double ACCESS_BOOST = 0.1D;
    public static final double DECAY_RATE = 0.05D;
    public static final double EMOTION_IMPORTANCE_BOOST = 0.2D;
    public static final double STRONG_EMOTION_BOOST = 0.4D;
    public static final double TEACHING_IMPORTANCE = 1.0D;
    public static final double DEATH_IMPORTANCE = 0.95D;
    public static final double NEAR_DEATH_IMPORTANCE = 0.85D;
    private static final float IMPORTANCE_GATHER = (float) 0.5D;
    private static final float IMPORTANCE_SOCIAL = (float) 0.55D;
    private static final float IMPORTANCE_HAZARD = (float) 0.85D;
    private static final float IMPORTANCE_POI = (float) 0.75D;
    private static final float AGE_TICK_NORMALIZER = (float) 1000.0D;

    public float scoreImportance(MemoryEvent event) {
        if (event == null) {
            return (float) 0.0D;
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
        float baseline = Math.max((float) 0.0D, Math.min((float) 1.0D, event.importance() / (float) 5.0D));
        float inferred = switch (event.type()) {
            case HAZARD, COMBAT -> IMPORTANCE_HAZARD;
            case POINT_OF_INTEREST -> IMPORTANCE_POI;
            case EVALUATION, REFLECTION -> IMPORTANCE_BUILD;
            case PLAYER_ACTION, RELATIONSHIP_CHANGE -> IMPORTANCE_SOCIAL;
            case ACTION_OUTCOME -> summary.contains("failed") ? IMPORTANCE_BUILD : IMPORTANCE_GATHER;
            default -> IMPORTANCE_ROUTINE;
        };
        if (summary.contains("milestone") || summary.contains("discovered") || summary.contains("rare")) {
            inferred = Math.max(inferred, IMPORTANCE_DISCOVERY);
        }
        if (summary.contains("combat") || summary.contains("boss") || summary.contains("danger")) {
            inferred = Math.max(inferred, IMPORTANCE_COMBAT);
        }
        if (summary.startsWith("teaching:") || event.type() == MemoryEventType.DEMONSTRATION) {
            inferred = Math.max(inferred, (float) TEACHING_IMPORTANCE);
        }
        if (summary.contains("near_death")) {
            inferred = Math.max(inferred, (float) NEAR_DEATH_IMPORTANCE);
        } else if (summary.contains("death")) {
            inferred = Math.max(inferred, (float) DEATH_IMPORTANCE);
        }
        if (summary.contains("panic") || summary.contains("fear") || summary.contains("joy")) {
            inferred = Math.max(inferred, (float) Math.min(1.0D, inferred + EMOTION_IMPORTANCE_BOOST));
        }
        if (summary.contains("critical") || summary.contains("trauma")) {
            inferred = Math.max(inferred, (float) Math.min(1.0D, inferred + STRONG_EMOTION_BOOST));
        }
        if (summary.contains("build") || summary.contains("structure") || summary.contains("shelter")) {
            inferred = Math.max(inferred, IMPORTANCE_BUILD);
        }
        if (summary.contains("gather") || summary.contains("pickup") || summary.contains("harvest")) {
            inferred = Math.max(inferred, IMPORTANCE_GATHER);
        }
        return Math.max(baseline, inferred);
    }

    public boolean shouldRetain(float importanceScore, long ageInTicks) {
        float decayed = importanceScore - (Math.max(0L, ageInTicks) * AGE_DECAY_RATE / AGE_TICK_NORMALIZER);
        return decayed >= RETENTION_THRESHOLD;
    }

    public double computeImportance(MemoryEvent event) {
        return Math.max(0.0D, Math.min(1.0D, scoreImportance(event)));
    }

    public Map<String, Double> recalculateAll(MemorySystem memory, long currentTick) {
        Map<String, Double> recalculated = new LinkedHashMap<>();
        if (memory == null) {
            return Map.of();
        }
        for (MemoryEvent event : memory.snapshot()) {
            long age = Math.max(0L, currentTick - event.gameTime());
            double base = computeImportance(event);
            double decayed = Math.max(0.0D, base - (age / (double) Math.max(1L, RECALC_INTERVAL)) * DECAY_RATE);
            double boosted = Math.min(1.0D, decayed + Math.min(ACCESS_BOOST, memory.referenceCount(event) * ACCESS_BOOST));
            recalculated.put(memoryKey(event), boosted);
        }
        return Map.copyOf(recalculated);
    }

    private static String memoryKey(MemoryEvent event) {
        if (event == null) {
            return "";
        }
        return event.type().name() + ":" + event.gameTime() + ":" + event.summary();
    }
}
