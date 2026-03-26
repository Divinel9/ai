package dev.aicompanion.mod.memory;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;

public final class PlayerPreferenceModel {
    public static final int MAX_PREFERENCES = 50;
    public static final float PREFERENCE_DECAY_RATE = 0.01F;
    public static final float SUGGESTION_CONFIDENCE_MIN = 0.5F;
    private static final String STORAGE_OWNER_KEY = "StorageOwner";
    private static final String STORAGE_CONTAINER_KEY = "StorageContainer";
    private static final String OBSERVED_COMMANDS_KEY = "ObservedCommands";
    private static final String GATHER_PREFERENCES_KEY = "GatherPreferences";
    private static final String FARM_PREFERENCES_KEY = "FarmPreferences";
    private static final String EXPLORE_PREFERENCES_KEY = "ExplorePreferences";
    private static final String STORAGE_OWNER_CLASS_KEY = "StorageOwnerByClass";
    private static final String STORAGE_CONTAINER_CLASS_KEY = "StorageContainerByClass";
    private static final String WEIGHTED_PREFERENCES_KEY = "WeightedPreferences";

    private int storageOwnerScore;
    private int storageContainerScore;
    private int observedCommands;
    private final Map<String, Integer> gatherPreferences = new LinkedHashMap<>();
    private final Map<String, Integer> farmingPreferences = new LinkedHashMap<>();
    private final Map<String, Integer> explorationPreferences = new LinkedHashMap<>();
    private final Map<String, Integer> storageOwnerByClass = new LinkedHashMap<>();
    private final Map<String, Integer> storageContainerByClass = new LinkedHashMap<>();
    private final Map<String, Map<String, Float>> weightedPreferences = new LinkedHashMap<>();

    public void observeIntent(DialogueIntent intent) {
        if (intent == null) {
            return;
        }
        this.observedCommands++;
        for (String actionId : intent.canonicalActions()) {
            observeAction(actionId, intent.slots(), 2);
        }
        intent.plan().forEach(step -> observeAction(step.action(), step.params(), 2));
    }

    public void recordTaskOutcome(CompanionTask task, boolean success) {
        if (task == null || !isPlayerShapedSource(task.source())) {
            return;
        }
        observeAction(task.actionId(), task.params(), success ? 1 : -1);
    }


    /**
     * Records the outcome of a V2 skill execution for preference learning.
     * Maps skill names to actionIds where possible, and always increments observedCommands.
     */
    public void recordSkillOutcome(String skillName, boolean success) {
        if (skillName == null || skillName.isBlank()) return;
        this.observedCommands++;
        int delta = success ? 1 : -1;
        // Map well-known skill names to preference categories
        String normalized = skillName.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("mine") || normalized.contains("gather") || normalized.contains("pickup")) {
            adjust(this.gatherPreferences, skillName, delta);
        } else if (normalized.contains("plant") || normalized.contains("harvest") || normalized.contains("till") || normalized.contains("farm")) {
            adjust(this.farmingPreferences, skillName, delta);
        } else if (normalized.contains("explore") || normalized.contains("goto") || normalized.contains("scan")) {
            adjust(this.explorationPreferences, skillName, delta);
        } else if (normalized.contains("store") || normalized.contains("give") || normalized.contains("drop")) {
            if (normalized.contains("give")) {
                this.storageOwnerScore = Math.max(0, this.storageOwnerScore + delta);
            } else {
                this.storageContainerScore = Math.max(0, this.storageContainerScore + delta);
            }
        }
        // Weighted preferences for all skills
        weightedPreferences.computeIfAbsent(skillName, k -> new LinkedHashMap<>())
            .merge("_outcome", (float) delta, Float::sum);
    }

    public void recordStorageExperience(String destination, String resourceClass, int weight) {
        if (resourceClass == null || resourceClass.isBlank() || weight == 0) {
            return;
        }
        if ("owner".equals(destination)) {
            adjust(this.storageOwnerByClass, resourceClass, weight);
            if (weight > 0) {
                this.storageOwnerScore = Math.max(0, this.storageOwnerScore + Math.max(1, weight / 2));
            }
            return;
        }
        if ("container".equals(destination)) {
            adjust(this.storageContainerByClass, resourceClass, weight);
            if (weight > 0) {
                this.storageContainerScore = Math.max(0, this.storageContainerScore + Math.max(1, weight / 2));
            }
        }
    }

    public double storageOwnerBiasForClass(String resourceClass) {
        return normalizedPairBias(
            Math.max(0, this.storageOwnerByClass.getOrDefault(resourceClass, 0)),
            Math.max(0, this.storageContainerByClass.getOrDefault(resourceClass, 0))
        );
    }

    public double storageContainerBiasForClass(String resourceClass) {
        return normalizedPairBias(
            Math.max(0, this.storageContainerByClass.getOrDefault(resourceClass, 0)),
            Math.max(0, this.storageOwnerByClass.getOrDefault(resourceClass, 0))
        );
    }

    public double storageOwnerBias() {
        return normalizedPairBias(this.storageOwnerScore, this.storageContainerScore);
    }

    public double storageContainerBias() {
        return normalizedPairBias(this.storageContainerScore, this.storageOwnerScore);
    }

    public Optional<String> preferredGatherTarget() {
        return topPreference(this.gatherPreferences);
    }

    public Optional<String> preferredFarmingTarget() {
        return topPreference(this.farmingPreferences);
    }

    public Optional<String> preferredExplorationTarget() {
        return topPreference(this.explorationPreferences);
    }

    public double gatherBias(String target) {
        return normalizedMapBias(this.gatherPreferences, target);
    }

    public double farmingBias(String target) {
        return normalizedMapBias(this.farmingPreferences, target);
    }

    public double explorationBias(String target) {
        return normalizedMapBias(this.explorationPreferences, target);
    }

    public PlayerPreferenceProfile snapshot() {
        return new PlayerPreferenceProfile(
            storageOwnerBias() >= storageContainerBias() ? "deliver_to_owner" : "store_in_container",
            preferredGatherTarget().orElse(""),
            preferredFarmingTarget().orElse(""),
            preferredExplorationTarget().orElse(""),
            storageOwnerBias(),
            storageContainerBias(),
            this.observedCommands
        );
    }

    public String summarizePreferences() {
        PlayerPreferenceProfile profile = snapshot();
        StringBuilder summary = new StringBuilder();
        if (this.observedCommands > 0) {
            summary.append("storage=").append(profile.storagePreference());
        }
        appendSemanticStorage(summary, "rare_storage", "rare");
        appendSemanticStorage(summary, "bulk_storage", "bulk");
        appendIfPresent(summary, "gather", profile.gatherPreference());
        appendIfPresent(summary, "farm", profile.farmingPreference());
        appendIfPresent(summary, "explore", profile.explorationPreference());
        return summary.toString();
    }

    public List<String> summarizeSemanticPlanningHints() {
        List<String> hints = new ArrayList<>();
        if (this.observedCommands > 0) {
            hints.add("storage_policy.default=" + snapshot().storagePreference());
        }
        appendSemanticPlanningHint(hints, "rare");
        appendSemanticPlanningHint(hints, "bulk");
        appendSemanticPlanningHint(hints, "standard");
        preferredGatherTarget().ifPresent(target -> hints.add("preference.gather=" + target));
        preferredFarmingTarget().ifPresent(target -> hints.add("preference.farm=" + target));
        preferredExplorationTarget().ifPresent(target -> hints.add("preference.explore=" + target));
        return hints;
    }

    public void writeNbt(NbtCompound nbt) {
        nbt.putInt(STORAGE_OWNER_KEY, this.storageOwnerScore);
        nbt.putInt(STORAGE_CONTAINER_KEY, this.storageContainerScore);
        nbt.putInt(OBSERVED_COMMANDS_KEY, this.observedCommands);
        nbt.put(GATHER_PREFERENCES_KEY, writeMap(this.gatherPreferences));
        nbt.put(FARM_PREFERENCES_KEY, writeMap(this.farmingPreferences));
        nbt.put(EXPLORE_PREFERENCES_KEY, writeMap(this.explorationPreferences));
        nbt.put(STORAGE_OWNER_CLASS_KEY, writeMap(this.storageOwnerByClass));
        nbt.put(STORAGE_CONTAINER_CLASS_KEY, writeMap(this.storageContainerByClass));
        nbt.put(WEIGHTED_PREFERENCES_KEY, writeWeightedPreferences());
    }

    public void readNbt(NbtCompound nbt) {
        this.storageOwnerScore = nbt.getInt(STORAGE_OWNER_KEY);
        this.storageContainerScore = nbt.getInt(STORAGE_CONTAINER_KEY);
        this.observedCommands = nbt.getInt(OBSERVED_COMMANDS_KEY);
        readMap(nbt.getCompound(GATHER_PREFERENCES_KEY), this.gatherPreferences);
        readMap(nbt.getCompound(FARM_PREFERENCES_KEY), this.farmingPreferences);
        readMap(nbt.getCompound(EXPLORE_PREFERENCES_KEY), this.explorationPreferences);
        readMap(nbt.getCompound(STORAGE_OWNER_CLASS_KEY), this.storageOwnerByClass);
        readMap(nbt.getCompound(STORAGE_CONTAINER_CLASS_KEY), this.storageContainerByClass);
        readWeightedPreferences(nbt.getCompound(WEIGHTED_PREFERENCES_KEY));
    }

    public void updatePreference(String category, String preference, float score) {
        String normalizedCategory = normalizePreferenceKey(category);
        String normalizedPreference = normalizePreferenceKey(preference);
        if (normalizedCategory.isBlank() || normalizedPreference.isBlank() || score == 0.0F) {
            return;
        }
        Map<String, Float> categoryPreferences = this.weightedPreferences.computeIfAbsent(normalizedCategory, ignored -> new LinkedHashMap<>());
        categoryPreferences.replaceAll((key, value) -> value * (1.0F - PREFERENCE_DECAY_RATE));
        categoryPreferences.merge(normalizedPreference, score, Float::sum);
        trimWeightedPreferences(categoryPreferences);
    }

    public void updatePreference(String category, String item, double score) {
        if (score == 0.0D) {
            return;
        }
        updatePreference(category, item, (float) Math.max(-1.0D, Math.min(1.0D, score)));
    }

    public String suggestAction(List<String> availableActions) {
        if (availableActions == null || availableActions.isEmpty()) {
            return "";
        }
        return availableActions.stream()
            .map(this::normalizePreferenceKey)
            .filter(action -> !action.isBlank())
            .distinct()
            .max(java.util.Comparator
                .comparingDouble(this::actionSuggestionScore)
                .thenComparingInt(String::length)
                .thenComparing(java.util.Comparator.naturalOrder()))
            .filter(action -> actionSuggestionScore(action) >= SUGGESTION_CONFIDENCE_MIN)
            .orElse("");
    }

    private void observeAction(String actionId, JsonObject params, int delta) {
        if (actionId == null || actionId.isBlank() || delta == 0) {
            return;
        }
        switch (actionId) {
            case "DELIVER_ITEMS_TO_PLAYER" -> this.storageOwnerScore = Math.max(0, this.storageOwnerScore + delta);
            case "STORE_ITEMS_IN_CONTAINER" -> this.storageContainerScore = Math.max(0, this.storageContainerScore + delta);
            case "GATHER_RESOURCE" -> adjust(this.gatherPreferences, stringParam(params, "resource_type", "item_target", "target"), delta);
            case "PLANT_CROPS", "HARVEST_RIPE_CROPS", "PREPARE_FARMLAND" ->
                adjust(this.farmingPreferences, stringParam(params, "crop_type", "item_target", "target"), delta);
            case "EXPLORE_AREA", "LEAD_WAY" -> adjust(this.explorationPreferences, stringParam(params, "search_target", "resource_type", "target"), delta);
            default -> {
            }
        }
    }

    private boolean isPlayerShapedSource(String source) {
        return source != null && (source.startsWith("dialogue") || source.startsWith("player"));
    }

    private void adjust(Map<String, Integer> scores, String target, int delta) {
        if (target == null || target.isBlank() || delta == 0) {
            return;
        }
        scores.merge(target, delta, Integer::sum);
        if (scores.getOrDefault(target, 0) <= 0) {
            scores.remove(target);
        }
    }

    private Optional<String> topPreference(Map<String, Integer> scores) {
        return scores.entrySet().stream()
            .filter(entry -> entry.getValue() > 0)
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey);
    }

    private double normalizedPairBias(int favored, int other) {
        int total = favored + other;
        if (total <= 0) {
            return 0.5D;
        }
        return Math.max(0.0D, Math.min(1.0D, (double) favored / total));
    }

    private double normalizedMapBias(Map<String, Integer> scores, String target) {
        if (target == null || target.isBlank()) {
            return 0.5D;
        }
        int total = scores.values().stream().mapToInt(Integer::intValue).sum();
        if (total <= 0) {
            return 0.5D;
        }
        return Math.max(0.0D, Math.min(1.0D, (double) Math.max(0, scores.getOrDefault(target, 0)) / total));
    }

    private NbtCompound writeMap(Map<String, Integer> scores) {
        NbtCompound nbt = new NbtCompound();
        scores.forEach(nbt::putInt);
        return nbt;
    }

    private void readMap(NbtCompound nbt, Map<String, Integer> target) {
        target.clear();
        for (String key : nbt.getKeys()) {
            int value = nbt.getInt(key);
            if (value > 0) {
                target.put(key, value);
            }
        }
    }

    private NbtCompound writeWeightedPreferences() {
        NbtCompound root = new NbtCompound();
        this.weightedPreferences.forEach((category, preferences) -> {
            NbtCompound categoryNbt = new NbtCompound();
            preferences.forEach(categoryNbt::putFloat);
            root.put(category, categoryNbt);
        });
        return root;
    }

    private void readWeightedPreferences(NbtCompound nbt) {
        this.weightedPreferences.clear();
        for (String category : nbt.getKeys()) {
            NbtCompound categoryNbt = nbt.getCompound(category);
            Map<String, Float> preferences = new LinkedHashMap<>();
            for (String preference : categoryNbt.getKeys()) {
                preferences.put(preference, categoryNbt.getFloat(preference));
            }
            trimWeightedPreferences(preferences);
            if (!preferences.isEmpty()) {
                this.weightedPreferences.put(category, preferences);
            }
        }
    }

    private void trimWeightedPreferences(Map<String, Float> preferences) {
        preferences.entrySet().removeIf(entry -> Math.abs(entry.getValue()) < PREFERENCE_DECAY_RATE);
        while (preferences.size() > MAX_PREFERENCES) {
            String lowest = preferences.entrySet().stream()
                .min(java.util.Comparator.comparingDouble(entry -> Math.abs(entry.getValue())))
                .map(Map.Entry::getKey)
                .orElse("");
            if (lowest.isBlank()) {
                break;
            }
            preferences.remove(lowest);
        }
    }

    private double actionSuggestionScore(String action) {
        double weightedScore = this.weightedPreferences.values().stream()
            .flatMap(preferences -> preferences.entrySet().stream())
            .filter(entry -> entry.getKey().contains(action) || action.contains(entry.getKey()))
            .mapToDouble(Map.Entry::getValue)
            .sum();
        double semanticScore = switch (action) {
            case "gather", "gather_resource" -> 0.5D + gatherBias(preferredGatherTarget().orElse(""));
            case "farm", "harvest_ripe_crops", "plant_crops" -> 0.5D + farmingBias(preferredFarmingTarget().orElse(""));
            case "explore", "explore_area" -> 0.5D + explorationBias(preferredExplorationTarget().orElse(""));
            case "deliver", "deliver_items_to_player" -> storageOwnerBias();
            case "store", "store_items_in_container" -> storageContainerBias();
            default -> 0.0D;
        };
        return weightedScore + semanticScore;
    }

    private String normalizePreferenceKey(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toLowerCase(java.util.Locale.ROOT)
            .replace("minecraft:", "")
            .replaceAll("[^a-z0-9_]+", "_")
            .replaceAll("_+", "_")
            .replaceAll("^_|_$", "");
    }

    private String stringParam(JsonObject params, String... keys) {
        if (params == null) {
            return "";
        }
        for (String key : keys) {
            if (params.has(key) && !params.get(key).isJsonNull()) {
                return params.get(key).getAsString();
            }
        }
        return "";
    }


    private void appendSemanticStorage(StringBuilder summary, String prefix, String resourceClass) {
        int owner = Math.max(0, this.storageOwnerByClass.getOrDefault(resourceClass, 0));
        int container = Math.max(0, this.storageContainerByClass.getOrDefault(resourceClass, 0));
        if (owner <= 0 && container <= 0) {
            return;
        }
        if (!summary.isEmpty()) {
            summary.append(", ");
        }
        summary.append(prefix).append('=').append(owner >= container ? "deliver_to_owner" : "store_in_container");
    }

    private void appendSemanticPlanningHint(List<String> hints, String resourceClass) {
        int owner = Math.max(0, this.storageOwnerByClass.getOrDefault(resourceClass, 0));
        int container = Math.max(0, this.storageContainerByClass.getOrDefault(resourceClass, 0));
        if (owner <= 0 && container <= 0) {
            return;
        }
        hints.add("storage_policy." + resourceClass + "=" + (owner >= container ? "deliver_to_owner" : "store_in_container"));
    }

    private void appendIfPresent(StringBuilder summary, String prefix, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        if (!summary.isEmpty()) {
            summary.append(", ");
        }
        summary.append(prefix).append('=').append(value);
    }
}
