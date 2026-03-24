package dev.aicompanion.mod.observation.reporting;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class ReportFrequencyController {
    public static final int COMBAT_REPORT_INTERVAL = 20;
    public static final int PEACE_REPORT_INTERVAL = 200;
    public static final int EXPLORE_REPORT_INTERVAL = 100;
    public static final int BUILD_REPORT_INTERVAL = 80;
    private static final int MAX_QUEUE_SIZE = 32;
    private static final int MAX_HISTORY_SIZE = 24;
    private static final long DUPLICATE_WINDOW_TICKS = 80L;
    private static final double HIGH_URGENCY = 0.85D;
    private static final double IMMEDIATE_URGENCY = 0.95D;
    private static final String STATE_KEY = "report_frequency_state";
    private static final String LAST_EMISSION_TICK_KEY = "LastEmissionTick";
    private static final String HISTORY_KEY = "History";
    private static final String QUEUED_KEY = "Queued";
    private static final String WINDOWS_KEY = "Windows";
    private static final Comparator<QueuedReport> QUEUED_ORDER = Comparator
        .comparingDouble((QueuedReport report) -> report.urgency)
        .reversed()
        .thenComparingLong(report -> -report.lastQueuedTick)
        .thenComparingLong(report -> -report.firstQueuedTick);
    private final PriorityQueue<QueuedReport> queuedReports = new PriorityQueue<>(QUEUED_ORDER);
    private final Map<String, QueuedReport> queuedBySignature = new HashMap<>();
    private final Map<String, ReportWindow> windowsBySignature = new HashMap<>();
    private final ArrayDeque<ReportHistoryEntry> history = new ArrayDeque<>();
    private long lastEmissionTick = -1L;

    public boolean shouldReport(long lastReportTick, long currentTick, String situation) {
        return Math.max(0L, currentTick) - Math.max(0L, lastReportTick) >= getInterval(situation);
    }

    public boolean shouldReport(long lastReportTick, long currentTick, String situation, float fatigue) {
        return Math.max(0L, currentTick) - Math.max(0L, lastReportTick) >= calculateInterval(situation, fatigue);
    }

    public int getInterval(String situation) {
        String normalized = situation == null ? "" : situation.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "combat" -> COMBAT_REPORT_INTERVAL;
            case "explore" -> EXPLORE_REPORT_INTERVAL;
            case "build" -> BUILD_REPORT_INTERVAL;
            default -> PEACE_REPORT_INTERVAL;
        };
    }

    public int calculateInterval(String situation, float fatigue) {
        int base = getInterval(situation);
        return Math.max(10, Math.round(base * (1.0F + Math.max(0.0F, fatigue))));
    }

    public String routeReport(long currentTick, String situation, String reportCode, double urgency, boolean immediate) {
        String normalizedCode = reportCode == null ? "" : reportCode.trim();
        if (normalizedCode.isBlank()) {
            return "";
        }
        long safeTick = Math.max(0L, currentTick);
        ReportCandidate candidate = createCandidate(normalizedCode, situation, urgency, immediate, safeTick);
        queueCandidate(candidate, safeTick);
        if (!candidate.immediate && candidate.repeatCount <= 1 && !readyToEmit(candidate, safeTick)) {
            return "";
        }
        return emitBestCandidate(safeTick);
    }

    public List<String> recentReportContext(int limit) {
        if (this.history.isEmpty()) {
            return List.of();
        }
        int max = Math.max(1, limit);
        List<String> recent = new ArrayList<>();
        for (ReportHistoryEntry entry : this.history) {
            recent.add(entry.toContextCode());
            if (recent.size() >= max) {
                break;
            }
        }
        return List.copyOf(recent);
    }

    public void writeNbt(NbtCompound root) {
        NbtCompound state = new NbtCompound();
        state.putLong(LAST_EMISSION_TICK_KEY, this.lastEmissionTick);
        NbtList historyList = new NbtList();
        for (ReportHistoryEntry entry : this.history) {
            historyList.add(entry.toNbt());
        }
        state.put(HISTORY_KEY, historyList);
        NbtList queuedList = new NbtList();
        for (QueuedReport queued : this.queuedReports.stream().sorted(QUEUED_ORDER).toList()) {
            queuedList.add(queued.toNbt());
        }
        state.put(QUEUED_KEY, queuedList);
        NbtList windowList = new NbtList();
        for (Map.Entry<String, ReportWindow> entry : this.windowsBySignature.entrySet()) {
            NbtCompound windowNbt = entry.getValue().toNbt();
            windowNbt.putString("Signature", entry.getKey());
            windowList.add(windowNbt);
        }
        state.put(WINDOWS_KEY, windowList);
        root.put(STATE_KEY, state);
    }

    public void readNbt(NbtCompound root) {
        this.queuedReports.clear();
        this.queuedBySignature.clear();
        this.windowsBySignature.clear();
        this.history.clear();
        this.lastEmissionTick = -1L;
        if (root == null || !root.contains(STATE_KEY)) {
            return;
        }
        NbtCompound state = root.getCompound(STATE_KEY);
        this.lastEmissionTick = state.contains(LAST_EMISSION_TICK_KEY) ? state.getLong(LAST_EMISSION_TICK_KEY) : -1L;
        NbtList historyList = state.getList(HISTORY_KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < historyList.size(); i++) {
            ReportHistoryEntry entry = ReportHistoryEntry.fromNbt(historyList.getCompound(i));
            if (entry != null) {
                this.history.addLast(entry);
            }
        }
        trimHistory();
        NbtList queuedList = state.getList(QUEUED_KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < queuedList.size(); i++) {
            QueuedReport queued = QueuedReport.fromNbt(queuedList.getCompound(i));
            if (queued != null) {
                this.queuedReports.add(queued);
                this.queuedBySignature.put(queued.signature, queued);
            }
        }
        trimQueue();
        NbtList windowList = state.getList(WINDOWS_KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < windowList.size(); i++) {
            NbtCompound windowNbt = windowList.getCompound(i);
            String signature = windowNbt.getString("Signature");
            if (signature == null || signature.isBlank()) {
                continue;
            }
            this.windowsBySignature.put(signature, ReportWindow.fromNbt(windowNbt));
        }
    }

    private ReportCandidate createCandidate(String reportCode, String situation, double urgency, boolean immediate, long currentTick) {
        double safeUrgency = clampUrgency(urgency);
        String safeSituation = normalizeSituation(situation);
        String type = classifyType(reportCode);
        String signature = signatureFor(reportCode, type);
        ReportWindow previous = this.windowsBySignature.get(signature);
        String trend = trendFor(previous, safeUrgency, currentTick);
        String channel = channelFor(safeUrgency, type);
        String tone = toneFor(safeUrgency, safeSituation);
        int repeatCount = duplicateCount(previous, safeUrgency, immediate, currentTick);
        return new ReportCandidate(reportCode, safeSituation, type, signature, safeUrgency, immediate, repeatCount, trend, channel, tone);
    }

    private void queueCandidate(ReportCandidate candidate, long currentTick) {
        QueuedReport existing = this.queuedBySignature.get(candidate.signature);
        if (existing == null) {
            QueuedReport queued = new QueuedReport(
                candidate.reportCode,
                candidate.situation,
                candidate.type,
                candidate.signature,
                candidate.urgency,
                candidate.immediate,
                candidate.repeatCount,
                candidate.trend,
                candidate.channel,
                candidate.tone,
                candidate.repeatCount > 1 ? 1 : 0,
                currentTick,
                currentTick
            );
            this.queuedReports.add(queued);
            this.queuedBySignature.put(candidate.signature, queued);
            trimQueue();
            return;
        }
        this.queuedReports.remove(existing);
        existing.reportCode = candidate.reportCode;
        existing.situation = candidate.situation;
        existing.type = candidate.type;
        existing.urgency = Math.max(existing.urgency, candidate.urgency);
        existing.immediate = existing.immediate || candidate.immediate;
        existing.repeatCount = Math.max(existing.repeatCount, candidate.repeatCount);
        existing.trend = candidate.trend;
        existing.channel = candidate.channel;
        existing.tone = candidate.tone;
        existing.lastQueuedTick = Math.max(existing.lastQueuedTick, currentTick);
        existing.suppressedCount++;
        this.queuedReports.add(existing);
    }

    private boolean readyToEmit(ReportCandidate candidate, long currentTick) {
        if (candidate.immediate || candidate.urgency >= IMMEDIATE_URGENCY) {
            return true;
        }
        int requiredInterval = adjustedInterval(candidate.situation, candidate.urgency, candidate.repeatCount);
        long elapsed = this.lastEmissionTick < 0L ? Long.MAX_VALUE : currentTick - this.lastEmissionTick;
        if (elapsed >= requiredInterval) {
            return true;
        }
        return candidate.urgency >= HIGH_URGENCY;
    }

    private String emitBestCandidate(long currentTick) {
        while (!this.queuedReports.isEmpty()) {
            QueuedReport top = this.queuedReports.peek();
            if (top == null) {
                return "";
            }
            if (!top.immediate) {
                int requiredInterval = adjustedInterval(top.situation, top.urgency, top.repeatCount);
                long elapsed = this.lastEmissionTick < 0L ? Long.MAX_VALUE : currentTick - this.lastEmissionTick;
                if (elapsed < requiredInterval && top.urgency < HIGH_URGENCY) {
                    return "";
                }
            }
            this.queuedReports.poll();
            this.queuedBySignature.remove(top.signature);
            this.lastEmissionTick = currentTick;
            this.windowsBySignature.put(top.signature, new ReportWindow(currentTick, top.urgency, top.repeatCount, top.reportCode));
            this.history.addFirst(new ReportHistoryEntry(
                currentTick,
                top.reportCode,
                top.type,
                top.channel,
                top.tone,
                top.trend,
                top.repeatCount,
                top.urgency
            ));
            trimHistory();
            return top.reportCode;
        }
        return "";
    }

    private int adjustedInterval(String situation, double urgency, int repeatCount) {
        int base = getInterval(situation);
        double urgencyModifier = 1.25D - clampUrgency(urgency);
        double repeatModifier = repeatCount > 1 ? 0.85D : 1.0D;
        return Math.max(10, (int) Math.round(base * urgencyModifier * repeatModifier));
    }

    private void trimQueue() {
        while (this.queuedReports.size() > MAX_QUEUE_SIZE) {
            QueuedReport removed = this.queuedReports.stream().max(QUEUED_ORDER).orElse(null);
            if (removed != null) {
                this.queuedReports.remove(removed);
                this.queuedBySignature.remove(removed.signature);
            }
        }
    }

    private void trimHistory() {
        while (this.history.size() > MAX_HISTORY_SIZE) {
            this.history.removeLast();
        }
    }

    private static double clampUrgency(double urgency) {
        return Math.max(0.0D, Math.min(1.0D, urgency));
    }

    private static String normalizeSituation(String situation) {
        if (situation == null || situation.isBlank()) {
            return "peace";
        }
        return situation.trim().toLowerCase(Locale.ROOT);
    }

    private static int duplicateCount(ReportWindow previous, double urgency, boolean immediate, long currentTick) {
        if (previous == null || immediate) {
            return 1;
        }
        if (currentTick - previous.tick > DUPLICATE_WINDOW_TICKS) {
            return 1;
        }
        if (urgency > previous.urgency + 0.08D) {
            return 1;
        }
        return previous.repeatCount + 1;
    }

    private static String classifyType(String reportCode) {
        if (reportCode.startsWith("observation:forecast:")) {
            return "forecast";
        }
        if (reportCode.startsWith("observation:movement_hazard:")) {
            return "movement";
        }
        if (reportCode.startsWith("observation:danger_surface:")) {
            return "danger_surface";
        }
        if (reportCode.startsWith("observation:")) {
            String[] parts = reportCode.split(":");
            return parts.length >= 2 ? parts[1] : "observation";
        }
        if (reportCode.contains("alert")) {
            return "alert";
        }
        return "status";
    }

    private static String signatureFor(String reportCode, String type) {
        if (reportCode == null || reportCode.isBlank()) {
            return type;
        }
        String[] parts = reportCode.split(":");
        List<String> signature = new ArrayList<>();
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            if (part.startsWith("pos=")
                || part.startsWith("retreat=")
                || part.startsWith("path_len=")
                || part.startsWith("path_score=")
                || part.startsWith("zone_count=")
                || part.startsWith("zone_score=")
                || part.startsWith("corridor_len=")
                || part.startsWith("radius=")
                || part.startsWith("severity=")) {
                continue;
            }
            signature.add(part);
            if (signature.size() >= 5) {
                break;
            }
        }
        return signature.isEmpty() ? type : String.join(":", signature);
    }

    private static String trendFor(ReportWindow previous, double urgency, long currentTick) {
        if (previous == null) {
            return "new";
        }
        double delta = urgency - previous.urgency;
        if (currentTick - previous.tick <= DUPLICATE_WINDOW_TICKS && Math.abs(delta) <= 0.08D) {
            return "repeat";
        }
        if (delta >= 0.12D) {
            return "rising";
        }
        if (delta <= -0.12D) {
            return "easing";
        }
        return "steady";
    }

    private static String channelFor(double urgency, String type) {
        if (urgency >= HIGH_URGENCY || "danger_surface".equals(type)) {
            return "alert";
        }
        if (urgency >= 0.55D) {
            return "advise";
        }
        return "ambient";
    }

    private static String toneFor(double urgency, String situation) {
        if (urgency >= HIGH_URGENCY) {
            return "urgent";
        }
        if ("combat".equals(situation)) {
            return "focused";
        }
        if ("build".equals(situation)) {
            return "measured";
        }
        return "calm";
    }

    private record ReportCandidate(
        String reportCode,
        String situation,
        String type,
        String signature,
        double urgency,
        boolean immediate,
        int repeatCount,
        String trend,
        String channel,
        String tone
    ) {
    }

    private static final class QueuedReport {
        private String reportCode;
        private String situation;
        private String type;
        private final String signature;
        private double urgency;
        private boolean immediate;
        private int repeatCount;
        private String trend;
        private String channel;
        private String tone;
        private int suppressedCount;
        private final long firstQueuedTick;
        private long lastQueuedTick;

        private QueuedReport(
            String reportCode,
            String situation,
            String type,
            String signature,
            double urgency,
            boolean immediate,
            int repeatCount,
            String trend,
            String channel,
            String tone,
            int suppressedCount,
            long firstQueuedTick,
            long lastQueuedTick
        ) {
            this.reportCode = reportCode;
            this.situation = situation;
            this.type = type;
            this.signature = signature;
            this.urgency = urgency;
            this.immediate = immediate;
            this.repeatCount = repeatCount;
            this.trend = trend;
            this.channel = channel;
            this.tone = tone;
            this.suppressedCount = suppressedCount;
            this.firstQueuedTick = firstQueuedTick;
            this.lastQueuedTick = lastQueuedTick;
        }

        private NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("ReportCode", this.reportCode);
            nbt.putString("Situation", this.situation);
            nbt.putString("Type", this.type);
            nbt.putString("Signature", this.signature);
            nbt.putDouble("Urgency", this.urgency);
            nbt.putBoolean("Immediate", this.immediate);
            nbt.putInt("RepeatCount", this.repeatCount);
            nbt.putString("Trend", this.trend);
            nbt.putString("Channel", this.channel);
            nbt.putString("Tone", this.tone);
            nbt.putInt("SuppressedCount", this.suppressedCount);
            nbt.putLong("FirstQueuedTick", this.firstQueuedTick);
            nbt.putLong("LastQueuedTick", this.lastQueuedTick);
            return nbt;
        }

        private static QueuedReport fromNbt(NbtCompound nbt) {
            if (nbt == null) {
                return null;
            }
            String signature = nbt.getString("Signature");
            if (signature == null || signature.isBlank()) {
                return null;
            }
            return new QueuedReport(
                nbt.getString("ReportCode"),
                nbt.getString("Situation"),
                nbt.getString("Type"),
                signature,
                nbt.contains("Urgency") ? nbt.getDouble("Urgency") : 0.0D,
                nbt.getBoolean("Immediate"),
                Math.max(1, nbt.getInt("RepeatCount")),
                nbt.getString("Trend"),
                nbt.getString("Channel"),
                nbt.getString("Tone"),
                Math.max(0, nbt.getInt("SuppressedCount")),
                nbt.getLong("FirstQueuedTick"),
                nbt.getLong("LastQueuedTick")
            );
        }
    }

    private record ReportWindow(long tick, double urgency, int repeatCount, String reportCode) {
        private NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("Tick", this.tick);
            nbt.putDouble("Urgency", this.urgency);
            nbt.putInt("RepeatCount", this.repeatCount);
            nbt.putString("ReportCode", this.reportCode);
            return nbt;
        }

        private static ReportWindow fromNbt(NbtCompound nbt) {
            if (nbt == null) {
                return new ReportWindow(0L, 0.0D, 1, "");
            }
            return new ReportWindow(
                nbt.getLong("Tick"),
                nbt.contains("Urgency") ? nbt.getDouble("Urgency") : 0.0D,
                Math.max(1, nbt.getInt("RepeatCount")),
                nbt.getString("ReportCode")
            );
        }
    }

    private record ReportHistoryEntry(
        long tick,
        String reportCode,
        String type,
        String channel,
        String tone,
        String trend,
        int repeatCount,
        double urgency
    ) {
        private String toContextCode() {
            return "observation:report:type="
                + safe(type)
                + ":channel="
                + safe(channel)
                + ":tone="
                + safe(tone)
                + ":trend="
                + safe(trend)
                + ":repeat="
                + Math.max(1, repeatCount)
                + ":urgency="
                + String.format(Locale.ROOT, "%.2f", clampUrgency(urgency))
                + ":key="
                + compactKey(reportCode)
                + ":tick="
                + Math.max(0L, tick);
        }

        private NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("Tick", this.tick);
            nbt.putString("ReportCode", this.reportCode);
            nbt.putString("Type", this.type);
            nbt.putString("Channel", this.channel);
            nbt.putString("Tone", this.tone);
            nbt.putString("Trend", this.trend);
            nbt.putInt("RepeatCount", this.repeatCount);
            nbt.putDouble("Urgency", this.urgency);
            return nbt;
        }

        private static ReportHistoryEntry fromNbt(NbtCompound nbt) {
            if (nbt == null) {
                return null;
            }
            return new ReportHistoryEntry(
                nbt.getLong("Tick"),
                nbt.getString("ReportCode"),
                nbt.getString("Type"),
                nbt.getString("Channel"),
                nbt.getString("Tone"),
                nbt.getString("Trend"),
                Math.max(1, nbt.getInt("RepeatCount")),
                nbt.contains("Urgency") ? nbt.getDouble("Urgency") : 0.0D
            );
        }

        private static String compactKey(String reportCode) {
            if (reportCode == null || reportCode.isBlank()) {
                return "unknown";
            }
            return reportCode
                .toLowerCase(Locale.ROOT)
                .replace(':', '_')
                .replace('=', '_')
                .replace(',', '_');
        }

        private static String safe(String value) {
            return value == null || value.isBlank() ? "none" : value;
        }
    }
}
