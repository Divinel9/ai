package dev.aicompanion.mod.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class MemoryBehaviorPredictor {
    public static final double PREDICTION_CONFIDENCE_MIN = 0.4D;
    public static final int PREDICTION_WINDOW = 10;
    public static final int MIN_DATA_POINTS = 3;
    public static final double COMBAT_PREDICTION_WEIGHT = 0.7D;
    public static final double MINING_PREDICTION_WEIGHT = 0.6D;
    public static final double EXPLORATION_PREDICTION_WEIGHT = 0.5D;
    public static final String ACTION_MINE = "predict.mine";
    public static final String ACTION_GATHER = "predict.gather";
    public static final String ACTION_BUILD = "predict.build";
    public static final String ACTION_COMBAT = "predict.combat";
    public static final String ACTION_EXPLORE = "predict.explore";
    public static final String PREP_EQUIP_PICKAXE = "prep.equip_pickaxe";
    public static final String PREP_EQUIP_SWORD = "prep.equip_sword";
    public static final String PREP_HEAL = "prep.heal";
    private static final String PREP_EQUIP_AXE = "prep.equip_axe";
    private static final String PREP_NONE = "";

    public record PredictionResult(double successProbability, double dangerLevel, String recommendation, List<String> riskFactors, int dataPoints) {
        public PredictionResult {
            successProbability = Math.max(0.0D, Math.min(1.0D, successProbability));
            dangerLevel = Math.max(0.0D, Math.min(1.0D, dangerLevel));
            recommendation = recommendation == null ? "" : recommendation;
            riskFactors = riskFactors == null ? List.of() : List.copyOf(riskFactors);
            dataPoints = Math.max(0, dataPoints);
        }
    }

    public String predictNextAction(List<MemoryEvent> recentMemories) {
        return predictNextActionFromEvents(recentMemories);
    }

    public String predictNextActionFromStrings(List<String> recentActions) {
        if (recentActions == null || recentActions.isEmpty()) {
            return "";
        }
        int window = Math.min(5, recentActions.size());
        Map<String, Integer> counts = new HashMap<>();
        recentActions.stream()
            .skip(Math.max(0, recentActions.size() - window))
            .map(action -> action == null ? "" : action.toLowerCase(Locale.ROOT))
            .filter(action -> !action.isBlank())
            .forEach(action -> counts.merge(action, 1, Integer::sum));
        Map.Entry<String, Integer> best = counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .orElse(null);
        if (best == null) {
            return "";
        }
        double confidence = best.getValue() / (double) window;
        return confidence >= PREDICTION_CONFIDENCE_MIN ? best.getKey() : "";
    }

    public String predictNextActionFromEvents(List<MemoryEvent> recentMemories) {
        if (recentMemories == null || recentMemories.isEmpty()) {
            return "";
        }
        Map<String, Integer> scores = new HashMap<>();
        recentMemories.stream().limit(PREDICTION_WINDOW).forEach(event -> {
            String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
            if (summary.contains("mine") || summary.contains("ore") || summary.contains("dig")) {
                scores.merge(ACTION_MINE, 2, Integer::sum);
            }
            if (summary.contains("gather") || summary.contains("pickup") || summary.contains("harvest")) {
                scores.merge(ACTION_GATHER, 2, Integer::sum);
            }
            if (summary.contains("build") || summary.contains("structure") || summary.contains("shelter")) {
                scores.merge(ACTION_BUILD, 2, Integer::sum);
            }
            if (summary.contains("combat") || summary.contains("attack") || event.type() == MemoryEventType.HAZARD || event.type() == MemoryEventType.COMBAT) {
                scores.merge(ACTION_COMBAT, 2, Integer::sum);
            }
            if (summary.contains("explore") || summary.contains("scout") || summary.startsWith("env:")) {
                scores.merge(ACTION_EXPLORE, 1, Integer::sum);
            }
        });
        Map.Entry<String, Integer> best = scores.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .findFirst()
            .orElse(null);
        if (best == null) {
            return "";
        }
        double confidence = best.getValue() / (double) Math.max(1, Math.min(PREDICTION_WINDOW, recentMemories.size()) * 2);
        return confidence >= PREDICTION_CONFIDENCE_MIN ? best.getKey() : "";
    }

    public String getPreparationAction(String predictedAction) {
        if (predictedAction == null || predictedAction.isBlank()) {
            return PREP_NONE;
        }
        return switch (predictedAction) {
            case ACTION_MINE -> PREP_EQUIP_PICKAXE;
            case ACTION_COMBAT -> PREP_EQUIP_SWORD;
            case ACTION_GATHER -> PREP_EQUIP_AXE;
            case ACTION_BUILD -> PREP_HEAL;
            default -> PREP_NONE;
        };
    }

    public PredictionResult predict(MemorySystem memorySystem, String actionType, BlockPos pos) {
        if (memorySystem == null || actionType == null || actionType.isBlank()) {
            return new PredictionResult(0.5D, 0.0D, "memory:predict:insufficient_context", List.of(), 0);
        }
        double successRate = memorySystem.getActionOutcome(actionType).successRate();
        double dangerLevel = pos == null ? 0.0D : memorySystem.getDangerLevel(pos);
        Optional<MemoryEvent> similar = memorySystem.findSimilarPattern(actionType, predictionContext(pos));
        ActionOutcomeStats outcomeStats = memorySystem.getActionOutcome(actionType);
        int dataPoints = outcomeStats.successCount() + outcomeStats.failureCount() + (similar.isPresent() ? 1 : 0);
        List<String> risks = new ArrayList<>();
        if (similar.isPresent()) {
            risks.add("memory:predict:similar=" + sanitize(similar.get().summary()));
        }
        if (dangerLevel >= 0.6D) {
            risks.add("memory:predict:danger=high");
        }
        String recommendation = successRate >= 0.65D && dangerLevel < 0.5D
            ? "memory:predict:proceed"
            : dangerLevel >= 0.6D
                ? "memory:predict:avoid"
                : "memory:predict:prepare";
        return new PredictionResult(
            dataPoints < MIN_DATA_POINTS ? Math.max(0.35D, successRate) : successRate,
            dangerLevel,
            recommendation,
            risks,
            dataPoints
        );
    }

    public PredictionResult predictCombat(MemorySystem memorySystem, String mobType) {
        String actionType = mobType == null || mobType.isBlank() ? "combat" : "combat_" + sanitize(mobType);
        PredictionResult base = predict(memorySystem, actionType, null);
        double weightedSuccess = Math.max(0.0D, Math.min(1.0D, base.successProbability() * COMBAT_PREDICTION_WEIGHT + (1.0D - base.dangerLevel()) * (1.0D - COMBAT_PREDICTION_WEIGHT)));
        List<String> risks = new ArrayList<>(base.riskFactors());
        if (base.dangerLevel() >= 0.5D) {
            risks.add("memory:combat:gear_upgrade");
        }
        return new PredictionResult(weightedSuccess, base.dangerLevel(), base.recommendation(), risks, base.dataPoints());
    }

    public PredictionResult predictMining(MemorySystem memorySystem, BlockPos pos) {
        PredictionResult base = predict(memorySystem, "dig_terrain", pos);
        double weightedSuccess = Math.max(0.0D, Math.min(1.0D, base.successProbability() * MINING_PREDICTION_WEIGHT + (1.0D - base.dangerLevel()) * (1.0D - MINING_PREDICTION_WEIGHT)));
        List<String> risks = new ArrayList<>(base.riskFactors());
        if (base.dangerLevel() >= 0.4D) {
            risks.add("memory:mining:hazard_zone");
        }
        return new PredictionResult(weightedSuccess, base.dangerLevel(), base.recommendation(), risks, base.dataPoints());
    }

    public PredictionResult predictExploration(MemorySystem memorySystem, BlockPos target) {
        PredictionResult base = predict(memorySystem, "explore_area", target);
        double weightedSuccess = Math.max(0.0D, Math.min(1.0D, base.successProbability() * EXPLORATION_PREDICTION_WEIGHT + (1.0D - base.dangerLevel()) * (1.0D - EXPLORATION_PREDICTION_WEIGHT)));
        List<String> risks = new ArrayList<>(base.riskFactors());
        if (target != null) {
            risks.add("memory:explore:chunk=" + target.getX() / 16 + "_" + target.getZ() / 16);
        }
        return new PredictionResult(weightedSuccess, base.dangerLevel(), base.recommendation(), risks, base.dataPoints());
    }

    private static Map<String, Object> predictionContext(BlockPos pos) {
        if (pos == null) {
            return Map.of();
        }
        return Map.of(
            "chunk_x", pos.getX() / 16,
            "chunk_z", pos.getZ() / 16,
            "y", pos.getY()
        );
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.toLowerCase(Locale.ROOT)
            .replace("minecraft:", "")
            .replaceAll("[^a-z0-9_:=,.-]+", "_")
            .replaceAll("_+", "_")
            .replaceAll("^_|_$", "");
    }
}
