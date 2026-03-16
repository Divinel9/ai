package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.Locale;
import java.util.regex.Pattern;

public final class PlayerFeedbackLearning {
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9_]+");

    private PlayerFeedbackLearning() {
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
}
