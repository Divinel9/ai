package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.AiCompanionMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MemoryForgettingCurve {
    private static final double BASE_DECAY_RATE = 0.001D;
    private static final double REHEARSAL_BOOST = 0.3D;
    private static final double IMPORTANCE_FLOOR = 0.05D;
    private static final double FADE_THRESHOLD = 0.15D;
    private static final int IMPORTANCE_PERSIST_THRESHOLD = 8;

    private final Map<String, MemoryRetention> retentionMap = new HashMap<>();

    public double computeRetention(MemoryEvent event, long currentGameTime) {
        try {
            long age = currentGameTime - event.gameTime();
            if (age <= 0) {
                return 1.0D;
            }
            double decayRate = event.type().getDecayRate();
            int rehearsals = getRehearsalCount(event);
            double rehearsalFactor = 1.0D + (rehearsals * REHEARSAL_BOOST);
            double importanceFactor = event.importance() / 10.0D;
            double retention = Math.exp(-decayRate * age / rehearsalFactor);
            retention = retention * (0.5D + importanceFactor * 0.5D);
            if (event.importance() >= IMPORTANCE_PERSIST_THRESHOLD) {
                retention = Math.max(retention, 0.5D);
            }
            return Math.max(IMPORTANCE_FLOOR, Math.min(1.0D, retention));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryForgettingCurve.computeRetention failed: {}", e.getMessage());
            return 0.5D;
        }
    }

    public boolean shouldForget(MemoryEvent event, long currentGameTime) {
        try {
            if (event.importance() >= IMPORTANCE_PERSIST_THRESHOLD) {
                return false;
            }
            return computeRetention(event, currentGameTime) < FADE_THRESHOLD;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryForgettingCurve.shouldForget failed: {}", e.getMessage());
            return false;
        }
    }

    public void rehearse(MemoryEvent event) {
        try {
            String key = buildKey(event);
            MemoryRetention current = retentionMap.getOrDefault(key, new MemoryRetention(0, System.currentTimeMillis()));
            retentionMap.put(key, new MemoryRetention(current.rehearsals() + 1, System.currentTimeMillis()));
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryForgettingCurve.rehearse failed: {}", e.getMessage());
        }
    }

    public int getRehearsalCount(MemoryEvent event) {
        try {
            String key = buildKey(event);
            MemoryRetention ret = retentionMap.get(key);
            return ret != null ? ret.rehearsals() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public List<MemoryEvent> filterRetained(List<MemoryEvent> events, long currentGameTime) {
        try {
            List<MemoryEvent> retained = new ArrayList<>();
            for (MemoryEvent event : events) {
                if (!shouldForget(event, currentGameTime)) {
                    retained.add(event);
                }
            }
            return retained;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryForgettingCurve.filterRetained failed: {}", e.getMessage());
            return new ArrayList<>(events);
        }
    }

    public List<MemoryEvent> getFadingMemories(List<MemoryEvent> events, long currentGameTime) {
        try {
            List<MemoryEvent> fading = new ArrayList<>();
            double nearFade = FADE_THRESHOLD * 2.0D;
            for (MemoryEvent event : events) {
                double retention = computeRetention(event, currentGameTime);
                if (retention >= FADE_THRESHOLD && retention < nearFade) {
                    fading.add(event);
                }
            }
            return fading;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("MemoryForgettingCurve.getFadingMemories failed: {}", e.getMessage());
            return List.of();
        }
    }

    private String buildKey(MemoryEvent event) {
        return event.type().name() + ":" + event.gameTime() + ":" + event.summary().hashCode();
    }

    private record MemoryRetention(int rehearsals, long lastRehearsalMs) {}
}
