package dev.aicompanion.mod.gather.report;

import java.util.Comparator;
import java.util.List;

public final class GatherGrandReport {
    private GatherGrandReport() {
    }

    public static String generateGrandReport(List<GatherSession> sessions) {
        if (sessions == null || sessions.isEmpty()) {
            return "";
        }
        int totalItems = sessions.stream().mapToInt(GatherSession::itemCount).sum();
        int totalValue = sessions.stream().mapToInt(GatherSession::totalValue).sum();
        long totalTicks = sessions.stream().mapToLong(GatherSession::elapsedTicks).sum();
        GatherSession best = sessions.stream()
            .max(Comparator.comparingInt(GatherSession::totalValue).thenComparingInt(GatherSession::itemCount))
            .orElse(new GatherSession("none", 0, 0, 0L));
        long averagePerSession = Math.round(totalItems / (double) Math.max(1, sessions.size()));
        long efficiency = Math.round(totalItems * (1200.0D / Math.max(1L, totalTicks)));
        return "gather:grand_report:sessions=" + sessions.size()
            + ":items=" + totalItems
            + ":value=" + totalValue
            + ":avg=" + averagePerSession
            + ":efficiency=" + efficiency
            + ":best=" + best.query();
    }

    public record GatherSession(String query, int itemCount, int totalValue, long elapsedTicks) {
    }
}
