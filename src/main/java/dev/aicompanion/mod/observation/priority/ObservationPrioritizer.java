package dev.aicompanion.mod.observation.priority;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;

public final class ObservationPrioritizer {
    public static final int ENEMY_PRIORITY = 4;
    public static final int PLAYER_PRIORITY = 3;
    public static final int RESOURCE_PRIORITY = 2;
    public static final int ENV_PRIORITY = 1;
    private static final boolean NULL_RESULT_LOG = true;
    private static final double EMPTY_RESULT_PENALTY = 0.0D;
    private static final boolean NULL_CHECK_STRICT = true;
    private static final double BROADCAST_RANGE = 64.0D;
    private static final double DATA_REDUCE_RANGE = 128.0D;
    private static final double FULL_DATA_RANGE = 32.0D;
    private static final boolean USE_CONCURRENT_COLLECTIONS = true;
    private static final double READ_LOCK_TIMEOUT_MS = 10.0D;
    private static final double WRITE_LOCK_TIMEOUT_MS = 50.0D;
    private final AtomicReference<ObservationPreset> preset = new AtomicReference<>(ObservationPreset.PEACEFUL);
    private final CopyOnWriteArrayList<String> lastPrioritized = new CopyOnWriteArrayList<>();

    public int getPriority(String observationType) {
        String normalized = observationType == null ? "" : observationType.trim().toLowerCase(Locale.ROOT);
        int basePriority;
        if (normalized.contains("enemy") || normalized.contains("hostile") || normalized.contains("threat")) {
            basePriority = ENEMY_PRIORITY;
        } else if (normalized.contains("player")) {
            basePriority = PLAYER_PRIORITY;
        } else if (normalized.contains("resource") || normalized.contains("ore") || normalized.contains("item")) {
            basePriority = RESOURCE_PRIORITY;
        } else {
            basePriority = ENV_PRIORITY;
        }
        return basePriority + presetBonus(normalized);
    }

    public void applyPreset(ObservationPreset preset) {
        this.preset.set(preset == null ? ObservationPreset.PEACEFUL : preset);
    }

    public ObservationPreset preset() {
        return this.preset.get();
    }

    public List<String> prioritize(List<String> observations) {
        if (observations == null || observations.isEmpty()) {
            return List.of();
        }
        List<String> values = USE_CONCURRENT_COLLECTIONS ? new CopyOnWriteArrayList<>(observations) : new ArrayList<>(observations);
        List<String> prioritized = IntStream.range(0, values.size())
            .boxed()
            .sorted((left, right) -> {
                int priorityCompare = Integer.compare(getPriority(safeObservation(values.get(right))), getPriority(safeObservation(values.get(left))));
                return priorityCompare != 0 ? priorityCompare : Integer.compare(left, right);
            })
            .map(values::get)
            .filter(value -> !safeObservation(value).isBlank() || !NULL_CHECK_STRICT)
            .toList();
        this.lastPrioritized.clear();
        this.lastPrioritized.addAll(prioritized);
        return prioritized;
    }

    public boolean shouldBroadcast(double distanceFromOwner) {
        return distanceFromOwner >= 0.0D && distanceFromOwner <= BROADCAST_RANGE;
    }

    public String detailLevel(double distanceFromOwner) {
        if (distanceFromOwner <= FULL_DATA_RANGE) {
            return "full";
        }
        if (distanceFromOwner <= BROADCAST_RANGE) {
            return "reduced";
        }
        if (distanceFromOwner <= DATA_REDUCE_RANGE) {
            return "summary";
        }
        return "none";
    }

    public List<String> filterForDistance(List<String> observations, double distanceFromOwner) {
        if (observations == null || observations.isEmpty()) {
            return List.of();
        }
        String detail = detailLevel(distanceFromOwner);
        if ("none".equals(detail)) {
            return List.of();
        }
        List<String> prioritized = prioritize(observations);
        if ("summary".equals(detail)) {
            return prioritized.stream().limit(1).toList();
        }
        if ("reduced".equals(detail)) {
            return prioritized.stream().limit(Math.min(2, prioritized.size())).toList();
        }
        return prioritized;
    }

    public double emptyResultPenalty(List<String> observations) {
        return observations == null || observations.isEmpty() ? EMPTY_RESULT_PENALTY : 1.0D;
    }

    private int presetBonus(String normalized) {
        return switch (this.preset.get()) {
            case COMBAT -> normalized.contains("enemy") || normalized.contains("hostile") || normalized.contains("threat") ? 2 : 0;
            case EXPLORATION -> normalized.contains("resource") || normalized.contains("path") || normalized.contains("structure") ? 2 : 0;
            case BUILDING -> normalized.contains("block") || normalized.contains("environment") || normalized.contains("light") ? 2 : 0;
            case PEACEFUL -> normalized.contains("player") ? 1 : 0;
        };
    }

    public List<String> lastPrioritizedSnapshot() {
        return List.copyOf(this.lastPrioritized);
    }

    public enum ObservationPreset {
        PEACEFUL,
        COMBAT,
        EXPLORATION,
        BUILDING
    }

    private String safeObservation(String value) {
        if (value == null) {
            return NULL_RESULT_LOG ? "" : "";
        }
        return value;
    }
}
