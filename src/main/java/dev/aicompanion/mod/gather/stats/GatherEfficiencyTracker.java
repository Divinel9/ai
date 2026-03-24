package dev.aicompanion.mod.gather.stats;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

public final class GatherEfficiencyTracker {
    public static final int EFFICIENCY_PERIOD_TICKS = 2400;

    private final NavigableMap<Long, Integer> efficiencyByPeriod = new TreeMap<>();

    public void recordEfficiency(long tick, int itemsCollected) {
        if (itemsCollected <= 0) {
            return;
        }
        long safeTick = Math.max(0L, tick);
        long periodStart = (safeTick / EFFICIENCY_PERIOD_TICKS) * EFFICIENCY_PERIOD_TICKS;
        this.efficiencyByPeriod.merge(periodStart, itemsCollected, Integer::sum);
    }

    public List<EfficiencyPoint> getEfficiencyHistory(int periods) {
        if (periods <= 0 || this.efficiencyByPeriod.isEmpty()) {
            return List.of();
        }
        List<EfficiencyPoint> history = new ArrayList<>();
        this.efficiencyByPeriod.descendingMap().entrySet().stream()
            .limit(periods)
            .sorted(java.util.Map.Entry.comparingByKey())
            .forEach(entry -> history.add(new EfficiencyPoint(entry.getKey(), entry.getValue())));
        return history;
    }

    public int latestEfficiency() {
        return this.efficiencyByPeriod.isEmpty() ? 0 : this.efficiencyByPeriod.lastEntry().getValue();
    }

    public record EfficiencyPoint(long periodStartTick, int itemsCollected) {
    }
}
