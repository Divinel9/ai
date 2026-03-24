package dev.aicompanion.mod.gather;

final class TradeProfitLossTracker {
    static final String TRANSACTION_BUY = "buy";
    static final double LOSS_WARNING_THRESHOLD = -5.0D;
    static final int PROFIT_HISTORY_SIZE = 100;

    private int income;
    private int expense;
    private final java.util.List<Integer> history = new java.util.ArrayList<>();

    void recordTransaction(String type, int amount) {
        int normalizedAmount = Math.max(0, amount);
        if (TRANSACTION_BUY.equalsIgnoreCase(type)) {
            this.expense += normalizedAmount;
            recordDelta(-normalizedAmount);
            return;
        }
        this.income += normalizedAmount;
        recordDelta(normalizedAmount);
    }

    int getNetProfit() {
        return this.income - this.expense;
    }

    double averageDelta() {
        if (this.history.isEmpty()) {
            return 0.0D;
        }
        return this.history.stream().mapToInt(Integer::intValue).average().orElse(0.0D);
    }

    boolean isLossWarning() {
        return getNetProfit() <= LOSS_WARNING_THRESHOLD;
    }

    String emitCode() {
        return "trade:profit_loss:income="
            + this.income
            + ":expense="
            + this.expense
            + ":net="
            + getNetProfit();
    }

    private void recordDelta(int delta) {
        if (this.history.size() >= PROFIT_HISTORY_SIZE) {
            this.history.remove(0);
        }
        this.history.add(delta);
    }
}
