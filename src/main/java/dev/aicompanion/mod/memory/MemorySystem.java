package dev.aicompanion.mod.memory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;

public final class MemorySystem {
    private static final String MEMORIES_KEY = "Memories";
    private static final String POINTS_OF_INTEREST_KEY = "PointsOfInterest";
    private static final String ACTION_OUTCOMES_KEY = "ActionOutcomes";
    private static final String ACTION_COOLDOWNS_KEY = "ActionCooldowns";
    private static final String STRATEGY_VALUES_KEY = "StrategyValues";
    private static final String ACTION_KEY_KEY = "ActionKey";
    private static final String COOLDOWN_UNTIL_KEY = "CooldownUntil";
    private static final int MAX_MEMORIES = 64;
    private static final int MAX_POINTS_OF_INTEREST = 24;
    private final List<MemoryEvent> events = new ArrayList<>();
    private final List<PointOfInterestMemory> pointsOfInterest = new ArrayList<>();
    private final Map<String, ActionOutcomeStats> actionOutcomes = new HashMap<>();
    private final Map<String, Long> actionCooldowns = new HashMap<>();
    private final Map<String, StrategyValueStats> strategyValues = new HashMap<>();

    public void record(MemoryEventType type, String summary, int importance, long gameTime, BlockPos position) {
        this.events.add(new MemoryEvent(type, summary, importance, gameTime, position));
        this.prune();
    }

    public List<MemoryEvent> snapshot() {
        return List.copyOf(this.events);
    }

    public List<PointOfInterestMemory> snapshotPointsOfInterest() {
        return List.copyOf(this.pointsOfInterest);
    }

    public List<PointOfInterestMemory> findPointsOfInterest(String kind) {
        return this.pointsOfInterest.stream()
            .filter(poi -> poi.kind().equals(kind))
            .sorted(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).reversed())
            .toList();
    }

    public Optional<PointOfInterestMemory> findNearestPointOfInterest(String kind, BlockPos origin, double maxDistance) {
        return this.pointsOfInterest.stream()
            .filter(poi -> poi.kind().equals(kind) && poi.position().isWithinDistance(origin, maxDistance))
            .min(Comparator.comparingDouble(poi -> poi.position().getSquaredDistance(origin)));
    }

    public double getAverageSuccessRate(String prefix) {
        return this.actionOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(prefix))
            .map(Map.Entry::getValue)
            .mapToDouble(ActionOutcomeStats::successRate)
            .average()
            .orElse(0.5D);
    }

    public ActionOutcomeStats getActionOutcome(String actionKey) {
        return this.actionOutcomes.getOrDefault(actionKey, ActionOutcomeStats.empty());
    }

    public StrategyValueStats getStrategyValueStats(String strategyKey) {
        return this.strategyValues.getOrDefault(strategyKey, StrategyValueStats.empty());
    }

    public double getStrategyValue(String strategyKey) {
        return getStrategyValueStats(strategyKey).averageScore();
    }

    public List<String> summarizeRecentTradeObservations(int limit) {
        return this.events.stream()
            .filter(event -> event.summary().startsWith("Checked nearby merchant offers: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRankedTradeObservations(int limit) {
        return this.events.stream()
            .filter(event -> event.summary().startsWith("Ranked nearby merchant offers: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentExplorationObservations(int limit) {
        return this.events.stream()
            .filter(event -> event.summary().startsWith("Scouted nearby ")
                || event.summary().startsWith("Finished scouting nearby area")
                || event.summary().startsWith("Scouted a nearby sector around "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentPlannerTelemetry(int limit) {
        return this.events.stream()
            .filter(event -> event.summary().startsWith("Planner selected: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public String summarizePlannerTrend(int limit) {
        Map<String, Integer> counts = new HashMap<>();
        summarizeRecentPlannerTelemetry(limit).forEach(summary -> {
            String key = extractPlannerKey(summary);
            if (!key.isBlank()) {
                counts.merge(key, 1, Integer::sum);
            }
        });
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(3)
            .map(entry -> entry.getKey() + "x" + entry.getValue())
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizePlannerStability(int limit) {
        List<String> keys = summarizeRecentPlannerTelemetry(limit).stream()
            .map(this::extractPlannerKey)
            .filter(key -> !key.isBlank())
            .toList();
        if (keys.isEmpty()) {
            return "";
        }
        String latest = keys.getFirst();
        int streak = 0;
        for (String key : keys) {
            if (!key.equals(latest)) {
                break;
            }
            streak++;
        }
        return "focus=" + latest + ", streak=" + streak + ", switches=" + countPlannerDirectiveSwitches(limit);
    }

    public int countPlannerDirectiveSwitches(int limit) {
        List<String> keys = summarizeRecentPlannerTelemetry(limit).stream()
            .map(this::extractPlannerKey)
            .filter(key -> !key.isBlank())
            .toList();
        if (keys.size() < 2) {
            return 0;
        }
        int switches = 0;
        for (int i = 1; i < keys.size(); i++) {
            if (!keys.get(i - 1).equals(keys.get(i))) {
                switches++;
            }
        }
        return switches;
    }

    public int latestPlannerDirectiveStreak(int limit) {
        List<String> keys = summarizeRecentPlannerTelemetry(limit).stream()
            .map(this::extractPlannerKey)
            .filter(key -> !key.isBlank())
            .toList();
        if (keys.isEmpty()) {
            return 0;
        }
        String latest = keys.getFirst();
        int streak = 0;
        for (String key : keys) {
            if (!key.equals(latest)) {
                break;
            }
            streak++;
        }
        return streak;
    }

    public List<String> summarizeRecentActionFailures(int limit) {
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.ACTION_OUTCOME)
            .filter(event -> event.summary().startsWith("Action failed: ")
                || event.summary().contains("failed")
                || event.summary().contains("could not")
                || event.summary().contains("No reliable nearby container"))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentEvaluations(int limit) {
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.EVALUATION)
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentPlayerFeedback(int limit) {
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.PLAYER_ACTION)
            .filter(event -> event.summary().startsWith("Player feedback: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public List<String> summarizeRecentDialogueFriction(int limit) {
        return this.events.stream()
            .filter(event -> event.type() == MemoryEventType.PLAYER_ACTION)
            .filter(event -> event.summary().startsWith("Dialogue friction: "))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(Math.max(1, limit))
            .map(MemoryEvent::summary)
            .toList();
    }

    public int countRecentActionFailuresContaining(String needle, int limit) {
        if (needle == null || needle.isBlank()) {
            return 0;
        }
        String normalized = needle.toLowerCase();
        return (int) summarizeRecentActionFailures(limit).stream()
            .filter(summary -> summary.toLowerCase().contains(normalized))
            .count();
    }

    public String summarizeExplorationTargetTrend(int limit) {
        Map<String, TrendCounter> counters = new HashMap<>();
        this.actionOutcomes.forEach((key, stats) -> {
            if (key.startsWith("explore_target_") && (key.endsWith("_found") || key.endsWith("_empty"))) {
                String target = key.substring("explore_target_".length(), key.lastIndexOf('_'));
                TrendCounter counter = counters.computeIfAbsent(target, ignored -> new TrendCounter());
                if (key.endsWith("_found")) {
                    counter.successes += stats.successCount();
                    counter.failures += stats.failureCount();
                } else {
                    counter.failures += stats.failureCount();
                    counter.successes += stats.successCount();
                }
            }
        });
        return summarizeCounters(counters, limit);
    }

    public String summarizeGatherResourceTrend(int limit) {
        Map<String, TrendCounter> counters = new HashMap<>();
        this.actionOutcomes.forEach((key, stats) -> {
            if (key.startsWith("gather_") && !key.equals("gather_resource")) {
                String target = key.substring("gather_".length());
                TrendCounter counter = counters.computeIfAbsent(target, ignored -> new TrendCounter());
                counter.successes += stats.successCount();
                counter.failures += stats.failureCount();
            }
        });
        return summarizeCounters(counters, limit);
    }

    public String summarizeFarmingTargetTrend(int limit) {
        Map<String, TrendCounter> counters = new HashMap<>();
        this.actionOutcomes.forEach((key, stats) -> {
            if (key.startsWith("farm_harvest_")) {
                String target = key.substring("farm_harvest_".length());
                TrendCounter counter = counters.computeIfAbsent(target, ignored -> new TrendCounter());
                counter.successes += stats.successCount();
                counter.failures += stats.failureCount();
            } else if (key.startsWith("farm_plant_")) {
                String target = key.substring("farm_plant_".length());
                TrendCounter counter = counters.computeIfAbsent(target, ignored -> new TrendCounter());
                counter.successes += stats.successCount();
                counter.failures += stats.failureCount();
            }
        });
        return summarizeCounters(counters, limit);
    }

    public String summarizeEpisodeOutcomeTrend(int limit) {
        return this.actionOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("episode_"))
            .sorted(Comparator
                .comparingInt((Map.Entry<String, ActionOutcomeStats> entry) ->
                    entry.getValue().successCount() + entry.getValue().failureCount())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey().replace("episode_", "") + "="
                + entry.getValue().successCount() + "S/"
                + entry.getValue().failureCount() + "F")
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizePlayerFeedbackTrend(int limit) {
        return this.actionOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("player_feedback_"))
            .sorted(Comparator
                .comparingInt((Map.Entry<String, ActionOutcomeStats> entry) ->
                    entry.getValue().successCount() + entry.getValue().failureCount())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey().replace("player_feedback_", "") + "="
                + entry.getValue().successCount() + "ok/"
                + entry.getValue().failureCount() + "stop")
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizeDialogueFrictionTrend(int limit) {
        Map<String, Integer> counts = new HashMap<>();
        summarizeRecentDialogueFriction(limit * 2).forEach(summary -> {
            String key = summary.contains("clarification required") ? "clarification" : summary.contains("unsupported request") ? "unsupported" : "other";
            counts.merge(key, 1, Integer::sum);
        });
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "x" + entry.getValue())
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizeStrategyValueTrend(int limit) {
        return this.strategyValues.entrySet().stream()
            .sorted(Comparator
                .comparingInt((Map.Entry<String, StrategyValueStats> entry) -> entry.getValue().sampleCount())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "=" + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue().averageScore()))
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public String summarizeTopStrategyValuesContaining(int limit, boolean positive, String requiredSubstring, String... prefixes) {
        String normalizedRequired = requiredSubstring == null ? "" : requiredSubstring;
        return this.strategyValues.entrySet().stream()
            .filter(entry -> matchesAnyPrefix(entry.getKey(), prefixes))
            .filter(entry -> normalizedRequired.isBlank() || entry.getKey().contains(normalizedRequired))
            .filter(entry -> positive ? entry.getValue().averageScore() > 0.0D : entry.getValue().averageScore() < 0.0D)
            .sorted(Comparator
                .comparingDouble((Map.Entry<String, StrategyValueStats> entry) ->
                    positive ? -entry.getValue().averageScore() : entry.getValue().averageScore())
                .thenComparing((Map.Entry<String, StrategyValueStats> entry) -> entry.getValue().sampleCount(), Comparator.reverseOrder())
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "=" + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue().averageScore()))
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public Map<String, StrategyValueStats> snapshotStrategyValues() {
        return Map.copyOf(this.strategyValues);
    }

    public String summarizeTopStrategyValues(int limit, boolean positive, String... prefixes) {
        return this.strategyValues.entrySet().stream()
            .filter(entry -> matchesAnyPrefix(entry.getKey(), prefixes))
            .filter(entry -> positive ? entry.getValue().averageScore() > 0.0D : entry.getValue().averageScore() < 0.0D)
            .sorted(Comparator
                .comparingDouble((Map.Entry<String, StrategyValueStats> entry) ->
                    positive ? -entry.getValue().averageScore() : entry.getValue().averageScore())
                .thenComparing((Map.Entry<String, StrategyValueStats> entry) -> entry.getValue().sampleCount(), Comparator.reverseOrder())
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "=" + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue().averageScore()))
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    public double getExplorationTargetConfidence(String target) {
        if (target == null || target.isBlank()) {
            return getActionOutcome("explore_area").successRate();
        }
        ActionOutcomeStats found = getActionOutcome("explore_target_" + target + "_found");
        ActionOutcomeStats empty = getActionOutcome("explore_target_" + target + "_empty");
        int hits = found.successCount();
        int misses = empty.failureCount();
        if (hits == 0 && misses == 0) {
            return 0.5D;
        }
        return Math.max(0.0D, Math.min(1.0D, 0.5D + hits * 0.15D - misses * 0.10D));
    }

    public int getExplorationTargetMissCount(String target) {
        if (target == null || target.isBlank()) {
            return getActionOutcome("explore_empty_sector").failureCount();
        }
        return getActionOutcome("explore_target_" + target + "_empty").failureCount();
    }

    public List<String> summarizeHostileOutcomeBiases(int limit) {
        return this.actionOutcomes.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("combat_") && !entry.getKey().equals("combat_support"))
            .sorted(Comparator
                .comparingInt((Map.Entry<String, ActionOutcomeStats> entry) ->
                    entry.getValue().successCount() + entry.getValue().failureCount())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey().replace("combat_", "") + "="
                + entry.getValue().successCount() + "W/"
                + entry.getValue().failureCount() + "L")
            .toList();
    }

    public void setActionCooldown(String actionKey, long untilGameTime) {
        if (actionKey == null || actionKey.isBlank()) {
            return;
        }
        this.actionCooldowns.put(actionKey, untilGameTime);
    }

    public boolean isActionOnCooldown(String actionKey, long gameTime) {
        return getActionCooldownRemaining(actionKey, gameTime) > 0L;
    }

    public long getActionCooldownRemaining(String actionKey, long gameTime) {
        Long until = this.actionCooldowns.get(actionKey);
        if (until == null) {
            return 0L;
        }
        return Math.max(0L, until - gameTime);
    }

    public void rememberPointOfInterest(String kind, String label, BlockPos position, long gameTime) {
        Optional<Integer> existingIndex = findPoiIndex(kind, position);
        if (existingIndex.isPresent()) {
            int index = existingIndex.get();
            this.pointsOfInterest.set(index, this.pointsOfInterest.get(index).refresh(gameTime, label));
            return;
        }

        this.pointsOfInterest.add(new PointOfInterestMemory(kind, label, position.toImmutable(), gameTime, gameTime, 1));
        this.record(MemoryEventType.POINT_OF_INTEREST, "Discovered " + kind + ": " + label, 3, gameTime, position);
        prunePois();
    }

    public void recordActionOutcome(String actionKey, boolean success, long gameTime, BlockPos position, String summary) {
        this.actionOutcomes.put(actionKey, getActionOutcome(actionKey).withOutcome(success, gameTime));
        this.record(
            MemoryEventType.ACTION_OUTCOME,
            summary == null || summary.isBlank() ? (success ? "Action succeeded: " : "Action failed: ") + actionKey : summary,
            success ? 3 : 4,
            gameTime,
            position
        );
    }

    public void recordStrategyValue(String strategyKey, double delta, long gameTime, BlockPos position, String summary) {
        if (strategyKey == null || strategyKey.isBlank()) {
            return;
        }
        this.strategyValues.put(strategyKey, getStrategyValueStats(strategyKey).withDelta(delta, gameTime));
        this.record(
            MemoryEventType.EVALUATION,
            summary == null || summary.isBlank()
                ? "Strategy value updated: key=" + strategyKey + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                : summary,
            delta >= 0.0D ? 2 : 4,
            gameTime,
            position
        );
    }

    public void writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (MemoryEvent event : this.events) {
            list.add(event.toNbt());
        }
        nbt.put(MEMORIES_KEY, list);

        NbtList poiList = new NbtList();
        for (PointOfInterestMemory poi : this.pointsOfInterest) {
            poiList.add(poi.toNbt());
        }
        nbt.put(POINTS_OF_INTEREST_KEY, poiList);

        NbtList outcomeList = new NbtList();
        for (Map.Entry<String, ActionOutcomeStats> entry : this.actionOutcomes.entrySet()) {
            NbtCompound outcome = entry.getValue().toNbt();
            outcome.putString(ACTION_KEY_KEY, entry.getKey());
            outcomeList.add(outcome);
        }
        nbt.put(ACTION_OUTCOMES_KEY, outcomeList);

        NbtList cooldownList = new NbtList();
        for (Map.Entry<String, Long> entry : this.actionCooldowns.entrySet()) {
            NbtCompound cooldown = new NbtCompound();
            cooldown.putString(ACTION_KEY_KEY, entry.getKey());
            cooldown.putLong(COOLDOWN_UNTIL_KEY, entry.getValue());
            cooldownList.add(cooldown);
        }
        nbt.put(ACTION_COOLDOWNS_KEY, cooldownList);

        NbtList strategyValueList = new NbtList();
        for (Map.Entry<String, StrategyValueStats> entry : this.strategyValues.entrySet()) {
            NbtCompound strategyValue = entry.getValue().toNbt();
            strategyValue.putString(ACTION_KEY_KEY, entry.getKey());
            strategyValueList.add(strategyValue);
        }
        nbt.put(STRATEGY_VALUES_KEY, strategyValueList);
    }

    public void readNbt(NbtCompound nbt) {
        this.events.clear();
        this.pointsOfInterest.clear();
        this.actionOutcomes.clear();
        this.actionCooldowns.clear();
        this.strategyValues.clear();
        NbtList list = nbt.getList(MEMORIES_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : list) {
            this.events.add(MemoryEvent.fromNbt((NbtCompound) element));
        }
        NbtList poiList = nbt.getList(POINTS_OF_INTEREST_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : poiList) {
            this.pointsOfInterest.add(PointOfInterestMemory.fromNbt((NbtCompound) element));
        }
        NbtList outcomeList = nbt.getList(ACTION_OUTCOMES_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : outcomeList) {
            NbtCompound compound = (NbtCompound) element;
            this.actionOutcomes.put(compound.getString(ACTION_KEY_KEY), ActionOutcomeStats.fromNbt(compound));
        }
        NbtList cooldownList = nbt.getList(ACTION_COOLDOWNS_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : cooldownList) {
            NbtCompound compound = (NbtCompound) element;
            this.actionCooldowns.put(compound.getString(ACTION_KEY_KEY), compound.getLong(COOLDOWN_UNTIL_KEY));
        }
        NbtList strategyValueList = nbt.getList(STRATEGY_VALUES_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : strategyValueList) {
            NbtCompound compound = (NbtCompound) element;
            this.strategyValues.put(compound.getString(ACTION_KEY_KEY), StrategyValueStats.fromNbt(compound));
        }
        this.prune();
        prunePois();
    }

    private void prune() {
        if (this.events.size() <= MAX_MEMORIES) {
            return;
        }

        this.events.sort(Comparator
            .comparingInt(MemoryEvent::importance)
            .thenComparingLong(MemoryEvent::gameTime));
        while (this.events.size() > MAX_MEMORIES) {
            this.events.removeFirst();
        }
    }

    private Optional<Integer> findPoiIndex(String kind, BlockPos position) {
        for (int i = 0; i < this.pointsOfInterest.size(); i++) {
            PointOfInterestMemory poi = this.pointsOfInterest.get(i);
            if (poi.kind().equals(kind) && poi.position().equals(position)) {
                return Optional.of(i);
            }
        }
        return Optional.empty();
    }

    private void prunePois() {
        if (this.pointsOfInterest.size() <= MAX_POINTS_OF_INTEREST) {
            return;
        }

        this.pointsOfInterest.sort(Comparator
            .comparingInt(this::poiRetentionScore)
            .thenComparingLong(PointOfInterestMemory::lastSeenGameTime));
        while (this.pointsOfInterest.size() > MAX_POINTS_OF_INTEREST) {
            this.pointsOfInterest.removeFirst();
        }
    }

    private int poiRetentionScore(PointOfInterestMemory poi) {
        int kindBias = switch (poi.kind()) {
            case "shelter" -> 8;
            case "container", "workstation", "farm" -> 6;
            case "merchant" -> 5;
            case "hazard_edge", "bad_build_site", "empty_sector" -> 4;
            case "failed_container" -> 3;
            default -> 2;
        };
        return kindBias + poi.sightings();
    }

    private String extractPlannerKey(String summary) {
        String trimmed = summary.replace("Planner selected: ", "");
        return trimmed.split("\\|")[0].trim();
    }

    private boolean matchesAnyPrefix(String key, String... prefixes) {
        if (prefixes == null || prefixes.length == 0) {
            return true;
        }
        for (String prefix : prefixes) {
            if (prefix != null && !prefix.isBlank() && key.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private String summarizeCounters(Map<String, TrendCounter> counters, int limit) {
        return counters.entrySet().stream()
            .filter(entry -> entry.getValue().attempts() > 0)
            .sorted(Comparator
                .comparingInt((Map.Entry<String, TrendCounter> entry) -> entry.getValue().attempts())
                .reversed()
                .thenComparing(Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> entry.getKey() + "=" + entry.getValue().successes + "S/" + entry.getValue().failures + "F")
            .reduce((left, right) -> left + ", " + right)
            .orElse("");
    }

    private static final class TrendCounter {
        private int successes;
        private int failures;

        private int attempts() {
            return this.successes + this.failures;
        }
    }
}
