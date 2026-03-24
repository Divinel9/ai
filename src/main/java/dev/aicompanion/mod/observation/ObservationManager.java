package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.config.ObservationConfig;
import dev.aicompanion.mod.observation.filter.ObservationFilter;
import dev.aicompanion.mod.observation.hazard.NetherHazardDetector;
import dev.aicompanion.mod.observation.log.ObservationLogger;
import dev.aicompanion.mod.observation.queue.ObservationEventQueue;
import dev.aicompanion.mod.observation.scanner.GameDayTracker;
import dev.aicompanion.mod.observation.sound.AmbientNoiseLevel;
import dev.aicompanion.mod.observation.stats.ObservationStats;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class ObservationManager {
    public static final int TICK_BUDGET_MS = 5;
    private static final int MAX_RECENT_SIGNALS = 16;
    private final ObservationReportHandler fallbackHandler = new ObservationReportHandler();
    private final ObservationEventQueue queue = new ObservationEventQueue();
    private final ObservationLogger logger = new ObservationLogger();
    private final ObservationFilter filter = new ObservationFilter();
    private final ObservationStats stats = new ObservationStats();
    private final ObservationConfig config = new ObservationConfig();
    private final AmbientNoiseLevel ambientNoiseLevel = new AmbientNoiseLevel();
    private final NetherHazardDetector netherHazardDetector = new NetherHazardDetector();
    private final GameDayTracker gameDayTracker = new GameDayTracker();
    private final ArrayDeque<String> recentSignals = new ArrayDeque<>();

    public List<String> tick(ServerWorld world, CompanionEntity companion) {
        if (world == null || companion == null) {
            return List.of();
        }
        List<String> results = new ArrayList<>();
        collect(results, handler(companion).tickAutonomousObservation(companion), world.getTime(), "autonomous");
        this.gameDayTracker.update(world.getTime()).ifPresent(signal -> collect(results, signal, world.getTime(), "calendar"));
        detectNoiseSignal().ifPresent(signal -> collect(results, signal, world.getTime(), "sound"));
        detectNetherHazard(world, companion).ifPresent(signal -> collect(results, signal, world.getTime(), "hazard"));
        drainQueue(results);
        return List.copyOf(results);
    }

    public ObservationStats stats() {
        return this.stats;
    }

    public ObservationLogger logger() {
        return this.logger;
    }

    public ObservationConfig config() {
        return this.config;
    }

    public List<String> recentSignals(int limit) {
        if (this.recentSignals.isEmpty()) {
            return List.of();
        }
        int max = Math.max(1, limit);
        List<String> snapshot = new ArrayList<>();
        for (String signal : this.recentSignals) {
            snapshot.add(signal);
            if (snapshot.size() >= max) {
                break;
            }
        }
        return List.copyOf(snapshot);
    }

    public double dangerPressure() {
        if (this.recentSignals.isEmpty()) {
            return 0.0D;
        }
        double pressure = 0.0D;
        int samples = 0;
        for (String signal : this.recentSignals) {
            pressure = Math.max(pressure, signalPressure(signal));
            samples++;
            if (samples >= 6) {
                break;
            }
        }
        return Math.max(0.0D, Math.min(1.0D, pressure));
    }

    public void captureSignal(String signal, long tick, String configKey) {
        List<String> sink = new ArrayList<>();
        collect(sink, signal, tick, configKey);
    }

    private void collect(List<String> results, String signal, long tick, String configKey) {
        if (signal == null || signal.isBlank() || !this.config.isEnabled(configKey) || !this.filter.shouldReport(signal, tick)) {
            return;
        }
        this.queue.enqueue(new ObservationEventQueue.ObservationEvent(signal, priority(signal)));
        this.logger.append(signal, tick);
        rememberSignal(signal);
        this.stats.record(category(signal));
        if (!results.contains(signal)) {
            results.add(signal);
        }
    }

    private void drainQueue(List<String> results) {
        for (int i = 0; i < ObservationEventQueue.BATCH_PROCESS_SIZE; i++) {
            var next = this.queue.dequeueNext();
            if (next.isEmpty()) {
                break;
            }
            if (!results.contains(next.get().code())) {
                results.add(next.get().code());
            }
        }
    }

    private java.util.Optional<String> detectNoiseSignal() {
        int recentEvents = this.logger.getLog(AmbientNoiseLevel.LOUD_THRESHOLD).size();
        AmbientNoiseLevel.NoiseLevel level = this.ambientNoiseLevel.classify(recentEvents);
        if (level == AmbientNoiseLevel.NoiseLevel.QUIET) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of("observation:ambient_noise:level=" + level.name().toLowerCase(java.util.Locale.ROOT));
    }

    private java.util.Optional<String> detectNetherHazard(ServerWorld world, CompanionEntity companion) {
        String dimensionId = world.getRegistryKey().getValue().getPath();
        boolean inNether = dimensionId.contains("nether");
        if (!inNether) {
            return java.util.Optional.empty();
        }
        BlockPos anchor = companion == null ? world.getSpawnPos() : companion.getBlockPos();
        NetherHazardDetector.HazardReport report = this.netherHazardDetector.scan(world, anchor);
        if (report.hazards().isEmpty()) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of("observation:nether_hazard:type=" + report.hazards().getFirst() + ":severity=" + report.severity());
    }

    private int priority(String signal) {
        return signal.contains("critical") || signal.contains("boss") || signal.contains("nether_hazard") ? 100 : 10;
    }

    private String category(String signal) {
        if (signal == null || signal.isBlank()) {
            return "unknown";
        }
        String[] parts = signal.split(":");
        if (parts.length >= 2 && "observation".equals(parts[0])) {
            String category = parts[1];
            int equals = category.indexOf('=');
            return equals >= 0 ? category.substring(0, equals) : category;
        }
        int index = signal.indexOf(':');
        return index < 0 ? signal : signal.substring(0, index);
    }

    private ObservationReportHandler handler(CompanionEntity companion) {
        if (companion != null && companion.getCompanionBrain() != null) {
            return companion.getCompanionBrain().getObservationReportHandler();
        }
        return this.fallbackHandler;
    }

    private void rememberSignal(String signal) {
        this.recentSignals.remove(signal);
        this.recentSignals.addFirst(signal);
        while (this.recentSignals.size() > MAX_RECENT_SIGNALS) {
            this.recentSignals.removeLast();
        }
    }

    private static double signalPressure(String signal) {
        if (signal == null || signal.isBlank()) {
            return 0.0D;
        }
        if (signal.startsWith("observation:danger_surface:")) {
            return 0.95D;
        }
        if (signal.startsWith("observation:movement_hazard:")) {
            return Math.max(0.45D, numericValue(signal, "risk=") / 100.0D);
        }
        if (signal.startsWith("observation:forecast:")) {
            return Math.max(0.35D, numericValue(signal, "severity=") / 100.0D);
        }
        if (signal.startsWith("alert:") || signal.startsWith("warning:")) {
            return 0.85D;
        }
        return 0.15D;
    }

    private static double numericValue(String signal, String token) {
        int index = signal.indexOf(token);
        if (index < 0) {
            return 0.0D;
        }
        int start = index + token.length();
        int end = signal.indexOf(':', start);
        String raw = end < 0 ? signal.substring(start) : signal.substring(start, end);
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ignored) {
            return 0.0D;
        }
    }
}
