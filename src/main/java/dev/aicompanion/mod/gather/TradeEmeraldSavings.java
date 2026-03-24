package dev.aicompanion.mod.gather;

final class TradeEmeraldSavings {
    static final int DEFAULT_SAVINGS_TARGET = 64;
    static final double SPENDING_LIMIT_PCT = 0.3D;

    int deposit(int amount, int currentBalance) {
        return Math.max(0, currentBalance) + Math.max(0, amount);
    }

    int withdraw(int amount, int currentBalance) {
        return Math.max(0, Math.max(0, currentBalance) - Math.max(0, amount));
    }

    int getBalance(int deposits, int withdrawals) {
        return Math.max(0, Math.max(0, deposits) - Math.max(0, withdrawals));
    }

    int getSavingsGoal(String goalItem, int itemPrice) {
        int floor = switch (goalItem == null ? "" : goalItem) {
            case "diamond_gear", "netherite_upgrade" -> DEFAULT_SAVINGS_TARGET * 2;
            case "enchanted_book", "ender_pearl" -> DEFAULT_SAVINGS_TARGET;
            default -> DEFAULT_SAVINGS_TARGET;
        };
        return Math.max(floor, Math.max(0, itemPrice));
    }

    int getProgressToGoal(int balance, int goal) {
        if (goal <= 0) {
            return balance > 0 ? 100 : 0;
        }
        return (int) Math.min(100L, Math.round(((double) Math.max(0, balance) / (double) goal) * 100.0D));
    }

    String emitCode(int balance, int goal) {
        return "trade:savings:balance=" + Math.max(0, balance) + ":goal=" + Math.max(0, goal);
    }

    int spendingBudget(int current) {
        return (int) Math.max(0L, Math.round(Math.max(0, current) * SPENDING_LIMIT_PCT));
    }

    String emitCode(int current) {
        return "trade:savings:target=" + DEFAULT_SAVINGS_TARGET
            + ":current=" + Math.max(0, current)
            + ":budget=" + spendingBudget(current);
    }
}
