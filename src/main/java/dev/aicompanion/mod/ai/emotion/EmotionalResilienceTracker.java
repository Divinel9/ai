package dev.aicompanion.mod.ai.emotion;

import java.util.LinkedHashMap;
import java.util.Map;

public final class EmotionalResilienceTracker {
    static final double RESILIENCE_GROWTH_RATE = 0.05D;
    static final double MAX_RESILIENCE = 0.8D;

    private final Map<String, Double> resilienceByTrigger = new LinkedHashMap<>();

    public double buildResilience(String triggerType, int exposureCount) {
        String key = triggerType == null ? "emotion.trigger.unknown" : triggerType;
        double value = Math.min(MAX_RESILIENCE, exposureCount * RESILIENCE_GROWTH_RATE);
        this.resilienceByTrigger.put(key, value);
        return value;
    }

    public double getReducedImpact(double baseImpact, String triggerType) {
        String key = triggerType == null ? "emotion.trigger.unknown" : triggerType;
        double resilience = this.resilienceByTrigger.getOrDefault(key, 0.0D);
        return baseImpact * (1.0D - resilience);
    }

    public Map<String, Double> getResilienceByTrigger() {
        return Map.copyOf(this.resilienceByTrigger);
    }
}
