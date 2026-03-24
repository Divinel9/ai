package dev.aicompanion.mod.gather;

final class TradePiglinBarter {
    private final TradePiglinBartering tradePiglinBartering = new TradePiglinBartering();

    String emitCode(int goldIngots) {
        return this.tradePiglinBartering.emitCode("gold_ingot", this.tradePiglinBartering.evaluateBarteringValue("gold_ingot", goldIngots));
    }
}
