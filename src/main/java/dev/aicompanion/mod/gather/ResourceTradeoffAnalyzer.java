package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ResourceTradeoffAnalyzer {
    static final double RISK_WEIGHT = 0.4D;
    static final double TIME_WEIGHT = 0.4D;
    static final double YIELD_WEIGHT = 0.2D;
    static final int MAX_OPTIONS = 8;

    record AcquisitionOption(String method, String resource, int estimatedMinutes, double risk, int expectedYield) {}
    record TradeoffResult(AcquisitionOption best, List<AcquisitionOption> alternatives, String statusCode) {}

    TradeoffResult analyze(CompanionEntity companion, String resource, List<AcquisitionOption> options) {
        try {
            if (companion == null || resource == null || options == null || options.isEmpty()) {
                return new TradeoffResult(null, List.of(), "tradeoff:empty");
            }
            List<AcquisitionOption> scored = new ArrayList<>(options);
            scored.sort(Comparator.comparingDouble(this::score).reversed());
            if (scored.isEmpty()) {
                return new TradeoffResult(null, List.of(), "tradeoff:empty");
            }
            AcquisitionOption best = scored.get(0);
            List<AcquisitionOption> alternatives = scored.size() > 1 ? scored.subList(1, Math.min(scored.size(), MAX_OPTIONS)) : List.of();
            return new TradeoffResult(best, alternatives, "tradeoff:ok:method=" + best.method());
        } catch (Exception e) {
            return new TradeoffResult(null, List.of(), "tradeoff:error:" + e.getMessage());
        }
    }

    TradeoffResult analyzeCommon(CompanionEntity companion, String resource) {
        try {
            if (companion == null || resource == null) {
                return new TradeoffResult(null, List.of(), "tradeoff:common:empty");
            }
            List<AcquisitionOption> options = generateDefaultOptions(resource);
            return analyze(companion, resource, options);
        } catch (Exception e) {
            return new TradeoffResult(null, List.of(), "tradeoff:common:error:" + e.getMessage());
        }
    }

    double score(AcquisitionOption option) {
        if (option == null) {
            return 0.0D;
        }
        double timeScore = option.estimatedMinutes() > 0 ? 1.0D / option.estimatedMinutes() : 0.0D;
        double riskScore = 1.0D - Math.min(1.0D, option.risk());
        double yieldScore = Math.min(1.0D, option.expectedYield() / 64.0D);
        return (timeScore * TIME_WEIGHT) + (riskScore * RISK_WEIGHT) + (yieldScore * YIELD_WEIGHT);
    }

    boolean shouldTrade(int mineMinutes, double mineRisk, int tradeEmeralds, int tradeYield) {
        try {
            double mineScore = score(new AcquisitionOption("mine", "", mineMinutes, mineRisk, tradeYield));
            double tradeScore = score(new AcquisitionOption("trade", "", Math.max(1, tradeEmeralds), 0.05D, tradeYield));
            return tradeScore > mineScore;
        } catch (Exception e) {
            return false;
        }
    }

    String emitCode(TradeoffResult result) {
        if (result == null || result.best() == null) {
            return "tradeoff:none";
        }
        return result.statusCode();
    }

    private List<AcquisitionOption> generateDefaultOptions(String resource) {
        List<AcquisitionOption> options = new ArrayList<>();
        String lower = resource.toLowerCase(Locale.ROOT);
        if (lower.contains("iron") || lower.contains("gold") || lower.contains("diamond")) {
            options.add(new AcquisitionOption("mine", resource, 10, 0.3D, 16));
            options.add(new AcquisitionOption("trade", resource, 2, 0.05D, 4));
        } else if (lower.contains("wheat") || lower.contains("carrot") || lower.contains("potato")) {
            options.add(new AcquisitionOption("farm", resource, 5, 0.05D, 32));
            options.add(new AcquisitionOption("trade", resource, 2, 0.05D, 8));
        } else {
            options.add(new AcquisitionOption("gather", resource, 8, 0.15D, 16));
        }
        return options;
    }
}
