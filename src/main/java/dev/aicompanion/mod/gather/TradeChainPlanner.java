package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class TradeChainPlanner {
    static final int CHAIN_MAX_STEPS = 5;
    static final double CHAIN_EVAL_TIMEOUT_MS = 50.0D;
    static final double MIN_NET_PROFIT = 0.3D;

    record TradeChain(List<String> steps) {}

    TradeChain planTradeChain(List<String> buyOffers, List<String> sellOffers) {
        List<String> chain = new ArrayList<>();
        List<String> safeBuys = buyOffers == null ? List.of() : buyOffers;
        List<String> safeSells = sellOffers == null ? List.of() : sellOffers;
        if (!safeBuys.isEmpty()) {
            chain.add(normalize(safeBuys.getFirst()));
        }
        if (!safeBuys.isEmpty() && !safeSells.isEmpty() && chain.size() < CHAIN_MAX_STEPS) {
            chain.add("process_" + normalize(safeBuys.getFirst()) + "_to_" + normalize(safeSells.getFirst()));
        }
        if (!safeSells.isEmpty() && chain.size() < CHAIN_MAX_STEPS) {
            chain.add(normalize(safeSells.getFirst()));
        }
        return new TradeChain(List.copyOf(chain));
    }

    String emitCode(TradeChain chain) {
        TradeChain safeChain = chain == null ? new TradeChain(List.of()) : chain;
        String first = safeChain.steps().isEmpty() ? "none" : safeChain.steps().getFirst();
        return "trade:chain:steps=" + safeChain.steps().size() + ":first=" + first;
    }

    double estimateNetProfit(int inputCost, int outputValue, int travelCost) {
        int cost = Math.max(1, inputCost + Math.max(0, travelCost));
        return ((double) Math.max(0, outputValue - cost)) / (double) cost;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "trade" : value.toLowerCase(Locale.ROOT);
    }
}
