package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeOfferAnalyzer {
    private final TradeProfitCalculator tradeProfitCalculator = new TradeProfitCalculator();

    String emitCode(String inputItem, int inputCount, String outputItem, int outputCount) {
        double roi = this.tradeProfitCalculator.calculateProfit(inputItem, inputCount, outputItem, outputCount);
        return "trade:offer_analyze:input=" + inputItem
            + ":output=" + outputItem
            + ":roi=" + String.format(java.util.Locale.ROOT, "%.2f", roi);
    }

    String emitBatchCode(List<String> offers) {
        int count = offers == null ? 0 : offers.size();
        int profitable = this.tradeProfitCalculator.identifyProfitableTrades(offers == null ? List.of() : offers).size();
        return "trade:offer_batch:offers=" + count + ":profitable=" + profitable;
    }
}
