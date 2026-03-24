package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Predict player intent from actions.
 * Mining = wants ores. Building = wants materials. Crafting = wants tools.
 */
public final class PlayerIntentPredictor {

    private static final int PREDICTION_INTERVAL = 60;
    private static final int OBSERVATION_WINDOW = 200;
    private static final double CONFIDENCE_THRESHOLD = 0.4;

    private int cooldown;
    private String predictedIntent = "unknown";
    private double confidence;
    private final Map<String, Integer> observationCounts = new LinkedHashMap<>();
    private long windowStart;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }
            this.cooldown = PREDICTION_INTERVAL;

            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) {
                return;
            }

            long gameTime = companion.getWorld().getTime();
            if (gameTime - this.windowStart > OBSERVATION_WINDOW) {
                this.observationCounts.clear();
                this.windowStart = gameTime;
            }

            observePlayer(owner, companion);
            predict(companion);
        } catch (Exception e) {
            this.cooldown = PREDICTION_INTERVAL;
        }
    }

    private void observePlayer(ServerPlayerEntity owner, CompanionEntity companion) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot == null) return;

        Optional<PlayerStateSnapshot> playerState = snapshot.playerState();
        if (playerState.isEmpty()) return;

        PlayerStateSnapshot ps = playerState.get();

        // Check player behavior signals
        if (ps.sneaking()) {
            increment("mining");
        }
        if (ps.sprinting()) {
            increment("exploring");
        }

        // Check environment context
        if (snapshot.nearbyCropBlocks() > 3) {
            increment("farming");
        }
        if (snapshot.nearbyWorkstationBlocks() > 0) {
            increment("crafting");
        }
        if (snapshot.nearbyHostileCount() > 0) {
            increment("combat");
        }
        if (snapshot.nearbyContainerBlocks() > 2) {
            increment("organizing");
        }
        if (snapshot.nearbyVillagerCount() > 0) {
            increment("trading");
        }
    }

    private void increment(String intent) {
        this.observationCounts.merge(intent, 1, Integer::sum);
    }

    private void predict(CompanionEntity companion) {
        if (this.observationCounts.isEmpty()) {
            this.predictedIntent = "unknown";
            this.confidence = 0.0;
            return;
        }

        int total = this.observationCounts.values().stream().mapToInt(Integer::intValue).sum();
        String best = "unknown";
        int bestCount = 0;

        for (Map.Entry<String, Integer> entry : this.observationCounts.entrySet()) {
            if (entry.getValue() > bestCount) {
                bestCount = entry.getValue();
                best = entry.getKey();
            }
        }

        this.predictedIntent = best;
        this.confidence = total > 0 ? (double) bestCount / total : 0.0;

        if (this.confidence >= CONFIDENCE_THRESHOLD) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "predict_intent:" + this.predictedIntent + ":conf=" + String.format("%.2f", this.confidence));
        }
    }

    public String evaluate(CompanionEntity companion) {
        tick(companion);
        return "intent:" + this.predictedIntent;
    }

    public String getPredictedIntent() {
        return this.predictedIntent;
    }

    public double getConfidence() {
        return this.confidence;
    }

    public Map<String, Integer> getObservationCounts() {
        return Map.copyOf(this.observationCounts);
    }

    public void reset() {
        this.observationCounts.clear();
        this.predictedIntent = "unknown";
        this.confidence = 0.0;
        this.cooldown = 0;
    }
}
