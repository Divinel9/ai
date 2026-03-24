package dev.aicompanion.mod.gather;

final class TradeCalendar {
    static final long DAY_TICKS = 24000L;
    static final long TRADE_WINDOW_START = 2000L;
    static final long TRADE_WINDOW_END = 9000L;
    static final long RESTOCK_CYCLE_TICKS = 48000L;
    static final int RESTOCK_PER_DAY = 2;
    static final long RESTOCK_AFTER_WORK_TICKS = 2000L;
    static final long VISIT_BEFORE_RESTOCK_BUFFER = 200L;

    boolean isTradeWindow(long worldTick) {
        long dayTick = Math.floorMod(worldTick, DAY_TICKS);
        return dayTick >= TRADE_WINDOW_START && dayTick <= TRADE_WINDOW_END;
    }

    long getNextTradeWindow(long worldTick) {
        long dayTick = Math.floorMod(worldTick, DAY_TICKS);
        if (isTradeWindow(worldTick)) {
            return 0L;
        }
        if (dayTick < TRADE_WINDOW_START) {
            return TRADE_WINDOW_START - dayTick;
        }
        return DAY_TICKS - dayTick + TRADE_WINDOW_START;
    }

    long getRestockCountdown(long lastRestockTick, long currentTick) {
        long elapsed = Math.max(0L, currentTick - Math.max(0L, lastRestockTick));
        long cycleProgress = elapsed % RESTOCK_CYCLE_TICKS;
        return cycleProgress == 0L ? RESTOCK_CYCLE_TICKS : RESTOCK_CYCLE_TICKS - cycleProgress;
    }

    long nextRestockTick(long worldTick, long lastWorkTick) {
        long dayStart = Math.floorDiv(Math.max(0L, worldTick), DAY_TICKS) * DAY_TICKS;
        long firstWindow = dayStart + RESTOCK_AFTER_WORK_TICKS;
        long secondWindow = dayStart + 12000L + RESTOCK_AFTER_WORK_TICKS;
        long candidate = Math.max(firstWindow, Math.max(0L, lastWorkTick) + RESTOCK_AFTER_WORK_TICKS);
        if (candidate <= worldTick) {
            candidate = secondWindow;
        }
        if (candidate <= worldTick) {
            candidate = dayStart + DAY_TICKS + RESTOCK_AFTER_WORK_TICKS;
        }
        return candidate;
    }

    long bestVisitTick(long worldTick, long lastWorkTick) {
        return Math.max(0L, nextRestockTick(worldTick, lastWorkTick) - VISIT_BEFORE_RESTOCK_BUFFER);
    }

    String emitCode(long worldTick, long restockEta) {
        long dayTick = Math.floorMod(worldTick, DAY_TICKS);
        String window = dayTick < 6000L ? "morning" : dayTick < 12000L ? "midday" : dayTick < 18000L ? "evening" : "night";
        return "trade:calendar:window=" + window + ":restock_eta=" + Math.max(0L, restockEta);
    }
}
