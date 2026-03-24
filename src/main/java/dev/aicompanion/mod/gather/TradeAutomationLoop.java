package dev.aicompanion.mod.gather;

final class TradeAutomationLoop {
    static final boolean AUTO_TRADE_ENABLED = false;
    static final double MIN_AUTO_PROFIT = 0.15D;
    static final int RESOURCE_CHECK_INTERVAL = 200;
    static final int MAX_LOOP_CYCLES = 10;

    record TradeLoop(String buyItem, String sellItem, String merchantId, int cycleCount) {}

    TradeLoop createLoop(String buyItem, String sellItem, String merchantId) {
        return new TradeLoop(normalize(buyItem), normalize(sellItem), normalize(merchantId), 0);
    }

    boolean canContinue(TradeLoop loop) {
        return loop != null && loop.cycleCount() < MAX_LOOP_CYCLES;
    }

    boolean shouldContinue(TradeLoop loop, double profitMargin, int stock) {
        return AUTO_TRADE_ENABLED && canContinue(loop) && profitMargin >= MIN_AUTO_PROFIT && stock > 0;
    }

    TradeLoop incrementCycle(TradeLoop loop) {
        if (loop == null) {
            return createLoop("", "", "");
        }
        return new TradeLoop(loop.buyItem(), loop.sellItem(), loop.merchantId(), loop.cycleCount() + 1);
    }

    String loopStatusCode(TradeLoop loop) {
        return "trade:loop:merchant=" + loop.merchantId() + ":cycle=" + loop.cycleCount();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
