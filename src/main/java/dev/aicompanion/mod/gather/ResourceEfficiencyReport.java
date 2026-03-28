package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import dev.aicompanion.mod.AiCompanionMod;

public final class ResourceEfficiencyReport {
    static final int MIN_SAMPLES = 3;
    static final int MAX_HISTORY = 100;
    static final double EFFICIENCY_GOOD_THRESHOLD = 0.8D;
    static final double EFFICIENCY_POOR_THRESHOLD = 0.4D;

    record GatherSession(String resource, int blocksGathered, long durationTicks, long timestamp) {}
    record EfficiencyMetrics(double blocksPerMinute, double itemsPerTrip, double comparedToAverage, String rating) {}
    record EfficiencyReportData(Map<String, EfficiencyMetrics> metrics, String overallRating, String statusCode) {}

    private final List<GatherSession> history = new ArrayList<>();

    void recordSession(String resource, int blocksGathered, long durationTicks, long timestamp) {
        try {
            if (resource == null || blocksGathered <= 0 || durationTicks <= 0) {
                return;
            }
            history.add(new GatherSession(resource, blocksGathered, durationTicks, timestamp));
            if (history.size() > MAX_HISTORY) {
                history.remove(0);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[ResourceEfficiencyReport] Swallowed exception", ignored);
        }
    }

    EfficiencyReportData generateReport() {
        try {
            if (history.isEmpty()) {
                return new EfficiencyReportData(Map.of(), "no_data", "efficiency:no_data");
            }
            Map<String, List<GatherSession>> byResource = new LinkedHashMap<>();
            for (GatherSession session : history) {
                byResource.computeIfAbsent(session.resource(), k -> new ArrayList<>()).add(session);
            }
            Map<String, EfficiencyMetrics> metrics = new LinkedHashMap<>();
            double totalRating = 0.0D;
            int count = 0;
            for (Map.Entry<String, List<GatherSession>> entry : byResource.entrySet()) {
                EfficiencyMetrics metric = calculateMetrics(entry.getValue());
                metrics.put(entry.getKey(), metric);
                totalRating += metric.comparedToAverage();
                count++;
            }
            double avgRating = count > 0 ? totalRating / count : 0.0D;
            String overallRating = rateEfficiency(avgRating);
            return new EfficiencyReportData(metrics, overallRating, "efficiency:ok:resources=" + count);
        } catch (Exception e) {
            return new EfficiencyReportData(Map.of(), "error", "efficiency:error:" + e.getMessage());
        }
    }

    EfficiencyMetrics getMetrics(String resource) {
        try {
            List<GatherSession> sessions = new ArrayList<>();
            for (GatherSession session : history) {
                if (session.resource().equals(resource)) {
                    sessions.add(session);
                }
            }
            if (sessions.isEmpty()) {
                return new EfficiencyMetrics(0.0D, 0.0D, 0.0D, "no_data");
            }
            return calculateMetrics(sessions);
        } catch (Exception e) {
            return new EfficiencyMetrics(0.0D, 0.0D, 0.0D, "error");
        }
    }

    double compareToHistoricalAverage(String resource, double currentRate) {
        try {
            EfficiencyMetrics avg = getMetrics(resource);
            if (avg.blocksPerMinute() <= 0.0D) {
                return 1.0D;
            }
            return currentRate / avg.blocksPerMinute();
        } catch (Exception e) {
            return 1.0D;
        }
    }

    String emitCode(EfficiencyReportData report) {
        if (report == null) {
            return "efficiency:none";
        }
        return report.statusCode();
    }

    int sessionCount() {
        return history.size();
    }

    private EfficiencyMetrics calculateMetrics(List<GatherSession> sessions) {
        if (sessions == null || sessions.isEmpty()) {
            return new EfficiencyMetrics(0.0D, 0.0D, 0.0D, "no_data");
        }
        long totalBlocks = 0;
        long totalTicks = 0;
        for (GatherSession session : sessions) {
            totalBlocks += session.blocksGathered();
            totalTicks += session.durationTicks();
        }
        double minutes = totalTicks / 1200.0D;
        double blocksPerMinute = minutes > 0 ? totalBlocks / minutes : 0.0D;
        double itemsPerTrip = sessions.size() > 0 ? (double) totalBlocks / sessions.size() : 0.0D;

        double allTimeAvg = calculateAllTimeAverage();
        double comparedToAvg = allTimeAvg > 0 ? blocksPerMinute / allTimeAvg : 1.0D;
        String rating = rateEfficiency(comparedToAvg);

        return new EfficiencyMetrics(blocksPerMinute, itemsPerTrip, comparedToAvg, rating);
    }

    private double calculateAllTimeAverage() {
        long totalBlocks = 0;
        long totalTicks = 0;
        for (GatherSession session : history) {
            totalBlocks += session.blocksGathered();
            totalTicks += session.durationTicks();
        }
        double minutes = totalTicks / 1200.0D;
        return minutes > 0 ? totalBlocks / minutes : 0.0D;
    }

    private String rateEfficiency(double ratio) {
        if (ratio >= EFFICIENCY_GOOD_THRESHOLD * 2) return "excellent";
        if (ratio >= EFFICIENCY_GOOD_THRESHOLD) return "good";
        if (ratio >= EFFICIENCY_POOR_THRESHOLD) return "average";
        return "poor";
    }
}
