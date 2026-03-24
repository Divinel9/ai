package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.nbt.NbtCompound;

public final class PlayerFeedbackLearning {
    public static final float POSITIVE_FEEDBACK_BOOST = 0.2F;
    public static final float NEGATIVE_FEEDBACK_PENALTY = 0.3F;
    public static final float ADJUSTMENT_MAX = 0.5F;
    public static final float ADJUSTMENT_MIN = -0.5F;
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9_]+");
    private static final String ADJUSTMENTS_KEY = "Adjustments";
    private final Map<String, Float> actionAdjustments = new LinkedHashMap<>();

    public PlayerFeedbackLearning() {
    }

    public static String feedbackKeyFor(CompanionTask task) {
        if (task == null) {
            return "";
        }
        String target = deriveTarget(task);
        return feedbackKeyForAction(task.actionId(), target);
    }

    public static String feedbackKeyFor(DialogueIntent intent) {
        if (intent == null) {
            return "";
        }
        String actionId = primaryAction(intent);
        if (actionId.isBlank()) {
            return "";
        }
        String target = deriveTarget(intent);
        return feedbackKeyForAction(actionId, target);
    }

    public static String feedbackKeyForAction(String actionId, String target) {
        String normalizedTarget = normalize(target);
        return switch (actionId) {
            case "EXPLORE_AREA", "LEAD_WAY" -> normalizedTarget.isBlank() ? "explore_area" : "explore_" + normalizedTarget;
            case "GATHER_RESOURCE" -> normalizedTarget.isBlank() ? "gather_resource" : "gather_" + normalizedTarget;
            case "PLANT_CROPS", "HARVEST_RIPE_CROPS", "PREPARE_FARMLAND" -> normalizedTarget.isBlank() ? "farm_action" : "farm_" + normalizedTarget;
            case "DELIVER_ITEMS_TO_PLAYER" -> "inventory_deliver_to_owner";
            case "STORE_ITEMS_IN_CONTAINER" -> "inventory_store_in_container";
            default -> normalize(actionId.toLowerCase(Locale.ROOT));
        };
    }

    private static String primaryAction(DialogueIntent intent) {
        if (intent == null) {
            return "";
        }
        return intent.canonicalActions().stream()
            .filter(action -> action != null && !action.isBlank() && !"CHAT".equals(action))
            .findFirst()
            .or(() -> intent.plan().stream()
                .map(step -> step.action())
                .filter(action -> action != null && !action.isBlank() && !"CHAT".equals(action))
                .findFirst())
            .or(() -> intent.directive().map(Enum::name))
            .orElse("");
    }

    private static String deriveTarget(CompanionTask task) {
        if (task.params().has("resource_type")) {
            return task.params().get("resource_type").getAsString();
        }
        if (task.params().has("search_target")) {
            return task.params().get("search_target").getAsString();
        }
        if (task.params().has("crop_type")) {
            return task.params().get("crop_type").getAsString();
        }
        if (task.params().has("item_target")) {
            return task.params().get("item_target").getAsString();
        }
        if (task.params().has("target")) {
            return task.params().get("target").getAsString();
        }
        return "";
    }

    private static String deriveTarget(DialogueIntent intent) {
        if (intent.slots().has("resource_type")) {
            return intent.slots().get("resource_type").getAsString();
        }
        if (intent.slots().has("search_target")) {
            return intent.slots().get("search_target").getAsString();
        }
        if (intent.slots().has("crop_type")) {
            return intent.slots().get("crop_type").getAsString();
        }
        if (intent.slots().has("item_target")) {
            return intent.slots().get("item_target").getAsString();
        }
        if (intent.slots().has("target")) {
            return intent.slots().get("target").getAsString();
        }
        if (intent.gatherTarget().isPresent()) {
            return intent.gatherTarget().get();
        }
        if (intent.buildTarget().isPresent()) {
            return intent.buildTarget().get();
        }
        if (intent.terrainTarget().isPresent()) {
            return intent.terrainTarget().get();
        }
        return "";
    }

    private static String normalize(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        normalized = NON_ALPHANUMERIC.matcher(normalized).replaceAll("_");
        return normalized.replaceAll("_+", "_").replaceAll("^_|_$", "");
    }

    public void recordFeedback(String actionType, boolean positive, long tick) {
        String normalized = normalize(actionType);
        if (normalized.isBlank()) {
            return;
        }
        float delta = positive ? POSITIVE_FEEDBACK_BOOST : -NEGATIVE_FEEDBACK_PENALTY;
        float updated = Math.max(ADJUSTMENT_MIN, Math.min(ADJUSTMENT_MAX, this.actionAdjustments.getOrDefault(normalized, 0.0F) + delta));
        this.actionAdjustments.put(normalized, updated);
    }

    public float getActionAdjustment(String actionType) {
        String normalized = normalize(actionType);
        if (normalized.isBlank()) {
            return 0.0F;
        }
        return this.actionAdjustments.getOrDefault(normalized, 0.0F);
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtCompound adjustments = new NbtCompound();
        this.actionAdjustments.forEach(adjustments::putFloat);
        nbt.put(ADJUSTMENTS_KEY, adjustments);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.actionAdjustments.clear();
        NbtCompound adjustments = nbt.getCompound(ADJUSTMENTS_KEY);
        for (String key : adjustments.getKeys()) {
            this.actionAdjustments.put(key, adjustments.getFloat(key));
        }
    }
}
