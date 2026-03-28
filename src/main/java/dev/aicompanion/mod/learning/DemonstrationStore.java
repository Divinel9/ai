package dev.aicompanion.mod.learning;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class DemonstrationStore {
    private static final String SAMPLES_KEY = "Samples";
    private static final int MAX_SAMPLES = 48;
    private final List<DemonstrationSample> samples = new ArrayList<>();

    public void record(DemonstrationSample sample) {
        if (sample != null) {
            this.samples.add(sample);
            prune();
        }
    }

    public List<DemonstrationSample> snapshot() {
        return List.copyOf(this.samples);
    }

    public List<String> summarizeTopPatterns(int limit) {
        Map<String, Long> counts = this.samples.stream()
            .filter(DemonstrationSample::success)
            .collect(Collectors.groupingBy(sample -> sample.actionId() + ":" + sample.target(), Collectors.counting()));
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "x" + entry.getValue())
            .toList();
    }

    public List<String> summarizeRelevantPatterns(String actionHint, String targetHint, String inventoryHint, double dangerScore, int limit) {
        return this.samples.stream()
            .filter(DemonstrationSample::success)
            .map(sample -> new RankedPattern(formatRelevantPattern(sample), scoreSample(sample, actionHint, targetHint, inventoryHint, dangerScore)))
            .filter(pattern -> pattern.score() > 0.0D)
            .sorted(Comparator
                .comparingDouble(RankedPattern::score)
                .reversed()
                .thenComparing(RankedPattern::summary))
            .limit(Math.max(1, limit))
            .map(RankedPattern::summary)
            .toList();
    }

    public Optional<String> preferredTargetFor(String actionId) {
        return this.samples.stream()
            .filter(sample -> sample.success() && sample.actionId().equals(actionId) && !sample.target().isBlank())
            .collect(Collectors.groupingBy(DemonstrationSample::target, Collectors.counting()))
            .entrySet().stream()
            .max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey);
    }

    public void writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (DemonstrationSample sample : this.samples) {
            list.add(sample.toNbt());
        }
        nbt.put(SAMPLES_KEY, list);
    }

    public void readNbt(NbtCompound nbt) {
        this.samples.clear();
        NbtList list = nbt.getList(SAMPLES_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : list) {
            if (!(element instanceof NbtCompound compound)) {
                continue;
            }
            this.samples.add(DemonstrationSample.fromNbt(compound));
        }
        prune();
    }

    private void prune() {
        if (this.samples.size() <= MAX_SAMPLES) {
            return;
        }
        this.samples.sort(Comparator.comparingLong(DemonstrationSample::gameTime));
        while (this.samples.size() > MAX_SAMPLES) {
            this.samples.removeFirst();
        }
    }

    private String formatRelevantPattern(DemonstrationSample sample) {
        String target = sample.target().isBlank() ? "-" : sample.target();
        return "Relevant demonstration: " + sample.actionId() + ":" + target;
    }

    private double scoreSample(DemonstrationSample sample, String actionHint, String targetHint, String inventoryHint, double dangerScore) {
        String actionFamily = normalizeActionFamily(sample.actionId());
        String normalizedTarget = normalize(sample.target());
        String normalizedTargetHint = normalize(targetHint);
        String normalizedInventory = normalize(inventoryHint);
        String flattenedParams = flattenParams(sample);
        double score = 0.0D;
        if (!normalize(actionHint).isBlank() && actionFamily.equals(normalize(actionHint))) {
            score += 4.0D;
        }
        if (!normalizedTargetHint.isBlank() && (normalizedTarget.contains(normalizedTargetHint) || flattenedParams.contains(normalizedTargetHint))) {
            score += 3.0D;
        }
        if (!normalizedInventory.isBlank() && (normalizedTarget.contains(normalizedInventory) || flattenedParams.contains(normalizedInventory))) {
            score += 1.5D;
        }
        if (dangerScore >= 0.6D && "COMBAT_SUPPORT".equals(sample.actionId())) {
            score += 2.0D;
        }
        if (dangerScore <= 0.3D && ("GATHER_RESOURCE".equals(sample.actionId()) || "STORE_ITEMS_IN_CONTAINER".equals(sample.actionId()))) {
            score += 0.5D;
        }
        score += Math.min(1.0D, sample.gameTime() / 100000.0D);
        return score;
    }

    private String flattenParams(DemonstrationSample sample) {
        return normalize(sample.params().toString());
    }

    private String normalizeActionFamily(String actionId) {
        return switch (actionId == null ? "" : actionId) {
            case "GATHER_RESOURCE", "HARVEST_RIPE_CROPS", "PLANT_CROPS" -> "gather";
            case "EXPLORE_AREA", "LEAD_WAY" -> "explore";
            case "DELIVER_ITEMS_TO_PLAYER", "STORE_ITEMS_IN_CONTAINER", "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER", "DROP_ITEMS", "SORT_INVENTORY" -> "inventory";
            case "COMBAT_SUPPORT" -> "combat";
            case "BUILD_STRUCTURE", "DIG_TERRAIN" -> "world";
            default -> normalize(actionId);
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
    }

    private record RankedPattern(String summary, double score) {
    }
}
