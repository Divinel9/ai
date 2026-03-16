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
    private static final String STORAGE_OWNER_KEY = "StorageOwner";
    private static final String STORAGE_CONTAINER_KEY = "StorageContainer";
    private static final String OBSERVED_COMMANDS_KEY = "ObservedCommands";
    private static final String GATHER_PREFERENCES_KEY = "GatherPreferences";
    private static final String FARM_PREFERENCES_KEY = "FarmPreferences";
    private static final String EXPLORE_PREFERENCES_KEY = "ExplorePreferences";
    private static final String STORAGE_OWNER_CLASS_KEY = "StorageOwnerByClass";
    private static final String STORAGE_CONTAINER_CLASS_KEY = "StorageContainerByClass";

    private int storageOwnerScore;
    private int storageContainerScore;
    private int observedCommands;
    private final Map<String, Integer> gatherPreferences = new LinkedHashMap<>();
    private final Map<String, Integer> farmingPreferences = new LinkedHashMap<>();
    private final Map<String, Integer> explorationPreferences = new LinkedHashMap<>();
    private final Map<String, Integer> storageOwnerByClass = new LinkedHashMap<>();
    private final Map<String, Integer> storageContainerByClass = new LinkedHashMap<>();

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
