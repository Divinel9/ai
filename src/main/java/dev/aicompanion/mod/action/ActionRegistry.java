package dev.aicompanion.mod.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.ai.RecoveryTargeting;
import dev.aicompanion.mod.combat.CombatTargeting;
import dev.aicompanion.mod.dialogue.ActionClusterBinding;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.dialogue.DialoguePlanStep;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class ActionRegistry {
    private static final long PLAYER_COMMAND_HOLD_TICKS = 240L;
    private static final double DEICTIC_TERRAIN_RAYCAST_RANGE = 6.0D;
    private static final Pattern SQUARE_AREA_PATTERN = Pattern.compile("(\\d{1,2})\\s*[xX×]\\s*(\\d{1,2})");
    private static final Pattern DIG_COUNT_DIGIT_PATTERN = Pattern.compile("(\\d{1,2})\\s*(?:\\uAC1C|\\uAC1C\\uB9CC|\\uBE14\\uB85D|\\uBE14\\uB85D\\uB9CC|blocks?|ores?|times?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DIG_COUNT_WORD_PATTERN = Pattern.compile("(?:(\\bone|two|three|four|five|six|seven|eight|nine|ten\\b)|(\\uD55C|\\uD558\\uB098|\\uB450|\\uB458|\\uC138|\\uC14B|\\uB124|\\uB137|\\uB2E4\\uC12F|\\uC5EC\\uC12F|\\uC77C\\uACF1|\\uC5EC\\uB35F|\\uC544\\uD649|\\uC5F4))\\s*(?:\\uAC1C|\\uAC1C\\uB9CC|\\uBE14\\uB85D|\\uBE14\\uB85D\\uB9CC|blocks?|ores?|times?)", Pattern.CASE_INSENSITIVE);
    private final Map<String, RegisteredAction> actions = new HashMap<>();

    public ActionRegistry() {
        register("FOLLOW_PLAYER", this::applyFollow);
        register("GUARD_AREA", this::applyGuardArea);
        register("PATROL_AREA", this::applyPatrolArea);
        register("LEAD_WAY", this::applyLeadWay);
        register("WAIT", this::applyWait);
        register("OBSERVE_WORLD", this::applyObserve);
        register("EXPLORE_AREA", this::applyExplore);
        register("RECOVER_TO_SAFETY", this::applyRecoverToSafety);
        register("COMBAT_SUPPORT", this::applyCombat);
        register("GATHER_RESOURCE", this::applyGather);
        register("DELIVER_ITEMS_TO_PLAYER", this::applyDeliverToPlayer);
        register("TAKE_ITEMS_FROM_PLAYER", this::applyTakeFromPlayer);
        register("STORE_ITEMS_IN_CONTAINER", this::applyStoreItems);
        register("RETRIEVE_ITEMS_FROM_CONTAINER", this::applyRetrieveItems);
        register("EQUIP_ITEM", this::applyEquipItem);
        register("DROP_ITEMS", this::applyDropItems);
        register("SORT_INVENTORY", this::applySortInventory);
        register("CRAFT_RECIPE", this::applyCraftRecipe);
        register("SMELT_ITEMS", this::applySmeltItems);
        register("PREPARE_FARMLAND", this::applyPrepareFarmland);
        register("PLANT_CROPS", this::applyPlantCrops);
        register("HARVEST_RIPE_CROPS", this::applyHarvestCrops);
        register("FEED_ANIMALS", this::applyFeedAnimals);
        register("BREED_ANIMALS", this::applyBreedAnimals);
        register("SHEAR_SHEEP", this::applyShearSheep);
        register("MILK_COW", this::applyMilkCow);
        register("OPEN_VILLAGER_TRADE", this::applyOpenTrade);
        register("TOGGLE_BLOCK", this::applyToggleBlock);
        register("RING_BELL", this::applyRingBell);
        register("PLAY_JUKEBOX", this::applyPlayJukebox);
        register("BUILD_STRUCTURE", this::applyBuild);
        register("DIG_TERRAIN", this::applyDig);
    }

    public boolean supports(String actionId) {
        return this.actions.containsKey(actionId);
    }

    public List<CompanionTask> compilePlan(DialogueIntent intent, long gameTime, String source) {
        List<CompanionTask> tasks = new ArrayList<>();
        for (DialoguePlanStep step : intent.plan()) {
            if (supports(step.action())) {
                ActionClusterBinding clusterBinding = matchingClusterBinding(intent, step);
                JsonObject params = merge(intent.slots(), step.params());
                params.addProperty("planner_step_index", step.step());
                params.addProperty("planner_step_arg_signature", buildPlannerStepArgSignature(step.action(), params));
                if (!step.memoryCitations().isEmpty()) {
                    JsonArray citations = new JsonArray();
                    step.memoryCitations().forEach(citations::add);
                    params.add("planner_step_memory_citations", citations);
                }
                addCitationArray(params, "planner_step_cluster_citations", step.clusterCitations());
                addRationale(params, "planner_step_selected_cluster_citation", selectedClusterCitation(step.selectedClusterCitation(), clusterBinding == null ? "" : clusterBinding.clusterCitation()));
                addRationale(params, "planner_step_cluster_evidence_citation", selectedClusterCitation(step.clusterEvidenceCitation(), clusterBinding == null ? "" : clusterBinding.clusterEvidenceCitation()));
                addRationale(params, "planner_step_cluster_evidence_motif_citation", step.clusterEvidenceMotifCitation());
                addRationale(params, "planner_step_cluster_role_history_citation", selectedClusterCitation(step.clusterRoleHistoryCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleHistoryCitation()));
                addRationale(params, "planner_step_cluster_role_history_family_citation", selectedClusterCitation(step.clusterRoleHistoryFamilyCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleHistoryFamilyCitation()));
                addRationale(params, "planner_step_cluster_role_history_family_group_citation", selectedClusterCitation(step.clusterRoleHistoryFamilyGroupCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleHistoryFamilyGroupCitation()));
                addRationale(params, "planner_step_cluster_role_history_family_group_competition_citation", selectedClusterCitation(step.clusterRoleHistoryFamilyGroupCompetitionCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleHistoryFamilyGroupCompetitionCitation()));
                addRationale(params, "planner_step_cluster_role_history_family_group_trend_citation", selectedClusterCitation(step.clusterRoleHistoryFamilyGroupTrendCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleHistoryFamilyGroupTrendCitation()));
                addRationale(params, "planner_step_cluster_role_reasoning_summary_citation", selectedClusterCitation(step.clusterRoleReasoningSummaryCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleReasoningSummaryCitation()));
                addRationale(params, "planner_step_cluster_role_reasoning_summary_family_citation", selectedClusterCitation(step.clusterRoleReasoningSummaryFamilyCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleReasoningSummaryFamilyCitation()));
                addRationale(params, "planner_step_cluster_role_reasoning_summary_family_group_citation", selectedClusterCitation(step.clusterRoleReasoningSummaryFamilyGroupCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleReasoningSummaryFamilyGroupCitation()));
                addRationale(params, "planner_step_cluster_role_reasoning_summary_family_trend_citation", selectedClusterCitation(step.clusterRoleReasoningSummaryFamilyTrendCitation(), clusterBinding == null ? "" : clusterBinding.clusterRoleReasoningSummaryFamilyTrendCitation()));
                addCitationArray(params, "planner_step_target_memory_citations", step.targetMemoryCitations());
                addCitationArray(params, "planner_step_target_cluster_citations", step.targetClusterCitations());
                addRationale(params, "planner_step_selected_target_cluster_citation", selectedClusterCitation(step.selectedTargetClusterCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterCitation()));
                addRationale(params, "planner_step_target_cluster_evidence_citation", selectedClusterCitation(step.targetClusterEvidenceCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterEvidenceCitation()));
                addRationale(params, "planner_step_target_cluster_evidence_motif_citation", step.targetClusterEvidenceMotifCitation());
                addRationale(params, "planner_step_target_cluster_role_history_citation", selectedClusterCitation(step.targetClusterRoleHistoryCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleHistoryCitation()));
                addRationale(params, "planner_step_target_cluster_role_history_family_citation", selectedClusterCitation(step.targetClusterRoleHistoryFamilyCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleHistoryFamilyCitation()));
                addRationale(params, "planner_step_target_cluster_role_history_family_group_citation", selectedClusterCitation(step.targetClusterRoleHistoryFamilyGroupCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleHistoryFamilyGroupCitation()));
                addRationale(params, "planner_step_target_cluster_role_history_family_group_competition_citation", selectedClusterCitation(step.targetClusterRoleHistoryFamilyGroupCompetitionCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleHistoryFamilyGroupCompetitionCitation()));
                addRationale(params, "planner_step_target_cluster_role_history_family_group_trend_citation", selectedClusterCitation(step.targetClusterRoleHistoryFamilyGroupTrendCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleHistoryFamilyGroupTrendCitation()));
                addRationale(params, "planner_step_target_cluster_role_reasoning_summary_citation", selectedClusterCitation(step.targetClusterRoleReasoningSummaryCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleReasoningSummaryCitation()));
                addRationale(params, "planner_step_target_cluster_role_reasoning_summary_family_citation", selectedClusterCitation(step.targetClusterRoleReasoningSummaryFamilyCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleReasoningSummaryFamilyCitation()));
                addRationale(params, "planner_step_target_cluster_role_reasoning_summary_family_group_citation", selectedClusterCitation(step.targetClusterRoleReasoningSummaryFamilyGroupCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleReasoningSummaryFamilyGroupCitation()));
                addRationale(params, "planner_step_target_cluster_role_reasoning_summary_family_trend_citation", selectedClusterCitation(step.targetClusterRoleReasoningSummaryFamilyTrendCitation(), clusterBinding == null ? "" : clusterBinding.targetClusterRoleReasoningSummaryFamilyTrendCitation()));
                addCitationArray(params, "planner_step_method_memory_citations", step.methodMemoryCitations());
                addCitationArray(params, "planner_step_method_cluster_citations", step.methodClusterCitations());
                addRationale(params, "planner_step_selected_method_cluster_citation", selectedClusterCitation(step.selectedMethodClusterCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterCitation()));
                addRationale(params, "planner_step_method_cluster_evidence_citation", selectedClusterCitation(step.methodClusterEvidenceCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterEvidenceCitation()));
                addRationale(params, "planner_step_method_cluster_evidence_motif_citation", step.methodClusterEvidenceMotifCitation());
                addRationale(params, "planner_step_method_cluster_role_history_citation", selectedClusterCitation(step.methodClusterRoleHistoryCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleHistoryCitation()));
                addRationale(params, "planner_step_method_cluster_role_history_family_citation", selectedClusterCitation(step.methodClusterRoleHistoryFamilyCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleHistoryFamilyCitation()));
                addRationale(params, "planner_step_method_cluster_role_history_family_group_citation", selectedClusterCitation(step.methodClusterRoleHistoryFamilyGroupCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleHistoryFamilyGroupCitation()));
                addRationale(params, "planner_step_method_cluster_role_history_family_group_competition_citation", selectedClusterCitation(step.methodClusterRoleHistoryFamilyGroupCompetitionCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleHistoryFamilyGroupCompetitionCitation()));
                addRationale(params, "planner_step_method_cluster_role_history_family_group_trend_citation", selectedClusterCitation(step.methodClusterRoleHistoryFamilyGroupTrendCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleHistoryFamilyGroupTrendCitation()));
                addRationale(params, "planner_step_method_cluster_role_reasoning_summary_citation", selectedClusterCitation(step.methodClusterRoleReasoningSummaryCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleReasoningSummaryCitation()));
                addRationale(params, "planner_step_method_cluster_role_reasoning_summary_family_citation", selectedClusterCitation(step.methodClusterRoleReasoningSummaryFamilyCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleReasoningSummaryFamilyCitation()));
                addRationale(params, "planner_step_method_cluster_role_reasoning_summary_family_group_citation", selectedClusterCitation(step.methodClusterRoleReasoningSummaryFamilyGroupCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleReasoningSummaryFamilyGroupCitation()));
                addRationale(params, "planner_step_method_cluster_role_reasoning_summary_family_trend_citation", selectedClusterCitation(step.methodClusterRoleReasoningSummaryFamilyTrendCitation(), clusterBinding == null ? "" : clusterBinding.methodClusterRoleReasoningSummaryFamilyTrendCitation()));
                addCitationArray(params, "planner_step_stop_memory_citations", step.stopConditionMemoryCitations());
                addCitationArray(params, "planner_step_stop_cluster_citations", step.stopConditionClusterCitations());
                addRationale(params, "planner_step_selected_stop_cluster_citation", selectedClusterCitation(step.selectedStopConditionClusterCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterCitation()));
                addRationale(params, "planner_step_stop_cluster_evidence_citation", selectedClusterCitation(step.stopConditionClusterEvidenceCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterEvidenceCitation()));
                addRationale(params, "planner_step_stop_cluster_evidence_motif_citation", step.stopConditionClusterEvidenceMotifCitation());
                addRationale(params, "planner_step_stop_cluster_role_history_citation", selectedClusterCitation(step.stopConditionClusterRoleHistoryCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleHistoryCitation()));
                addRationale(params, "planner_step_stop_cluster_role_history_family_citation", selectedClusterCitation(step.stopConditionClusterRoleHistoryFamilyCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleHistoryFamilyCitation()));
                addRationale(params, "planner_step_stop_cluster_role_history_family_group_citation", selectedClusterCitation(step.stopConditionClusterRoleHistoryFamilyGroupCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleHistoryFamilyGroupCitation()));
                addRationale(params, "planner_step_stop_cluster_role_history_family_group_competition_citation", selectedClusterCitation(step.stopConditionClusterRoleHistoryFamilyGroupCompetitionCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleHistoryFamilyGroupCompetitionCitation()));
                addRationale(params, "planner_step_stop_cluster_role_history_family_group_trend_citation", selectedClusterCitation(step.stopConditionClusterRoleHistoryFamilyGroupTrendCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleHistoryFamilyGroupTrendCitation()));
                addRationale(params, "planner_step_stop_cluster_role_reasoning_summary_citation", selectedClusterCitation(step.stopConditionClusterRoleReasoningSummaryCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleReasoningSummaryCitation()));
                addRationale(params, "planner_step_stop_cluster_role_reasoning_summary_family_citation", selectedClusterCitation(step.stopConditionClusterRoleReasoningSummaryFamilyCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleReasoningSummaryFamilyCitation()));
                addRationale(params, "planner_step_stop_cluster_role_reasoning_summary_family_group_citation", selectedClusterCitation(step.stopConditionClusterRoleReasoningSummaryFamilyGroupCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleReasoningSummaryFamilyGroupCitation()));
                addRationale(params, "planner_step_stop_cluster_role_reasoning_summary_family_trend_citation", selectedClusterCitation(step.stopConditionClusterRoleReasoningSummaryFamilyTrendCitation(), clusterBinding == null ? "" : clusterBinding.stopClusterRoleReasoningSummaryFamilyTrendCitation()));
                addRationale(params, "planner_step_target_rationale", step.targetSelectionRationale());
                addRationale(params, "planner_step_method_rationale", step.methodSelectionRationale());
                addRationale(params, "planner_step_stop_rationale", step.stopConditionRationale());
                if ("DIG_TERRAIN".equals(step.action()) && !intent.originalMessage().isBlank()) {
                    params.addProperty("original_message", intent.originalMessage());
                }
                tasks.add(new CompanionTask(
                    step.action(),
                    intent.intentFamily().orElse(intent.type().name()),
                    source,
                    params,
                    gameTime,
                    intent.rationale()
                ));
            }
        }
        if (tasks.isEmpty()) {
            for (String action : intent.canonicalActions()) {
                if (supports(action)) {
                    JsonObject params = intent.slots() == null ? new JsonObject() : intent.slots().deepCopy();
                    params.addProperty("planner_step_index", 1);
                    params.addProperty("planner_step_arg_signature", buildPlannerStepArgSignature(action, params));
                    if ("DIG_TERRAIN".equals(action) && !intent.originalMessage().isBlank()) {
                        params.addProperty("original_message", intent.originalMessage());
                    }
                    tasks.add(new CompanionTask(
                        action,
                        intent.intentFamily().orElse(intent.type().name()),
                        source,
                        params,
                        gameTime,
                        intent.rationale()
                    ));
                    break;
                }
            }
        }
        return List.copyOf(tasks);
    }

    private static String buildPlannerStepArgSignature(String actionId, JsonObject params) {
        java.util.List<String> entries = new java.util.ArrayList<>();
        for (String key : java.util.List.of("target", "resource_type", "crop_type", "search_target", "item_target", "container_type", "equipment_slot")) {
            if (params.has(key) && !params.get(key).isJsonNull()) {
                entries.add(key + "=" + params.get(key).getAsString());
            }
        }
        String signature = (actionId == null ? "chat" : actionId.toLowerCase(java.util.Locale.ROOT))
            + (entries.isEmpty() ? "" : ":" + String.join("|", entries));
        return signature.length() > 80 ? signature.substring(0, 80) : signature;
    }

    private static void addCitationArray(JsonObject params, String key, List<String> citations) {
        if (citations == null || citations.isEmpty()) {
            return;
        }
        JsonArray array = new JsonArray();
        citations.forEach(array::add);
        params.add(key, array);
    }

    private static void addRationale(JsonObject params, String key, String rationale) {
        if (rationale == null || rationale.isBlank()) {
            return;
        }
        params.addProperty(key, rationale);
    }

    private static String selectedClusterCitation(String stepValue, String bindingValue) {
        return stepValue != null && !stepValue.isBlank() ? stepValue : (bindingValue == null ? "" : bindingValue);
    }

    private static ActionClusterBinding matchingClusterBinding(DialogueIntent intent, DialoguePlanStep step) {
        if (intent == null || step == null || intent.actionClusterBindings().isEmpty()) {
            return null;
        }
        return intent.actionClusterBindings().stream()
            .filter(binding -> binding != null)
            .filter(binding -> binding.step() == step.step())
            .filter(binding -> binding.action().isBlank() || binding.action().equals(step.action()))
            .findFirst()
            .or(() -> intent.actionClusterBindings().stream()
                .filter(binding -> binding != null)
                .filter(binding -> binding.action().equals(step.action()))
                .findFirst())
            .orElse(null);
    }

    public boolean replaceQueueFromIntent(CompanionEntity companion, DialogueIntent intent, String source) {
        List<CompanionTask> tasks = compilePlan(intent, companion.getWorld().getTime(), source);
        if (tasks.isEmpty()) {
            return false;
        }
        CompanionTaskQueue queue = companion.getTaskQueue();
        queue.replaceWith(tasks, companion.getWorld().getTime(), "replanned");
        queue.markHeadActive(companion.getWorld().getTime());
        if (isPlayerIssuedSource(source)) {
            companion.getBehaviorSettings().markRecentPlayerCommand(companion.getWorld().getTime(), PLAYER_COMMAND_HOLD_TICKS);
        }
        syncFromQueue(companion);
        return true;
    }

    public boolean replaceQueueWithSingleAction(
        CompanionEntity companion,
        String actionId,
        String goal,
        String source,
        JsonObject params,
        String reason
    ) {
        if (!supports(actionId)) {
            return false;
        }
        CompanionTask task = new CompanionTask(
            actionId,
            goal == null ? "" : goal,
            source == null ? "" : source,
            params,
            companion.getWorld().getTime(),
            reason
        );
        CompanionTaskQueue queue = companion.getTaskQueue();
        queue.replaceWith(List.of(task), companion.getWorld().getTime(), "replanned");
        queue.markHeadActive(companion.getWorld().getTime());
        syncFromQueue(companion);
        return true;
    }

    public boolean syncFromQueue(CompanionEntity companion) {
        return companion.getTaskQueue().peek()
            .flatMap(task -> Optional.ofNullable(this.actions.get(task.actionId())).map(action -> {
                companion.getBehaviorSettings().beginRuntimeTask(task.id(), task.actionId());
                action.applier().apply(companion, task.params());
                return true;
            }))
            .orElse(false);
    }

    private void register(String actionId, TaskApplier applier) {
        this.actions.put(actionId, new RegisteredAction(actionId, applier));
    }

    private JsonObject merge(JsonObject slots, JsonObject params) {
        JsonObject merged = slots == null ? new JsonObject() : slots.deepCopy();
        if (params != null) {
            for (Map.Entry<String, JsonElement> entry : params.entrySet()) {
                merged.add(entry.getKey(), entry.getValue());
            }
        }
        return merged;
    }

    private void applyFollow(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setRequestedFollowDistanceOverride(readFollowDistanceOverride(params));
    }

    private void applyGuardArea(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.GUARD_AREA);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.GUARD_AREA);
        companion.getBehaviorSettings().setRequestedGuardAnchor(companion.getBlockPos());
        companion.getBehaviorSettings().setRequestedGuardRadius(readGuardRadius(params));
        companion.getBehaviorSettings().setRequestedGuardLocation(stringParam(params, "location", "anchor_label", "target"));
    }

    private void applyPatrolArea(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.PATROL_AREA);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.PATROL_AREA);
        companion.getBehaviorSettings().setRequestedGuardAnchor(companion.getBlockPos());
        companion.getBehaviorSettings().setRequestedGuardRadius(readGuardRadius(params));
        companion.getBehaviorSettings().setRequestedGuardLocation(stringParam(params, "location", "anchor_label", "target"));
    }

    private void applyLeadWay(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.EXPLORE_AREA);
        companion.getBehaviorSettings().setRequestedLeadMode(true);
        companion.getBehaviorSettings().setRequestedExplorationTarget(withLearnedFallback(
            companion,
            "LEAD_WAY",
            stringParam(params, "location", "goal", "search_target", "target")
        ));
    }

    private void applyWait(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.WAIT);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.WAIT);
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
    }

    private void applyObserve(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.OBSERVE_WORLD);
    }

    private void applyExplore(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.EXPLORE_AREA);
        companion.getBehaviorSettings().setRequestedExplorationTarget(withLearnedFallback(
            companion,
            "EXPLORE_AREA",
            stringParam(params, "search_target", "resource_type", "target")
        ));
    }

    private void applyRecoverToSafety(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.SURVIVAL_RECOVER);
        companion.getBehaviorSettings().setRequestedRecoveryMode(RecoveryTargeting.normalizeRequestedMode(
            stringParam(params, "recovery_mode", "target_scope", "target")
        ));
        companion.setTarget(null);
        companion.getNavigation().stop();
    }

    private void applyCombat(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        String target = stringParam(params, "entity_target", "entity_filter", "target");
        companion.getBehaviorSettings().setRequestedCombatTarget(CombatTargeting.normalizeRequestedTarget(target.isBlank() ? "hostile" : target));
        companion.getBehaviorSettings().setRequestedCombatNearbyOnly(
            booleanParam(params, "nearby_only") || "nearby".equals(stringParam(params, "target_scope"))
        );
    }

    private void applyGather(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        String requestedTarget = withLearnedFallback(
            companion,
            "GATHER_RESOURCE",
            stringParam(params, "resource_type", "item_target", "target")
        );
        String originalMessage = stringParam(params, "original_message", "utterance_context");
        int requestedAmount = intParam(params, "item_count");
        String digTask = inferDigTaskFromGatherTarget(requestedTarget);
        if (!digTask.isBlank()) {
            companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.DIG_TERRAIN);
            int resolvedRequestedAmount = resolveRequestedDigAmount(requestedAmount, originalMessage);
            String resolvedDigTask = resolveDigTask(
                digTask,
                resolvedRequestedAmount,
                originalMessage
            );
            companion.getBehaviorSettings().setRequestedTerrainTask(resolvedDigTask);
            companion.getBehaviorSettings().setRequestedTerrainAnchor(resolveTerrainAnchor(companion, params, resolvedDigTask));
            companion.getBehaviorSettings().setRequestedResourceAmount(resolvedRequestedAmount);
            return;
        }
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.GATHER_RESOURCE);
        companion.getBehaviorSettings().setRequestedResource(requestedTarget);
        companion.getBehaviorSettings().setRequestedResourceAmount(requestedAmount);
    }

    private void applyDeliverToPlayer(CompanionEntity companion, JsonObject params) {
        applyInventoryAction(companion, "deliver_to_player", params);
    }

    private void applyTakeFromPlayer(CompanionEntity companion, JsonObject params) {
        applyInventoryAction(companion, "take_from_player", params);
    }

    private void applyStoreItems(CompanionEntity companion, JsonObject params) {
        applyInventoryAction(companion, "store_in_container", params);
        companion.getBehaviorSettings().setRequestedInventoryContainerType(stringParam(params, "container_type"));
    }

    private void applyRetrieveItems(CompanionEntity companion, JsonObject params) {
        applyInventoryAction(companion, "retrieve_from_container", params);
        companion.getBehaviorSettings().setRequestedInventoryContainerType(stringParam(params, "container_type"));
    }

    private void applyEquipItem(CompanionEntity companion, JsonObject params) {
        applyInventoryAction(companion, "equip_item", params);
    }

    private void applyDropItems(CompanionEntity companion, JsonObject params) {
        applyInventoryAction(companion, "drop_items", params);
    }

    private void applySortInventory(CompanionEntity companion, JsonObject params) {
        applyInventoryAction(companion, "sort_inventory", params);
    }

    private void applyCraftRecipe(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.CRAFTING_ASSIST);
        companion.getBehaviorSettings().setRequestedCraftAction("craft_recipe");
        companion.getBehaviorSettings().setRequestedCraftTarget(withLearnedFallback(
            companion,
            "CRAFT_RECIPE",
            stringParam(params, "item_target", "recipe", "target")
        ));
    }

    private void applySmeltItems(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.CRAFTING_ASSIST);
        companion.getBehaviorSettings().setRequestedCraftAction("smelt_or_cook");
        companion.getBehaviorSettings().setRequestedCraftTarget(withLearnedFallback(
            companion,
            "SMELT_ITEMS",
            stringParam(params, "item_target", "target")
        ));
    }

    private void applyPrepareFarmland(CompanionEntity companion, JsonObject params) {
        applyFarmingAction(companion, "prepare_farmland", params);
    }

    private void applyPlantCrops(CompanionEntity companion, JsonObject params) {
        applyFarmingAction(companion, "plant_crops", params);
    }

    private void applyHarvestCrops(CompanionEntity companion, JsonObject params) {
        applyFarmingAction(companion, "harvest_ripe", params);
        companion.getBehaviorSettings().setRequestedFarmingReplant(booleanParam(params, "replant_after_harvest"));
    }

    private void applyFeedAnimals(CompanionEntity companion, JsonObject params) {
        applyAnimalAction(companion, "feed_animals", params);
    }

    private void applyBreedAnimals(CompanionEntity companion, JsonObject params) {
        applyAnimalAction(companion, "breed_animals", params);
    }

    private void applyShearSheep(CompanionEntity companion, JsonObject params) {
        applyAnimalAction(companion, "shear_sheep", params);
    }

    private void applyMilkCow(CompanionEntity companion, JsonObject params) {
        applyAnimalAction(companion, "milk_cow", params);
    }

    private void applyOpenTrade(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.TRADE_ASSIST);
        companion.getBehaviorSettings().setRequestedTradeAction("open_trade");
        companion.getBehaviorSettings().setRequestedTradeTarget(stringParam(params, "entity_target", "villager_filter", "target"));
    }

    private void applyToggleBlock(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.UTILITY_ASSIST);
        companion.getBehaviorSettings().setRequestedUtilityAction("toggle_block");
        companion.getBehaviorSettings().setRequestedUtilityTarget(stringParam(params, "block_target", "target"));
    }

    private void applyRingBell(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.UTILITY_ASSIST);
        companion.getBehaviorSettings().setRequestedUtilityAction("ring_bell");
        String target = stringParam(params, "block_target", "target");
        companion.getBehaviorSettings().setRequestedUtilityTarget(target.isBlank() ? "bell" : target);
    }

    private void applyPlayJukebox(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.UTILITY_ASSIST);
        companion.getBehaviorSettings().setRequestedUtilityAction("play_jukebox");
        companion.getBehaviorSettings().setRequestedUtilityTarget(stringParam(params, "item_target", "music_target", "target"));
    }

    private void applyBuild(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.BUILD_STRUCTURE);
        companion.getBehaviorSettings().setRequestedBuild(stringParam(params, "structure_type", "target"));
    }

    private void applyDig(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        String originalMessage = stringParam(params, "original_message", "utterance_context");
        int requestedAmount = resolveRequestedDigAmount(intParam(params, "item_count"), originalMessage);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.DIG_TERRAIN);
        String resolvedDigTask = resolveDigTask(
            stringParam(params, "terrain_task", "terrain_target", "block_target", "target"),
            requestedAmount,
            originalMessage
        );
        companion.getBehaviorSettings().setRequestedTerrainTask(resolvedDigTask);
        companion.getBehaviorSettings().setRequestedTerrainAnchor(resolveTerrainAnchor(companion, params, resolvedDigTask));
        companion.getBehaviorSettings().setRequestedResourceAmount(requestedAmount);
    }

    public static String resolveDigTask(String explicitTask, int requestedAmount) {
        return resolveDigTask(explicitTask, requestedAmount, "");
    }

    public static String resolveDigTask(String explicitTask, int requestedAmount, String originalMessage) {
        if (explicitTask != null && !explicitTask.isBlank()) {
            return explicitTask;
        }
        if (requestedAmount >= 9) {
            int side = (int) Math.round(Math.sqrt(requestedAmount));
            if (side >= 3 && side % 2 == 1 && side * side == requestedAmount) {
                return "dig " + side + "x" + side + " area";
            }
            return "dig area near player";
        }
        Optional<Integer> inferredCount = inferSquareAreaCount(originalMessage);
        if (inferredCount.isPresent()) {
            int side = (int) Math.round(Math.sqrt(inferredCount.get()));
            return "dig " + side + "x" + side + " area";
        }
        return "dig near player";
    }

    static int resolveRequestedDigAmount(int explicitRequestedAmount, String originalMessage) {
        if (explicitRequestedAmount > 0) {
            return explicitRequestedAmount;
        }
        return inferRequestedDigAmount(originalMessage).orElse(0);
    }

    static Optional<BlockPos> parseTerrainAnchorPos(String serializedPos) {
        if (serializedPos == null || serializedPos.isBlank()) {
            return Optional.empty();
        }
        String[] parts = serializedPos.trim().split("\\s*,\\s*");
        if (parts.length != 3) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BlockPos(
                Integer.parseInt(parts[0]),
                Integer.parseInt(parts[1]),
                Integer.parseInt(parts[2])
            ));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    static boolean shouldUseDeicticTerrainAnchor(String originalMessage, String targetDescriptor, String resolvedTerrainTask) {
        if (containsDeicticTerrainCue(targetDescriptor) || containsDeicticTerrainCue(originalMessage)) {
            return true;
        }
        if (resolvedTerrainTask == null || resolvedTerrainTask.isBlank()) {
            return false;
        }
        String normalizedTask = resolvedTerrainTask.toLowerCase(java.util.Locale.ROOT);
        if (!(normalizedTask.contains("dig near player") || normalizedTask.contains("flatten near player"))) {
            return false;
        }
        return containsDeicticTerrainCue(originalMessage);
    }

    static BlockPos forwardTerrainAnchorForTest(BlockPos origin, Direction facing, int distance) {
        if (origin == null || facing == null) {
            return null;
        }
        return origin.offset(facing, Math.max(1, distance)).toImmutable();
    }

    private static Optional<Integer> inferSquareAreaCount(String originalMessage) {
        if (originalMessage == null || originalMessage.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = SQUARE_AREA_PATTERN.matcher(originalMessage);
        while (matcher.find()) {
            int width = Integer.parseInt(matcher.group(1));
            int depth = Integer.parseInt(matcher.group(2));
            if (width == depth && width >= 3 && width <= 15 && width % 2 == 1) {
                return Optional.of(width * depth);
            }
        }
        return Optional.empty();
    }

    private static Optional<Integer> inferRequestedDigAmount(String originalMessage) {
        Optional<Integer> inferredAreaCount = inferSquareAreaCount(originalMessage);
        if (inferredAreaCount.isPresent()) {
            return inferredAreaCount;
        }
        if (originalMessage == null || originalMessage.isBlank()) {
            return Optional.empty();
        }
        Matcher digitMatcher = DIG_COUNT_DIGIT_PATTERN.matcher(originalMessage);
        if (digitMatcher.find()) {
            return Optional.of(Integer.parseInt(digitMatcher.group(1)));
        }
        Matcher wordMatcher = DIG_COUNT_WORD_PATTERN.matcher(originalMessage.toLowerCase(java.util.Locale.ROOT));
        if (wordMatcher.find()) {
            String englishWord = wordMatcher.group(1);
            if (englishWord != null && !englishWord.isBlank()) {
                return Optional.of(countValueForWord(englishWord));
            }
            String koreanWord = wordMatcher.group(2);
            if (koreanWord != null && !koreanWord.isBlank()) {
                return Optional.of(countValueForWord(koreanWord));
            }
        }
        return Optional.empty();
    }

    private static int countValueForWord(String word) {
        if (word == null || word.isBlank()) {
            return 0;
        }
        return switch (word.toLowerCase(java.util.Locale.ROOT)) {
            case "one", "\uD55C", "\uD558\uB098" -> 1;
            case "two", "\uB450", "\uB458" -> 2;
            case "three", "\uC138", "\uC14B" -> 3;
            case "four", "\uB124", "\uB137" -> 4;
            case "five", "\uB2E4\uC12F" -> 5;
            case "six", "\uC5EC\uC12F" -> 6;
            case "seven", "\uC77C\uACF1" -> 7;
            case "eight", "\uC5EC\uB35F" -> 8;
            case "nine", "\uC544\uD649" -> 9;
            case "ten", "\uC5F4" -> 10;
            default -> 0;
        };
    }

    public static String inferDigTaskFromGatherTarget(String requestedTarget) {
        if (requestedTarget == null || requestedTarget.isBlank()) {
            return "";
        }
        String normalized = requestedTarget.toLowerCase(java.util.Locale.ROOT).trim();
        if (containsAny(normalized, "chiseled deepslate", "\uC870\uAC01\uB41C \uC2EC\uCE35\uC554")) {
            return "dig chiseled deepslate near player";
        }
        if (containsAny(normalized, "polished deepslate", "\uB9E4\uB044\uB7EC\uC6B4 \uC2EC\uCE35\uC554")) {
            return "dig polished deepslate near player";
        }
        if (containsAny(normalized, "cracked deepslate tiles", "\uAE08 \uAC04 \uC2EC\uCE35\uC554 \uD0C0\uC77C")) {
            return "dig cracked deepslate tiles near player";
        }
        if (containsAny(normalized, "cracked deepslate bricks", "\uAE08 \uAC04 \uC2EC\uCE35\uC554 \uBCBD\uB3CC")) {
            return "dig cracked deepslate bricks near player";
        }
        if (containsAny(normalized, "deepslate bricks", "\uC2EC\uCE35\uC554 \uBCBD\uB3CC")) {
            return "dig deepslate bricks near player";
        }
        if (containsAny(normalized, "deepslate tiles", "\uC2EC\uCE35\uC554 \uD0C0\uC77C")) {
            return "dig deepslate tiles near player";
        }
        if (normalized.contains("cobbled deepslate") || normalized.contains("\uC2EC\uCE35 \uC870\uC57D\uB3CC")
            || normalized.contains("\uC2EC\uCE35\uC870\uC57D\uB3CC")
            || normalized.contains("deepslate") || normalized.contains("\uC2EC\uCE35\uC554")) {
            return "dig deepslate near player";
        }
        if (containsAny(normalized, "coal block", "\uC11D\uD0C4 \uBE14\uB85D")) {
            return "dig coal block near player";
        }
        if (containsAny(normalized, "redstone block", "\uB808\uB4DC\uC2A4\uD1A4 \uBE14\uB85D")) {
            return "dig redstone block near player";
        }
        if (containsAny(normalized, "raw gold block", "\uC870\uAE08 \uBE14\uB85D")) {
            return "dig raw gold block near player";
        }
        if (containsAny(normalized, "raw copper block", "\uC870\uAD6C\uB9AC \uBE14\uB85D")) {
            return "dig raw copper block near player";
        }
        if (containsAny(normalized, "raw iron block", "\uC870\uCCA0 \uBE14\uB85D")) {
            return "dig raw iron block near player";
        }
        if (containsAny(normalized, "gold block", "\uAE08 \uBE14\uB85D")) {
            return "dig gold block near player";
        }
        if (containsAny(normalized, "copper block", "\uAD6C\uB9AC \uBE14\uB85D")) {
            return "dig copper block near player";
        }
        if (containsAny(normalized, "iron block", "\uCCA0 \uBE14\uB85D")) {
            return "dig iron block near player";
        }
        if (containsAny(normalized, "lapis block", "lapis lazuli block", "\uCCAD\uAE08\uC11D \uBE14\uB85D")) {
            return "dig lapis block near player";
        }
        if (containsAny(normalized, "emerald block", "\uC5D0\uBA54\uB784\uB4DC \uBE14\uB85D")) {
            return "dig emerald block near player";
        }
        if (containsAny(normalized, "diamond block", "\uB2E4\uC774\uC544\uBAAC\uB4DC \uBE14\uB85D")) {
            return "dig diamond block near player";
        }
        if (containsAny(normalized, "brick block", "\uBCBD\uB3CC \uBE14\uB85D")) {
            return "dig brick block near player";
        }
        if (containsAny(normalized, "blackstone", "black stone", "\uD751\uC554\uC11D", "\uBE14\uB799\uC2A4\uD1A4")) {
            return "dig blackstone near player";
        }
        if (containsAny(normalized, "end stone", "endstone", "\uC5D4\uB4DC\uC2A4\uD1A4")) {
            return "dig end stone near player";
        }
        if (containsAny(normalized, "dark prismarine", "\uC5B4\uB450\uC6B4 \uD504\uB9AC\uC988\uBA38\uB9B0")) {
            return "dig dark prismarine near player";
        }
        if (containsAny(normalized, "prismarine bricks", "\uD504\uB9AC\uC988\uBA38\uB9B0 \uBCBD\uB3CC")) {
            return "dig prismarine bricks near player";
        }
        if (containsAny(normalized, "glowstone", "\uBC1C\uAD11\uC11D")) {
            return "dig glowstone near player";
        }
        if (containsAny(normalized, "tuff bricks", "\uC751\uD68C\uC554 \uBCBD\uB3CC")) {
            return "dig tuff bricks near player";
        }
        if (containsAny(normalized, "tuff tiles", "\uC751\uD68C\uC554 \uD0C0\uC77C")) {
            return "dig tuff tiles near player";
        }
        if (containsAny(normalized, "dripstone block", "\uC810\uC801\uC11D \uBE14\uB85D")) {
            return "dig dripstone block near player";
        }
        if (containsAny(normalized, "mossy stone bricks", "\uC774\uB07C \uB080 \uC11D\uC7AC \uBCBD\uB3CC")) {
            return "dig mossy stone bricks near player";
        }
        if (containsAny(normalized, "chiseled stone bricks", "\uC870\uAC01\uB41C \uC11D\uC7AC \uBCBD\uB3CC")) {
            return "dig chiseled stone bricks near player";
        }
        if (containsAny(normalized, "cracked stone bricks", "\uAE08 \uAC04 \uC11D\uC7AC \uBCBD\uB3CC")) {
            return "dig cracked stone bricks near player";
        }
        if (containsAny(normalized, "stone bricks", "\uC11D\uC7AC \uBCBD\uB3CC")) {
            return "dig stone bricks near player";
        }
        if (containsAny(normalized, "chiseled deepslate", "\uC870\uAC01\uB41C \uC2EC\uCE35\uC554")) {
            return "dig chiseled deepslate near player";
        }
        if (containsAny(normalized, "polished deepslate", "\uB9E4\uB044\uB7EC\uC6B4 \uC2EC\uCE35\uC554")) {
            return "dig polished deepslate near player";
        }
        if (containsAny(normalized, "deepslate bricks", "\uC2EC\uCE35\uC554 \uBCBD\uB3CC")) {
            return "dig deepslate bricks near player";
        }
        if (containsAny(normalized, "deepslate tiles", "\uC2EC\uCE35\uC554 \uD0C0\uC77C")) {
            return "dig deepslate tiles near player";
        }
        if (containsAny(normalized, "cracked deepslate tiles", "\uAE08 \uAC04 \uC2EC\uCE35\uC554 \uD0C0\uC77C")) {
            return "dig cracked deepslate tiles near player";
        }
        if (containsAny(normalized, "cracked deepslate bricks", "\uAE08 \uAC04 \uC2EC\uCE35\uC554 \uBCBD\uB3CC")) {
            return "dig cracked deepslate bricks near player";
        }
        if (containsAny(normalized, "quartz block", "\uC11D\uC601 \uBE14\uB85D")) {
            return "dig quartz block near player";
        }
        if (containsAny(normalized, "packed mud", "\uB2E8\uB2E8\uD55C \uC9C4\uD759")) {
            return "dig packed mud near player";
        }
        if (containsAny(normalized, "iron", "철")) {
            return "mine iron ore near player";
        }
        if (containsAny(normalized, "copper", "구리")) {
            return "mine copper ore near player";
        }
        if (containsAny(normalized, "gold", "금")) {
            return "mine gold ore near player";
        }
        if (containsAny(normalized, "coal", "석탄")) {
            return "mine coal ore near player";
        }
        if (containsAny(normalized, "redstone", "레드스톤")) {
            return "mine redstone ore near player";
        }
        if (containsAny(normalized, "diamond", "다이아")) {
            return "mine diamond ore near player";
        }
        if (containsAny(normalized, "emerald", "에메랄드")) {
            return "mine emerald ore near player";
        }
        if (containsAny(normalized, "lapis", "청금석", "라피스")) {
            return "mine lapis ore near player";
        }
        if (containsAny(normalized, "quartz", "석영")) {
            return "mine nether quartz ore near player";
        }
        if (containsAny(normalized, "stone", "cobble", "rock", "deepslate", "돌", "조약돌", "심층암")) {
            return "mine stone near player";
        }
        if (containsAny(normalized, "gravel", "자갈")) {
            return "mine gravel near player";
        }
        if (containsAny(normalized, "mud", "진흙")) {
            return "dig mud near player";
        }
        if (containsAny(normalized, "soul soil", "영혼 흙")) {
            return "dig soul soil near player";
        }
        if (containsAny(normalized, "soul sand", "영혼 모래")) {
            return "dig soul sand near player";
        }
        if (containsAny(normalized, "sand", "모래")) {
            return "dig sand near player";
        }
        if (containsAny(normalized, "dirt", "grass", "흙", "잔디")) {
            return "dig dirt near player";
        }
        if (containsAny(normalized, "netherrack", "nether rack", "\uB124\uB354\uB799", "\uC9C0\uC625\uB3CC")) {
            return "dig netherrack near player";
        }
        if (containsAny(normalized, "basalt", "\uD604\uBB34\uC554")) {
            return "dig basalt near player";
        }
        if (containsAny(normalized, "magma block", "magma", "\uB9C8\uADF8\uB9C8", "\uB9C8\uADF8\uB9C8 \uBE14\uB85D")) {
            return "dig magma block near player";
        }
        if (containsAny(normalized, "end stone", "endstone", "\uC5D4\uB4DC\uC2A4\uD1A4")) {
            return "dig end stone near player";
        }
        if (containsAny(normalized, "dark prismarine", "\uC5B4\uB450\uC6B4 \uD504\uB9AC\uC988\uBA38\uB9B0")) {
            return "dig dark prismarine near player";
        }
        if (containsAny(normalized, "prismarine bricks", "\uD504\uB9AC\uC988\uBA38\uB9B0 \uBCBD\uB3CC")) {
            return "dig prismarine bricks near player";
        }
        if (containsAny(normalized, "prismarine", "\uD504\uB9AC\uC988\uBA38\uB9B0")) {
            return "dig prismarine near player";
        }
        if (containsAny(normalized, "calcite", "\uBC29\uD574\uC11D")) {
            return "dig calcite near player";
        }
        if (containsAny(normalized, "tuff bricks", "\uC751\uD68C\uC554 \uBCBD\uB3CC")) {
            return "dig tuff bricks near player";
        }
        if (containsAny(normalized, "tuff tiles", "\uC751\uD68C\uC554 \uD0C0\uC77C")) {
            return "dig tuff tiles near player";
        }
        if (containsAny(normalized, "tuff", "\uC751\uD68C\uC554")) {
            return "dig tuff near player";
        }
        if (containsAny(normalized, "dripstone block", "dripstone", "\uC810\uC801\uC11D", "\uC810\uC801\uC11D \uBE14\uB85D")) {
            return "dig dripstone block near player";
        }
        if (containsAny(normalized, "andesite", "\uC548\uC0B0\uC554")) {
            return "dig andesite near player";
        }
        if (containsAny(normalized, "diorite", "\uC12C\uB85D\uC554")) {
            return "dig diorite near player";
        }
        if (containsAny(normalized, "granite", "\uD654\uAC15\uC554")) {
            return "dig granite near player";
        }
        if (containsAny(normalized, "bone block", "bone", "\uBF08 \uBE14\uB85D")) {
            return "dig bone block near player";
        }
        if (containsAny(normalized, "target block", "\uD45C\uC801 \uBE14\uB85D")) {
            return "dig target block near player";
        }
        if (containsAny(normalized, "honeycomb block", "\uBC8C\uC9D1 \uBE14\uB85D")) {
            return "dig honeycomb block near player";
        }
        if (containsAny(normalized, "nether wart block", "\uB124\uB354 \uC640\uD2B8 \uBE14\uB85D", "\uB124\uB354\uC640\uD2B8 \uBE14\uB85D")) {
            return "dig nether wart block near player";
        }
        if (containsAny(normalized, "warped wart block", "\uB4A4\uD2C0\uB9B0 \uC640\uD2B8 \uBE14\uB85D", "\uB4A4\uD2C0\uB9B0\uC640\uD2B8 \uBE14\uB85D")) {
            return "dig warped wart block near player";
        }
        if (containsAny(normalized, "shroomlight", "\uC26C\uB8F8\uB77C\uC774\uD2B8")) {
            return "dig shroomlight near player";
        }
        if (containsAny(normalized, "glowstone", "\uBC1C\uAD11\uC11D")) {
            return "dig glowstone near player";
        }
        if (containsAny(normalized, "sea lantern", "\uBC14\uB2E4 \uB79C\uD134")) {
            return "dig sea lantern near player";
        }
        if (containsAny(normalized, "wet sponge", "\uC816\uC740 \uC2A4\uD3F0\uC9C0")) {
            return "dig wet sponge near player";
        }
        if (containsAny(normalized, "sponge", "\uC2A4\uD3F0\uC9C0")) {
            return "dig sponge near player";
        }
        if (containsAny(normalized, "carved pumpkin", "\uC870\uAC01\uB41C \uD638\uBC15")) {
            return "dig carved pumpkin near player";
        }
        if (containsAny(normalized, "jack o'lantern", "jack o lantern", "\uC7AD\uC624\uB79C\uD134")) {
            return "dig jack o lantern near player";
        }
        if (containsAny(normalized, "pumpkin", "\uD638\uBC15")) {
            return "dig pumpkin near player";
        }
        if (containsAny(normalized, "cactus", "\uC120\uC778\uC7A5")) {
            return "dig cactus near player";
        }
        if (containsAny(normalized, "crafting table", "\uC791\uC5C5\uB300")) {
            return "dig crafting table near player";
        }
        if (containsAny(normalized, "slime block", "\uC2AC\uB77C\uC784 \uBE14\uB85D")) {
            return "dig slime block near player";
        }
        if (containsAny(normalized, "honey block", "\uAFC0 \uBE14\uB85D")) {
            return "dig honey block near player";
        }
        if (containsAny(normalized, "brick block", "\uBCBD\uB3CC \uBE14\uB85D")) {
            return "dig brick block near player";
        }
        if (containsAny(normalized, "coal block", "\uC11D\uD0C4 \uBE14\uB85D")) {
            return "dig coal block near player";
        }
        if (containsAny(normalized, "redstone block", "\uB808\uB4DC\uC2A4\uD1A4 \uBE14\uB85D")) {
            return "dig redstone block near player";
        }
        if (containsAny(normalized, "gold block", "\uAE08 \uBE14\uB85D")) {
            return "dig gold block near player";
        }
        if (containsAny(normalized, "mossy stone bricks", "\uC774\uB07C \uB080 \uC11D\uC7AC \uBCBD\uB3CC")) {
            return "dig mossy stone bricks near player";
        }
        if (containsAny(normalized, "chiseled stone bricks", "\uC870\uAC01\uB41C \uC11D\uC7AC \uBCBD\uB3CC")) {
            return "dig chiseled stone bricks near player";
        }
        if (containsAny(normalized, "chiseled deepslate", "\uC870\uAC01\uB41C \uC2EC\uCE35\uC554")) {
            return "dig chiseled deepslate near player";
        }
        if (containsAny(normalized, "deepslate bricks", "\uC2EC\uCE35\uC554 \uBCBD\uB3CC")) {
            return "dig deepslate bricks near player";
        }
        if (containsAny(normalized, "polished deepslate", "\uB9E4\uB044\uB7EC\uC6B4 \uC2EC\uCE35\uC554")) {
            return "dig polished deepslate near player";
        }
        if (containsAny(normalized, "deepslate tiles", "\uC2EC\uCE35\uC554 \uD0C0\uC77C")) {
            return "dig deepslate tiles near player";
        }
        if (containsAny(normalized, "cracked deepslate tiles", "\uAE08 \uAC04 \uC2EC\uCE35\uC554 \uD0C0\uC77C")) {
            return "dig cracked deepslate tiles near player";
        }
        if (containsAny(normalized, "cracked deepslate bricks", "\uAE08 \uAC04 \uC2EC\uCE35\uC554 \uBCBD\uB3CC")) {
            return "dig cracked deepslate bricks near player";
        }
        if (containsAny(normalized, "cracked stone bricks", "\uAE08 \uAC04 \uC11D\uC7AC \uBCBD\uB3CC")) {
            return "dig cracked stone bricks near player";
        }
        if (containsAny(normalized, "stone bricks", "\uC11D\uC7AC \uBCBD\uB3CC")) {
            return "dig stone bricks near player";
        }
        if (containsAny(normalized, "purpur block", "\uD37C\uD37C \uBE14\uB85D")) {
            return "dig purpur block near player";
        }
        if (containsAny(normalized, "raw gold block", "\uC870\uAE08 \uBE14\uB85D")) {
            return "dig raw gold block near player";
        }
        if (containsAny(normalized, "raw copper block", "\uC870\uAD6C\uB9AC \uBE14\uB85D")) {
            return "dig raw copper block near player";
        }
        if (containsAny(normalized, "raw iron block", "\uC870\uCCA0 \uBE14\uB85D")) {
            return "dig raw iron block near player";
        }
        if (containsAny(normalized, "netherite block", "\uB124\uB354\uB77C\uC774\uD2B8 \uBE14\uB85D")) {
            return "dig netherite block near player";
        }
        if (containsAny(normalized, "quartz block", "\uC11D\uC601 \uBE14\uB85D")) {
            return "dig quartz block near player";
        }
        if (containsAny(normalized, "copper block", "\uAD6C\uB9AC \uBE14\uB85D")) {
            return "dig copper block near player";
        }
        if (containsAny(normalized, "iron block", "\uCCA0 \uBE14\uB85D")) {
            return "dig iron block near player";
        }
        if (containsAny(normalized, "lapis block", "lapis lazuli block", "\uCCAD\uAE08\uC11D \uBE14\uB85D")) {
            return "dig lapis block near player";
        }
        if (containsAny(normalized, "emerald block", "\uC5D0\uBA54\uB784\uB4DC \uBE14\uB85D")) {
            return "dig emerald block near player";
        }
        if (containsAny(normalized, "diamond block", "\uB2E4\uC774\uC544\uBAAC\uB4DC \uBE14\uB85D")) {
            return "dig diamond block near player";
        }
        if (containsAny(normalized, "hay block", "hay bale", "\uAC74\uCD08 \uB354\uBBF8")) {
            return "dig hay block near player";
        }
        if (containsAny(normalized, "moss block", "moss", "\uC774\uB07C", "\uC774\uB07C \uBE14\uB85D")) {
            return "dig moss block near player";
        }
        if (containsAny(normalized, "packed mud", "\uB2E8\uB2E8\uD55C \uC9C4\uD759")) {
            return "dig packed mud near player";
        }
        if (containsAny(normalized, "amethyst block", "amethyst", "\uC790\uC218\uC815", "\uC790\uC218\uC815 \uBE14\uB85D")) {
            return "dig amethyst block near player";
        }
        if (containsAny(normalized, "crying obsidian", "\uC6B0\uB294 \uD751\uC694\uC11D")) {
            return "dig crying obsidian near player";
        }
        if (containsAny(normalized, "obsidian", "\uD751\uC694\uC11D")) {
            return "dig obsidian near player";
        }
        return "";
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private BlockPos resolveTerrainAnchor(CompanionEntity companion, JsonObject params, String resolvedTerrainTask) {
        Optional<BlockPos> explicitAnchor = parseTerrainAnchorPos(stringParam(params, "terrain_anchor_pos", "target_block_pos", "looked_block_pos"));
        if (explicitAnchor.isPresent()) {
            return explicitAnchor.get();
        }
        String originalMessage = stringParam(params, "original_message", "utterance_context");
        String targetDescriptor = stringParam(params, "terrain_target", "block_target", "target");
        if (!shouldUseDeicticTerrainAnchor(originalMessage, targetDescriptor, resolvedTerrainTask)) {
            return null;
        }
        var owner = companion.getOwnerPlayer();
        if (owner == null) {
            return null;
        }
        BlockPos raycastAnchor = raycastTerrainAnchor(owner);
        if (raycastAnchor != null) {
            return raycastAnchor;
        }
        return forwardTerrainAnchorForTest(owner.getBlockPos(), owner.getHorizontalFacing(), 2);
    }

    private BlockPos raycastTerrainAnchor(net.minecraft.server.network.ServerPlayerEntity owner) {
        HitResult hitResult = owner.raycast(DEICTIC_TERRAIN_RAYCAST_RANGE, 0.0F, false);
        if (hitResult.getType() == HitResult.Type.BLOCK && hitResult instanceof BlockHitResult blockHitResult) {
            return blockHitResult.getBlockPos().toImmutable();
        }
        return null;
    }

    private static boolean containsDeicticTerrainCue(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = text.toLowerCase(java.util.Locale.ROOT);
        return containsAny(
            normalized,
            "here",
            "there",
            "this block",
            "that block",
            "in front",
            "\uC5EC\uAE30",
            "\uAC70\uAE30",
            "\uC800\uAE30",
            "\uC774 \uBE14\uB85D",
            "\uADF8 \uBE14\uB85D",
            "\uC800 \uBE14\uB85D",
            "\uC774\uC55E",
            "\uC774 \uC55E",
            "\uC55E\uC5D0",
            "\uC55E\uCABD"
        );
    }

    private void applyInventoryAction(CompanionEntity companion, String action, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.INVENTORY_ASSIST);
        companion.getBehaviorSettings().setRequestedInventoryAction(action);
        companion.getBehaviorSettings().setRequestedInventoryTarget(stringParam(params, "item_target", "target", "scope"));
        companion.getBehaviorSettings().setRequestedInventoryAmount(intParam(params, "item_count"));
    }

    private void applyFarmingAction(CompanionEntity companion, String action, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FARMING_ASSIST);
        companion.getBehaviorSettings().setRequestedFarmingAction(action);
        companion.getBehaviorSettings().setRequestedFarmingTarget(withLearnedFallback(
            companion,
            action.equals("prepare_farmland") ? "PREPARE_FARMLAND" : action.equals("plant_crops") ? "PLANT_CROPS" : "HARVEST_RIPE_CROPS",
            stringParam(params, "crop_type", "item_target", "target")
        ));
    }

    private void applyAnimalAction(CompanionEntity companion, String action, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.ANIMALS_ASSIST);
        companion.getBehaviorSettings().setRequestedAnimalAction(action);
        companion.getBehaviorSettings().setRequestedAnimalTarget(withLearnedFallback(
            companion,
            switch (action) {
                case "feed_animals" -> "FEED_ANIMALS";
                case "breed_animals" -> "BREED_ANIMALS";
                case "shear_sheep" -> "SHEAR_SHEEP";
                default -> "MILK_COW";
            },
            stringParam(params, "entity_target", "entity_filter", "target")
        ));
    }

    private void resetRequests(CompanionBehaviorSettings settings) {
        settings.setRequestedBuild("");
        settings.setRequestedResource("");
        settings.setRequestedResourceAmount(0);
        settings.setRequestedTerrainTask("");
        settings.setRequestedTerrainAnchor(null);
        settings.setRequestedInventoryAction("");
        settings.setRequestedInventoryTarget("");
        settings.setRequestedInventoryAmount(0);
        settings.setRequestedInventoryContainerType("");
        settings.setRequestedCraftAction("");
        settings.setRequestedCraftTarget("");
        settings.setRequestedFarmingAction("");
        settings.setRequestedFarmingTarget("");
        settings.setRequestedFarmingReplant(false);
        settings.setRequestedRecoveryMode("");
        settings.setRequestedCombatTarget("");
        settings.setRequestedCombatNearbyOnly(false);
        settings.setRequestedAnimalAction("");
        settings.setRequestedAnimalTarget("");
        settings.setRequestedTradeAction("");
        settings.setRequestedTradeTarget("");
        settings.setRequestedUtilityAction("");
        settings.setRequestedUtilityTarget("");
        settings.setRequestedExplorationTarget("");
        settings.setRequestedLeadMode(false);
        settings.setRequestedGuardAnchor(null);
        settings.setRequestedGuardRadius(6.0D);
        settings.setRequestedGuardLocation("");
        settings.setRequestedFollowDistanceOverride(-1.0D);
    }

    private String stringParam(JsonObject params, String... keys) {
        for (String key : keys) {
            if (params != null && params.has(key) && !params.get(key).isJsonNull()) {
                return params.get(key).getAsString();
            }
        }
        return "";
    }

    private double readGuardRadius(JsonObject params) {
        if (params == null) {
            return 6.0D;
        }
        for (String key : List.of("radius", "guard_radius", "distance_blocks")) {
            if (params.has(key) && !params.get(key).isJsonNull()) {
                try {
                    double parsed = params.get(key).getAsDouble();
                    if (parsed > 0.0D) {
                        return Math.max(3.0D, Math.min(12.0D, parsed));
                    }
                } catch (RuntimeException ignored) {
                }
            }
        }
        return 6.0D;
    }

    private int intParam(JsonObject params, String key) {
        if (params != null && params.has(key) && !params.get(key).isJsonNull()) {
            try {
                return Math.max(0, params.get(key).getAsInt());
            } catch (RuntimeException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private boolean booleanParam(JsonObject params, String key) {
        return params != null && params.has(key) && !params.get(key).isJsonNull() && params.get(key).getAsBoolean();
    }

    private double readFollowDistanceOverride(JsonObject params) {
        if (params == null) {
            return -1.0D;
        }
        if (params.has("distance_blocks") && !params.get("distance_blocks").isJsonNull()) {
            try {
                double distance = params.get("distance_blocks").getAsDouble();
                return distance > 0.0D ? distance : -1.0D;
            } catch (RuntimeException ignored) {
                return -1.0D;
            }
        }
        String policy = stringParam(params, "distance_policy");
        return switch (policy) {
            case "far", "wide" -> 6.5D;
            case "medium" -> 4.5D;
            case "close" -> 2.5D;
            default -> -1.0D;
        };
    }

    private String withLearnedFallback(CompanionEntity companion, String actionId, String value) {
        if (value != null && !value.isBlank()) {
            return value;
        }
        return companion.getDemonstrationStore().preferredTargetFor(actionId).orElse("");
    }

    private boolean isPlayerIssuedSource(String source) {
        return source != null && source.startsWith("dialogue");
    }

    private record RegisteredAction(String actionId, TaskApplier applier) {
    }

    @FunctionalInterface
    private interface TaskApplier {
        void apply(CompanionEntity companion, JsonObject params);
    }
}



