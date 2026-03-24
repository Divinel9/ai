package dev.aicompanion.mod.gather;

final class TradeEmeraldReserveVault {
    static final int INTEREST_PERIOD_DAYS = 10;
    static final double INTEREST_RATE = 0.01D;

    record ReservePlan(int carried, int reserve, int remote) {}

    private int balance;

    int deposit(int amount) {
        balance += Math.max(0, amount);
        return balance;
    }

    int withdraw(int amount, int currentVault) {
        int available = Math.max(0, currentVault);
        return Math.max(0, available - Math.max(0, amount));
    }

    int getVaultBalance(int deposited, int withdrawn) {
        return Math.max(0, Math.max(0, deposited) - Math.max(0, withdrawn));
    }

    boolean isSecure(boolean hasChest, boolean hasLock) {
        return hasChest && hasLock;
    }

    int getInterest(int currentBalance, int daysPassed) {
        int periods = Math.max(0, daysPassed) / INTEREST_PERIOD_DAYS;
        return (int) Math.floor(Math.max(0, currentBalance) * INTEREST_RATE * periods);
    }

    String emitCode(int currentBalance, boolean secure) {
        return "trade:vault:balance=" + Math.max(0, currentBalance) + ":secure=" + secure;
    }

    ReservePlan distribute(int emeralds) {
        int total = Math.max(0, emeralds);
        int carried = Math.min(16, total);
        int reserve = Math.min(32, Math.max(0, total - carried));
        int remote = Math.max(0, total - carried - reserve);
        return new ReservePlan(carried, reserve, remote);
    }

    String emitCode(ReservePlan plan) {
        ReservePlan normalized = plan == null ? new ReservePlan(0, 0, 0) : plan;
        return "trade:reserve:carried=" + normalized.carried()
            + ":reserve=" + normalized.reserve()
            + ":remote=" + normalized.remote();
    }
}
