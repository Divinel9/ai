package dev.aicompanion.mod.gather;

final class TradeHistoryLogger {
    private final TradeHistoryRecorder tradeHistoryRecorder = new TradeHistoryRecorder();

    void record(String villagerId, String itemType, int quantity, int price, long tick) {
        this.tradeHistoryRecorder.logTrade(villagerId, itemType, quantity, price, tick);
    }

    String emitCode() {
        return this.tradeHistoryRecorder.emitCode();
    }
}
