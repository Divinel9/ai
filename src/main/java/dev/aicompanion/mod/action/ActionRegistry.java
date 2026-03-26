package dev.aicompanion.mod.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.util.StatusCodeBuilder;
import dev.aicompanion.mod.ai.RecoveryTargeting;
import dev.aicompanion.mod.combat.CombatTargeting;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.observation.ObservationReportHandler;
import dev.aicompanion.mod.observation.ObservationSystem;
import dev.aicompanion.mod.dialogue.ActionClusterBinding;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.dialogue.DialoguePlanStep;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.CompanionTaskQueue;
import dev.aicompanion.mod.task.FishController;
import dev.aicompanion.mod.task.TameController;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

public final class ActionRegistry {
    private static final long PLAYER_COMMAND_HOLD_TICKS = 6000L;
    private static final double DEICTIC_TERRAIN_RAYCAST_RANGE = 6.0D;
    private static final String TARGET_DEICTIC_ENTITY = "deictic_entity";
    private static final String TARGET_NEAREST_ENEMY = "nearest_enemy";
    private static final String TARGET_SCOPE_NEARBY = "nearby";
    private static final String TARGET_HOSTILE = "hostile";
    private static final String PROTECT_TARGET_PLAYER = "player";
    private static final String PARAM_LOCATION = "location";
    private static final String PARAM_MOVEMENT_DIRECTION = "movement_direction";
    private static final String PARAM_MOVEMENT_MODIFIER = "movement_modifier";
    private static final Pattern SQUARE_AREA_PATTERN = Pattern.compile("(\\d{1,2})\\s*[xX×]\\s*(\\d{1,2})");
    private static final Pattern DIG_COUNT_DIGIT_PATTERN = Pattern.compile("(\\d{1,2})\\s*(?:\\uAC1C|\\uAC1C\\uB9CC|\\uBE14\\uB85D|\\uBE14\\uB85D\\uB9CC|blocks?|ores?|times?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DIG_COUNT_WORD_PATTERN = Pattern.compile("(?:(\\bone|two|three|four|five|six|seven|eight|nine|ten\\b)|(\\uD55C|\\uD558\\uB098|\\uB450|\\uB458|\\uC138|\\uC14B|\\uB124|\\uB137|\\uB2E4\\uC12F|\\uC5EC\\uC12F|\\uC77C\\uACF1|\\uC5EC\\uB35F|\\uC544\\uD649|\\uC5F4))\\s*(?:\\uAC1C|\\uAC1C\\uB9CC|\\uBE14\\uB85D|\\uBE14\\uB85D\\uB9CC|blocks?|ores?|times?)", Pattern.CASE_INSENSITIVE);
    private final Map<String, RegisteredAction> actions = new HashMap<>();
    private final ObservationReportHandler observationReportHandler = new ObservationReportHandler();
    private final ObservationSystem observationSystem = new ObservationSystem();
    private final FishController fishController = new FishController();
    private final TameController tameController = new TameController();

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
        register("PROTECT_PLAYER", this::applyProtectPlayer);
        register("STOP_COMBAT", this::applyStopCombat);
        register("GATHER_RESOURCE", this::applyGather);
        register("PICKUP_DROPS", this::applyPickupDrops);
        register("DELIVER_ITEMS_TO_PLAYER", this::applyDeliverToPlayer);
        register("TAKE_ITEMS_FROM_PLAYER", this::applyTakeFromPlayer);
        register("STORE_ITEMS_IN_CONTAINER", this::applyStoreItems);
        register("RETRIEVE_ITEMS_FROM_CONTAINER", this::applyRetrieveItems);
        register("EQUIP_ITEM", this::applyEquipItem);
        register("DROP_ITEMS", this::applyDropItems);
        register("SORT_INVENTORY", this::applySortInventory);
        register("CRAFT_RECIPE", this::applyCraftRecipe);
        register("QUERY_CRAFTABLE", this::applyQueryCraftable);
        register("SMELT_ITEMS", this::applySmeltItems);
        register("ENCHANT_ITEM", this::applyEnchantItem);
        register("BREW_POTION", this::applyBrewPotion);
        register("REPAIR_ITEM", this::applyRepairItem);
        register("FISH", this::applyFish);
        register("STOP_FISHING", this::applyStopFishing);
        register("VIEW_MAP", this::applyViewMap);
        register("VIEW_COMPASS", this::applyViewCompass);
        register("TAME_ENTITY", this::applyTameEntity);
        register("NAME_ENTITY", this::applyNameEntity);
        register("SUMMON_PET", this::applySummonPet);
        register("PET_POSTURE", this::applyPetPosture);
        register("RAISE_SHIELD", this::applyRaiseShield);
        register("LOWER_SHIELD", this::applyLowerShield);
        register("USE_THROWABLE", this::applyUseThrowable);
        register("DISENCHANT_ITEM", this::applyDisenchantItem);
        register("USE_GRINDSTONE", this::applyUseGrindstone);
        register("USE_STONECUTTER", this::applyUseStonecutter);
        register("USE_LOOM", this::applyUseLoom);
        register("USE_CARTOGRAPHY_TABLE", this::applyUseCartographyTable);
        register("USE_SMITHING_TABLE", this::applyUseSmithingTable);
        register("USE_HOPPER", this::applyUseHopper);
        register("USE_DISPENSER", this::applyUseDispenser);
        register("USE_DROPPER", this::applyUseDropper);
        register("USE_BARREL", this::applyUseBarrel);
        register("USE_LECTERN", this::applyUseLectern);
        register("USE_CHEST", this::applyUseChest);
        register("USE_ENDER_CHEST", this::applyUseEnderChest);
        register("USE_CAMPFIRE", this::applyUseCampfire);
        register("USE_SMOKER", this::applyUseSmoker);
        register("USE_BLAST_FURNACE", this::applyUseBlastFurnace);
        register("RIDE_ENTITY", this::applyRideEntity);
        register("DISMOUNT", this::applyDismount);
        register("ENTER_PORTAL", this::applyEnterPortal);
        register("PREPARE_FARMLAND", this::applyPrepareFarmland);
        register("PLANT_CROPS", this::applyPlantCrops);
        register("HARVEST_RIPE_CROPS", this::applyHarvestCrops);
        register("FEED_ANIMALS", this::applyFeedAnimals);
        register("HUNT_ANIMAL", this::applyHuntAnimal);
        register("BREED_ANIMALS", this::applyBreedAnimals);
        register("SHEAR_SHEEP", this::applyShearSheep);
        register("MILK_COW", this::applyMilkCow);
        register("HARVEST_HONEY", this::applyHarvestHoney);
        register("CHECK_FENCE", this::applyCheckFence);
        register("LURE_ANIMAL", this::applyLureAnimal);
        register("BARTER_PIGLIN", this::applyPiglinBarter);
        register("OPEN_VILLAGER_TRADE", this::applyOpenTrade);
        register("TOGGLE_BLOCK", this::applyToggleBlock);
        register("RING_BELL", this::applyRingBell);
        register("PLAY_JUKEBOX", this::applyPlayJukebox);
        register("BUILD_STRUCTURE", this::applyBuild);
        register("DIG_TERRAIN", this::applyDig);
        register("REPORT_STATUS", this::applyReportStatus);
        register("REPORT_INVENTORY", this::applyInventoryReport);
        register("SCAN_AREA", this::applyScanArea);
        register("OBSERVE_SURROUNDINGS", this::applyObserveSurroundings);
        register("INVENTORY_REPORT", this::applyInventoryReport);
        register("REPORT_TIME_WEATHER", this::applyReportTimeWeather);
        register("INSPECT_TARGET", this::applyInspectTarget);
        register("REPORT_LOCATION", this::applyReportLocation);
        register("REPORT_BIOME", this::applyReportBiome);
        register("REPORT_TIME", this::applyReportTime);
        register("REPORT_WEATHER", this::applyReportWeather);
        register("SAVE_POI", this::applySavePoi);
        register("QUERY_POI", this::applyQueryPoi);
        register("NAVIGATE_TO_POI", this::applyNavigateToPoi);
        register("LIST_POI", this::applyListPoi);
        register("PAUSE_TASK", this::applyPauseTask);
        register("RESUME_TASK", this::applyResumeTask);
        register("SIT", this::applySit);
        register("STAND", this::applyStand);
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
        if (isPlayerIssuedSource(source)) {
            companion.getCompanionBrain().getTaskController().beginPlayerCommand(
                companion,
                tasks.get(0),
                companion.getWorld().getTime(),
                "player-command-replan"
            );
            prepareForPlayerCommandOverride(companion, companion.getWorld().getTime(), "player-command-replan", false);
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
        if (isPlayerIssuedSource(source)) {
            companion.getCompanionBrain().getTaskController().beginPlayerCommand(
                companion,
                task,
                companion.getWorld().getTime(),
                "player-command-single-action"
            );
            prepareForPlayerCommandOverride(companion, companion.getWorld().getTime(), "player-command-single-action", false);
        }
        CompanionTaskQueue queue = companion.getTaskQueue();
        queue.replaceWith(List.of(task), companion.getWorld().getTime(), "replanned");
        queue.markHeadActive(companion.getWorld().getTime());
        syncFromQueue(companion);
        return true;
    }

    public void prepareForPlayerCommandOverride(CompanionEntity companion, long gameTime, String reason, boolean clearQueue) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        companion.getCompanionBrain().interruptForPlayerCommand(companion, reason);
        if (clearQueue && companion.getTaskQueue() != null) {
            companion.getTaskQueue().overrideForPlayerCommand(gameTime, reason == null ? "player-command" : reason);
        } else if (companion.getTaskQueue() != null) {
            companion.getTaskQueue().setPaused(false);
        }
        companion.getBehaviorSettings().setStandbyMode(false);
        companion.getBehaviorSettings().markRecentPlayerCommand(gameTime, PLAYER_COMMAND_HOLD_TICKS);
        companion.getBehaviorSettings().clearLastRuntimeResult();
        companion.getEmotionController().onPlayerCommand(gameTime);
        companion.getRelationshipState().onCommandAccepted();
        companion.getCompanionBrain().getPathfindingEngine().interruptForPlayerCommand(companion, reason);
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
        if (reason != null && !reason.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("player_command:override:reason=" + reason);
        }
    }

    public boolean syncFromQueue(CompanionEntity companion) {
        return companion.getTaskQueue().peek()
            .flatMap(task -> Optional.ofNullable(this.actions.get(task.actionId())).map(action -> {
                AiCompanionMod.LOGGER.info("[WIRING] syncFromQueue → actionId={}, taskId={}, params.keys={}",
                    task.actionId(), task.id(),
                    task.params() != null ? task.params().keySet() : "null");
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

    private void publishPlayerCommandReply(CompanionEntity companion, String message) {
        if (companion == null || message == null || message.isBlank()) {
            return;
        }
        if (StatusCodeBuilder.isStatusCode(message)) {
            AiCompanionMod.LOGGER.debug("Suppressed status code from player chat: {}", message);
            return;
        }
        companion.getBehaviorSettings().setLastDialogueReply(message);
        if (companion.getOwnerPlayer() != null) {
            try {
                companion.getBrainV2().dialogueGenerator().enqueueSpeech(message, companion);
            } catch (Exception e) {
                // Fallback for V2 not ready
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[SPEECH-FALLBACK] action reply dropped: {}", message);
            }
        }
    }

    private void applyFollow(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        rememberMovementAnchor(companion);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setRequestedFollowDistanceOverride(readFollowDistanceOverride(params));
        companion.getBehaviorSettings().setRequestedMovementDirection(stringParam(params, PARAM_MOVEMENT_DIRECTION));
        companion.getBehaviorSettings().setRequestedMovementModifier(stringParam(params, PARAM_MOVEMENT_MODIFIER));
        if (companion.getOwnerPlayer() != null) {
            companion.getBehaviorSettings().setLastMovementTarget(companion.getOwnerPlayer().getBlockPos());
        }
        AiCompanionMod.LOGGER.info("[WIRING] FOLLOW_PLAYER → directive={}, followDistance={}, direction={}, modifier={}",
            CompanionDirective.FOLLOW_PLAYER.name(),
            readFollowDistanceOverride(params),
            stringParam(params, PARAM_MOVEMENT_DIRECTION),
            stringParam(params, PARAM_MOVEMENT_MODIFIER));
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
        rememberMovementAnchor(companion);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.EXPLORE_AREA);
        companion.getBehaviorSettings().setRequestedLeadMode(true);
        companion.getBehaviorSettings().setRequestedMovementDirection(stringParam(params, PARAM_MOVEMENT_DIRECTION, PARAM_LOCATION));
        companion.getBehaviorSettings().setRequestedMovementModifier(stringParam(params, PARAM_MOVEMENT_MODIFIER));
        companion.getBehaviorSettings().setRequestedExplorationTarget(resolveMovementRequestTarget(
            companion,
            withLearnedFallback(
                companion,
                "LEAD_WAY",
                stringParam(params, PARAM_LOCATION, PARAM_MOVEMENT_DIRECTION, "goal", "search_target", "target")
            ),
            stringParam(params, PARAM_MOVEMENT_DIRECTION, PARAM_LOCATION)
        ));
    }

    private void applyWait(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.WAIT);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.WAIT);
        companion.getBehaviorSettings().setLastMovementAnchor(companion.getBlockPos());
        companion.getBehaviorSettings().setLastMovementTarget(companion.getBlockPos());
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
    }

    private void applySit(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.WAIT);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.WAIT);
        companion.getSitController().sit();
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
    }

    private void applyStand(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getSitController().stand();
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.FOLLOW_PLAYER);
    }

    private void applyPauseTask(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        long gameTime = companion.getWorld().getTime();
        companion.getCompanionBrain().interruptForPlayerCommand(companion, "pause_task");
        companion.getCompanionBrain().getTaskController().pauseCurrentTask(companion, "pause_task", gameTime);
        companion.getTaskQueue().setPaused(true);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.WAIT);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.WAIT);
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get("pause_task", "dialogue:task:pause"));
    }

    private void applyResumeTask(CompanionEntity companion, JsonObject params) {
        long gameTime = companion.getWorld().getTime();
        boolean resumed = companion.getCompanionBrain().getTaskController().resumePausedTask(companion, this, gameTime);
        if (!resumed) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("system.nothing_to_resume", "dialogue:task:resume:none"));
            return;
        }
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get("resume_task", "dialogue:task:resume"));
    }

    private void applyObserve(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.OBSERVE_WORLD);
    }

    private void applyExplore(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        rememberMovementAnchor(companion);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.EXPLORE_AREA);
        companion.getBehaviorSettings().setRequestedMovementDirection(stringParam(params, PARAM_MOVEMENT_DIRECTION));
        companion.getBehaviorSettings().setRequestedMovementModifier(stringParam(params, PARAM_MOVEMENT_MODIFIER));
        companion.getBehaviorSettings().setRequestedExplorationTarget(resolveMovementRequestTarget(
            companion,
            withLearnedFallback(
                companion,
                "EXPLORE_AREA",
                stringParam(params, "search_target", "resource_type", "target")
            ),
            stringParam(params, PARAM_MOVEMENT_DIRECTION, PARAM_LOCATION)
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
        // When player explicitly commands combat, set aggression to AGGRESSIVE so companion does not retreat
        companion.getBehaviorSettings().setAggression(dev.aicompanion.mod.behavior.AggressionLevel.AGGRESSIVE);
        AiCompanionMod.LOGGER.info("[WIRING] COMBAT_SUPPORT → rawTarget={}, aggression=AGGRESSIVE",
            stringParam(params, "entity_target", "entity_filter", "target"));
        String rawTarget = stringParam(params, "entity_target", "entity_filter", "target");
        String targetReference = stringParam(params, "target_reference");
        boolean protectPlayer = PROTECT_TARGET_PLAYER.equals(stringParam(params, "protect_target"));
        boolean deicticNearbyTarget = TARGET_DEICTIC_ENTITY.equals(rawTarget)
            || TARGET_NEAREST_ENEMY.equals(rawTarget)
            || TARGET_DEICTIC_ENTITY.equals(targetReference)
            || TARGET_NEAREST_ENEMY.equals(targetReference);
        String resolvedTarget = deicticNearbyTarget || protectPlayer ? TARGET_HOSTILE : rawTarget;
        companion.getBehaviorSettings().setRequestedCombatTarget(CombatTargeting.normalizeRequestedTarget(resolvedTarget.isBlank() ? TARGET_HOSTILE : resolvedTarget));
        companion.getBehaviorSettings().setRequestedCombatNearbyOnly(
            protectPlayer
                || deicticNearbyTarget
                || booleanParam(params, "nearby_only")
                || TARGET_SCOPE_NEARBY.equals(stringParam(params, "target_scope"))
        );
        companion.getBehaviorSettings().setRequestedCombatItem(stringParam(params, "item_target", "combat_item"));
        companion.getBehaviorSettings().setRequestedCombatPower(stringParam(params, "power_level", "charge_level"));
    }

    private void applyProtectPlayer(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        companion.getBehaviorSettings().setRequestedCombatTarget(CombatTargeting.normalizeRequestedTarget(TARGET_HOSTILE));
        companion.getBehaviorSettings().setRequestedCombatNearbyOnly(true);
    }

    private void applyStopCombat(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.FOLLOW_PLAYER);
        companion.getBehaviorSettings().setRequestedCombatTarget("");
        companion.getBehaviorSettings().setRequestedCombatNearbyOnly(false);
        companion.setTarget(null);
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:stopped");
    }

    private void applyPickupDrops(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.GATHER_RESOURCE);
        String itemTarget = stringParam(params, "item_target", "resource_type", "target");
        companion.getBehaviorSettings().setRequestedResource(itemTarget.isBlank() ? "dropped_items" : itemTarget);
        companion.getBehaviorSettings().setRequestedResourceAmount(intParam(params, "item_count"));
    }

    private void applyGather(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        String requestedTarget = withLearnedFallback(
            companion,
            "GATHER_RESOURCE",
            stringParam(params, "resource_type", "item_target", "target")
        );
        AiCompanionMod.LOGGER.info("[WIRING] GATHER_RESOURCE → requestedTarget={}, amount={}",
            requestedTarget, intParam(params, "item_count"));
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
        String target = withLearnedFallback(
            companion,
            "CRAFT_RECIPE",
            stringParam(params, "item_target", "recipe", "target")
        );
        companion.getBehaviorSettings().setRequestedCraftTarget(encodeCraftRequest(target, intParam(params, "item_count")));
    }

    private void applySmeltItems(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.CRAFTING_ASSIST);
        companion.getBehaviorSettings().setRequestedCraftAction("smelt_or_cook");
        String target = withLearnedFallback(
            companion,
            "SMELT_ITEMS",
            stringParam(params, "item_target", "target")
        );
        companion.getBehaviorSettings().setRequestedCraftTarget(encodeCraftRequest(target, intParam(params, "item_count")));
    }

    private void applyQueryCraftable(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.CRAFTING_ASSIST);
        companion.getBehaviorSettings().setRequestedCraftAction("list_craftable");
        companion.getBehaviorSettings().setRequestedCraftTarget("");
    }

    private void applyEnchantItem(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "enchant_item", stringParam(params, "item_target", "target"));
    }

    private void applyBrewPotion(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "brew_potion", stringParam(params, "item_target", "target"));
    }

    private void applyRepairItem(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "repair_gear", stringParam(params, "item_target", "target"));
    }

    private void applyFish(CompanionEntity companion, JsonObject params) {
        String targetHint = stringParam(params, "location", "target");
        if (this.fishController.startFish(companion, targetHint)) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("system.acknowledge", "dialogue:system:acknowledge"));
        }
    }

    private void applyStopFishing(CompanionEntity companion, JsonObject params) {
        this.fishController.stop(companion, "player_command");
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get("pause_task", "dialogue:task:pause"));
    }

    private void applyViewMap(CompanionEntity companion, JsonObject params) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return;
        }
        if (!companion.getCompanionBrain().getUtilityTaskController().viewMap(companion)) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("map.no_map", "dialogue:map:no_map"));
            return;
        }
        publishPlayerCommandReply(
            companion,
            ResponseTemplateLoader.get("map.explored", "dialogue:map:explored") + " [" + companion.getBehaviorSettings().getLastWorkCycleSummary() + "]"
        );
    }

    private void applyViewCompass(CompanionEntity companion, JsonObject params) {
        if (companion == null || companion.getCompanionBrain() == null || companion.getWorld() == null) {
            return;
        }
        String poiName = stringParam(params, "poi_name", "target");
        BlockPos target = resolveCompassTarget(companion, poiName);
        String targetType = poiName == null || poiName.isBlank() || "waypoint".equals(poiName) ? "spawn" : poiName;
        if (!companion.getCompanionBrain().getUtilityTaskController().viewCompass(companion, target, targetType)) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("compass.no_compass", "dialogue:compass:no_compass"));
            return;
        }
        publishPlayerCommandReply(companion, poiDirectionReply(companion, targetType, target));
    }

    private void applyTameEntity(CompanionEntity companion, JsonObject params) {
        String target = withLearnedFallback(
            companion,
            "TAME_ENTITY",
            stringParam(params, "entity_target", "entity_filter", "target")
        );
        String normalizedTarget = target == null ? "" : target.trim().toLowerCase(java.util.Locale.ROOT);
        String action = switch (normalizedTarget) {
            case "wolf" -> "tame_wolf";
            case "cat" -> "tame_cat";
            case "horse" -> "tame_horse";
            case "parrot" -> "tame_parrot";
            case "llama" -> "tame_llama";
            default -> "tame_wolf";
        };
        applyAnimalAction(companion, action, params);
        companion.getBehaviorSettings().setRequestedAnimalTarget(normalizedTarget.isBlank() ? "wolf" : normalizedTarget);
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get("system.acknowledge", "dialogue:system:acknowledge"));
    }

    private void applyNameEntity(CompanionEntity companion, JsonObject params) {
        String target = stringParam(params, "entity_target", "target");
        String petName = stringParam(params, "pet_name", "name");
        if (!this.tameController.namePet(companion, target, petName)) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("tame.no_tamed_entity", "dialogue:tame:no_tamed_entity"));
            return;
        }
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get("system.acknowledge", "dialogue:system:acknowledge"));
    }

    private void applySummonPet(CompanionEntity companion, JsonObject params) {
        String target = stringParam(params, "entity_target", "target");
        if (!this.tameController.summonPet(companion, target)) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("tame.no_tamed_entity", "dialogue:tame:no_tamed_entity"));
            return;
        }
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get("system.acknowledge", "dialogue:system:acknowledge"));
    }

    private void applyPetPosture(CompanionEntity companion, JsonObject params) {
        String target = stringParam(params, "entity_target", "target");
        boolean sitting = booleanParam(params, "sitting");
        if (!this.tameController.setPetPosture(companion, target, sitting)) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("tame.no_tamed_entity", "dialogue:tame:no_tamed_entity"));
            return;
        }
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get(sitting ? "tame.sit" : "tame.stand", sitting ? "dialogue:tame:sit" : "dialogue:tame:stand"));
    }

    private void applyRaiseShield(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "raise_shield", stringParam(params, "item_target", "target"));
    }

    private void applyLowerShield(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "lower_shield", "");
    }

    private void applyUseThrowable(CompanionEntity companion, JsonObject params) {
        String target = stringParam(params, "item_target", "target");
        String normalizedTarget = target == null ? "" : target.trim().toLowerCase(java.util.Locale.ROOT);
        String action = normalizedTarget.contains("potion") ? "throw_splash_potion" : "throw_ender_pearl";
        applyUtilityAction(companion, action, normalizedTarget);
    }

    private void applyDisenchantItem(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "disenchant_item", stringParam(params, "item_target", "target"));
    }

    private void applyUseGrindstone(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_grindstone", stringParam(params, "item_target", "target"));
    }

    private void applyUseStonecutter(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_stonecutter", stringParam(params, "item_target", "target"));
    }

    private void applyUseLoom(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_loom", stringParam(params, "item_target", "target"));
    }

    private void applyUseCartographyTable(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_cartography_table", stringParam(params, "item_target", "target"));
    }

    private void applyUseSmithingTable(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_smithing_table", stringParam(params, "item_target", "target"));
    }

    private void applyUseHopper(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, utilityContainerAction("use_hopper", stringParam(params, "container_mode", "mode")), stringParam(params, "item_target", "target"));
    }

    private void applyUseDispenser(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_dispenser", stringParam(params, "item_target", "target"));
    }

    private void applyUseDropper(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_dropper", stringParam(params, "item_target", "target"));
    }

    private void applyUseBarrel(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, utilityContainerAction("use_barrel", stringParam(params, "container_mode", "mode")), stringParam(params, "item_target", "target"));
    }

    private void applyUseLectern(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_lectern", stringParam(params, "item_target", "target"));
    }

    private void applyUseChest(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, utilityContainerAction("use_chest", stringParam(params, "container_mode", "mode")), stringParam(params, "item_target", "target"));
    }

    private void applyUseEnderChest(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_ender_chest", stringParam(params, "item_target", "target"));
    }

    private void applyUseCampfire(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_campfire", stringParam(params, "item_target", "target"));
    }

    private void applyUseSmoker(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_smoker", stringParam(params, "item_target", "target"));
    }

    private void applyUseBlastFurnace(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "use_blast_furnace", stringParam(params, "item_target", "target"));
    }

    private void applyRideEntity(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "ride_entity", stringParam(params, "item_target", "entity_target", "target"));
    }

    private void applyDismount(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "dismount", "");
    }

    private void applyEnterPortal(CompanionEntity companion, JsonObject params) {
        applyUtilityAction(companion, "enter_portal", stringParam(params, "dimension_target", "target"));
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

    private void applyHuntAnimal(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        // When player explicitly commands hunting, set aggression to AGGRESSIVE so companion does not retreat
        companion.getBehaviorSettings().setAggression(dev.aicompanion.mod.behavior.AggressionLevel.AGGRESSIVE);
        String animalTarget = stringParam(params, "entity_target", "entity_filter", "target");
        companion.getBehaviorSettings().setRequestedCombatTarget(
            CombatTargeting.normalizeRequestedTarget(animalTarget.isBlank() ? "passive" : animalTarget)
        );
        companion.getBehaviorSettings().setRequestedCombatNearbyOnly(true);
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

    private void applyHarvestHoney(CompanionEntity companion, JsonObject params) {
        applyAnimalAction(companion, "harvest_honey", params);
    }

    private void applyCheckFence(CompanionEntity companion, JsonObject params) {
        applyFarmingAction(companion, "check_fence", params);
    }

    private void applyLureAnimal(CompanionEntity companion, JsonObject params) {
        applyAnimalAction(companion, "lure_animals", params);
    }

    private void applyPiglinBarter(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.TRADE_ASSIST);
        companion.getBehaviorSettings().setRequestedTradeAction("piglin_barter");
        companion.getBehaviorSettings().setRequestedTradeTarget(booleanParam(params, "repeat") ? "repeat" : "");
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
        AiCompanionMod.LOGGER.info("[WIRING] BUILD_STRUCTURE → requestedBuild={}",
            stringParam(params, "structure_type", "target"));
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

    private void applyReportStatus(CompanionEntity companion, JsonObject params) {
        if (companion == null) {
            return;
        }
        executeReportGesture(companion);
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        publishPlayerCommandReply(companion, summary == null || summary.isBlank() ? "status:idle" : summary);
    }

    private void applyScanArea(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
        companion.getBehaviorSettings().setPreferredIdleDirective(CompanionDirective.OBSERVE_WORLD);
        String status = observationHandler(companion).interactiveScanAreaStatus(companion, stringParam(params, "filter", "target"));
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        executeReportGesture(companion);
        publishPlayerCommandReply(companion, this.observationSystem.describeSurroundings(companion));
    }

    private void applyObserveSurroundings(CompanionEntity companion, JsonObject params) {
        if (companion == null) {
            return;
        }
        executeReportGesture(companion);
        String report = this.observationSystem.describeSurroundings(companion);
        companion.getBehaviorSettings().setLastWorkCycleSummary(report);
        publishPlayerCommandReply(companion, report);
    }

    private void applyInventoryReport(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
        executeReportGesture(companion);
        String report = observationHandler(companion).reportInventory(companion);
        companion.getBehaviorSettings().setLastWorkCycleSummary(report);
        publishPlayerCommandReply(companion, report);
    }

    private void applyReportTimeWeather(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            String status = observationHandler(companion).interactiveTimeWeatherStatus(serverWorld, companion);
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            executeReportGesture(companion);
            publishPlayerCommandReply(companion, this.observationSystem.describeTime(companion) + " / " + this.observationSystem.describeWeather(companion));
        }
    }

    private void applyInspectTarget(CompanionEntity companion, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
        String status = observationHandler(companion).interactiveInspectTargetStatus(companion);
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        executeReportGesture(companion);
        publishPlayerCommandReply(companion, status);
    }

    private void applyReportLocation(CompanionEntity companion, JsonObject params) {
        executeReportGesture(companion);
        String report = this.observationSystem.describeLocation(companion);
        if (companion != null && companion.getBehaviorSettings() != null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(report);
        }
        publishPlayerCommandReply(companion, report);
    }

    private void applyReportBiome(CompanionEntity companion, JsonObject params) {
        executeReportGesture(companion);
        String report = this.observationSystem.describeBiome(companion);
        if (companion != null && companion.getBehaviorSettings() != null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(report);
        }
        publishPlayerCommandReply(companion, report);
    }

    private void applyReportTime(CompanionEntity companion, JsonObject params) {
        executeReportGesture(companion);
        String report = this.observationSystem.describeTime(companion);
        if (companion != null && companion.getBehaviorSettings() != null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(report);
        }
        publishPlayerCommandReply(companion, report);
    }

    private void applyReportWeather(CompanionEntity companion, JsonObject params) {
        executeReportGesture(companion);
        String report = this.observationSystem.describeWeather(companion);
        if (companion != null && companion.getBehaviorSettings() != null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(report);
        }
        publishPlayerCommandReply(companion, report);
    }

    private void applySavePoi(CompanionEntity companion, JsonObject params) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        String poiName = normalizePoiName(stringParam(params, "poi_name", "poi_kind", "target"));
        companion.getMemorySystem().rememberPointOfInterest(poiName, poiName, companion.getBlockPos(), companion.getWorld().getTime());
        executeReportGesture(companion);
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get("memory.saved_poi", "dialogue:memory:saved_poi") + " [" + poiName + "]");
    }

    private void applyQueryPoi(CompanionEntity companion, JsonObject params) {
        if (companion == null) {
            return;
        }
        String poiName = normalizePoiName(stringParam(params, "poi_name", "poi_kind", "target"));
        Optional<PointOfInterestMemory> poi = findPoi(companion, poiName);
        executeReportGesture(companion);
        if (poi.isEmpty()) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("memory.poi_not_found", "dialogue:memory:poi_not_found"));
            return;
        }
        publishPlayerCommandReply(companion, poiDirectionReply(companion, poiName, poi.get().position()));
    }

    private void applyNavigateToPoi(CompanionEntity companion, JsonObject params) {
        if (companion == null || companion.getCompanionBrain() == null || companion.getWorld() == null) {
            return;
        }
        String poiName = normalizePoiName(stringParam(params, "poi_name", "poi_kind", "target"));
        Optional<PointOfInterestMemory> poi = findPoi(companion, poiName);
        if (poi.isEmpty()) {
            publishPlayerCommandReply(companion, ResponseTemplateLoader.get("memory.poi_not_found", "dialogue:memory:poi_not_found"));
            return;
        }
        BlockPos target = poi.get().position().toImmutable();
        executeReportGesture(companion);
        companion.getCompanionBrain().getPathfindingEngine().start(companion, target, 1.0D, "poi:" + poiName);
        companion.getMemorySystem().cacheRoute(companion.getBlockPos(), target, List.of(companion.getBlockPos().toImmutable(), target));
        companion.getBehaviorSettings().setLastWorkCycleSummary("poi:navigate:name=" + poiName + ":target=" + formatExplicitPosition(target));
        publishPlayerCommandReply(companion, ResponseTemplateLoader.get("system.acknowledge", "dialogue:system:acknowledge"));
    }

    private void applyListPoi(CompanionEntity companion, JsonObject params) {
        executeReportGesture(companion);
        String report = this.observationSystem.listPois(companion);
        if (companion != null && companion.getBehaviorSettings() != null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(report);
        }
        publishPlayerCommandReply(companion, report);
    }

    private ObservationReportHandler observationHandler(CompanionEntity companion) {
        if (companion != null && companion.getCompanionBrain() != null) {
            return companion.getCompanionBrain().getObservationReportHandler();
        }
        return this.observationReportHandler;
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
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
        } catch (NumberFormatException exception) {
            AiCompanionMod.LOGGER.debug("Failed to parse position from comma-separated string", exception);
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
        HitResult hitResult = owner.raycast(DEICTIC_TERRAIN_RAYCAST_RANGE, (float) 0.0D, false);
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
            "this",
            "that",
            "this block",
            "that block",
            "in front",
            "\uC5EC\uAE30",
            "\uAC70\uAE30",
            "\uC800\uAE30",
            "\uC774\uAC70",
            "\uADF8\uAC70",
            "\uC800\uAC70",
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
        companion.getBehaviorSettings().setRequestedInventoryStorageCategory(stringParam(params, "storage_category"));
        companion.getBehaviorSettings().setRequestedInventoryStorageReason(stringParam(params, "storage_reason"));
        companion.getBehaviorSettings().setRequestedInventoryStorageTarget(stringParam(params, "storage_target"));
    }

    private void applyFarmingAction(CompanionEntity companion, String action, JsonObject params) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FARMING_ASSIST);
        companion.getBehaviorSettings().setRequestedFarmingAction(action);
        companion.getBehaviorSettings().setRequestedFarmingTarget(withLearnedFallback(
            companion,
            switch (action) {
                case "prepare_farmland" -> "PREPARE_FARMLAND";
                case "plant_crops" -> "PLANT_CROPS";
                case "check_fence" -> "CHECK_FENCE";
                default -> "HARVEST_RIPE_CROPS";
            },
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
                case "harvest_honey" -> "HARVEST_HONEY";
                case "lure_animals" -> "LURE_ANIMAL";
                default -> "MILK_COW";
            },
            stringParam(params, "entity_target", "entity_filter", "target")
        ));
    }

    private void applyUtilityAction(CompanionEntity companion, String action, String target) {
        resetRequests(companion.getBehaviorSettings());
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.UTILITY_ASSIST);
        companion.getBehaviorSettings().setRequestedUtilityAction(action);
        companion.getBehaviorSettings().setRequestedUtilityTarget(target == null ? "" : target);
    }

    private String utilityContainerAction(String baseAction, String mode) {
        String normalizedBase = baseAction == null || baseAction.isBlank() ? "use_container" : baseAction;
        String normalizedMode = mode == null ? "" : mode.toLowerCase(java.util.Locale.ROOT);
        return switch (normalizedMode) {
            case "withdraw" -> normalizedBase + "_withdraw";
            case "inspect" -> normalizedBase + "_inspect";
            default -> normalizedBase + "_deposit";
        };
    }

    private String encodeCraftRequest(String target, int amount) {
        String safeTarget = target == null ? "" : target;
        int safeAmount = Math.max(0, amount);
        if (safeTarget.isBlank() || safeAmount <= 0) {
            return safeTarget;
        }
        return safeTarget + "#" + safeAmount;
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
        settings.setRequestedInventoryStorageCategory("");
        settings.setRequestedInventoryStorageReason("");
        settings.setRequestedInventoryStorageTarget("");
        settings.setRequestedCraftAction("");
        settings.setRequestedCraftTarget("");
        settings.setRequestedFarmingAction("");
        settings.setRequestedFarmingTarget("");
        settings.setRequestedFarmingReplant(false);
        settings.setRequestedRecoveryMode("");
        settings.setRequestedCombatTarget("");
        settings.setRequestedCombatNearbyOnly(false);
        settings.setRequestedCombatItem("");
        settings.setRequestedCombatPower("");
        settings.setRequestedAnimalAction("");
        settings.setRequestedAnimalTarget("");
        settings.setRequestedTradeAction("");
        settings.setRequestedTradeTarget("");
        settings.setRequestedUtilityAction("");
        settings.setRequestedUtilityTarget("");
        settings.setRequestedExplorationTarget("");
        settings.setRequestedLeadMode(false);
        settings.setRequestedMovementDirection("");
        settings.setRequestedMovementModifier("");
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
                } catch (RuntimeException exception) {
                    AiCompanionMod.LOGGER.debug("Failed to parse guard radius from JSON param: {}", key, exception);
                }
            }
        }
        return 6.0D;
    }

    private void rememberMovementAnchor(CompanionEntity companion) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        companion.getBehaviorSettings().setLastMovementAnchor(companion.getBlockPos());
    }

    private String resolveMovementRequestTarget(CompanionEntity companion, String requestedTarget, String movementDirection) {
        if (companion == null) {
            return requestedTarget == null ? "" : requestedTarget;
        }
        String normalizedTarget = requestedTarget == null ? "" : requestedTarget.trim();
        String normalizedDirection = movementDirection == null ? "" : movementDirection.trim();
        String symbolicTarget = normalizedTarget.isBlank() ? normalizedDirection : normalizedTarget;
        if (symbolicTarget.isBlank()) {
            return "";
        }

        Optional<BlockPos> explicitTarget = resolveExplicitMovementTarget(companion, symbolicTarget);
        if (explicitTarget.isPresent()) {
            companion.getBehaviorSettings().setLastMovementTarget(explicitTarget.get());
            return formatExplicitPosition(explicitTarget.get());
        }
        return symbolicTarget;
    }

    private Optional<BlockPos> resolveExplicitMovementTarget(CompanionEntity companion, String symbolicTarget) {
        String normalized = symbolicTarget == null ? "" : symbolicTarget.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        if ("there".equals(normalized) || "ahead".equals(normalized)) {
            net.minecraft.server.network.ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) {
                return Optional.empty();
            }
            BlockPos anchor = raycastTerrainAnchor(owner);
            return Optional.ofNullable(anchor == null ? forwardTerrainAnchorForTest(owner.getBlockPos(), owner.getHorizontalFacing(), 4) : anchor);
        }
        if ("toward_player".equals(normalized) || "player".equals(normalized)) {
            return Optional.ofNullable(companion.getOwnerPlayer())
                .map(net.minecraft.server.network.ServerPlayerEntity::getBlockPos)
                .map(BlockPos::toImmutable);
        }
        if ("home".equals(normalized)) {
            return companion.getMemorySystem().findNearestPointOfInterest("home", companion.getBlockPos(), 128.0D)
                .map(dev.aicompanion.mod.memory.PointOfInterestMemory::position)
                .or(() -> companion.getMemorySystem().findNearestPointOfInterest("shelter", companion.getBlockPos(), 128.0D)
                    .map(dev.aicompanion.mod.memory.PointOfInterestMemory::position))
                .map(BlockPos::toImmutable);
        }
        if ("return".equals(normalized)) {
            BlockPos rememberedAnchor = companion.getBehaviorSettings().getLastMovementAnchor();
            if (rememberedAnchor != null) {
                return Optional.of(rememberedAnchor.toImmutable());
            }
            BlockPos rememberedTarget = companion.getBehaviorSettings().getLastMovementTarget();
            if (rememberedTarget != null) {
                return Optional.of(rememberedTarget.toImmutable());
            }
            return Optional.ofNullable(companion.getOwnerPlayer())
                .map(net.minecraft.server.network.ServerPlayerEntity::getBlockPos)
                .map(BlockPos::toImmutable);
        }
        return Optional.empty();
    }

    private static String formatExplicitPosition(BlockPos pos) {
        if (pos == null) {
            return "";
        }
        return "x=" + pos.getX() + ",y=" + pos.getY() + ",z=" + pos.getZ();
    }

    private int intParam(JsonObject params, String key) {
        if (params != null && params.has(key) && !params.get(key).isJsonNull()) {
            try {
                return Math.max(0, params.get(key).getAsInt());
            } catch (RuntimeException exception) {
                AiCompanionMod.LOGGER.debug("Failed to parse int param: {}", key, exception);
                return 0;
            }
        }
        return 0;
    }

    private boolean booleanParam(JsonObject params, String key) {
        return params != null && params.has(key) && !params.get(key).isJsonNull() && params.get(key).getAsBoolean();
    }

    private void executeReportGesture(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        this.observationSystem.gestureObserve(companion);
        companion.swingHand(Hand.MAIN_HAND);
    }

    private String normalizePoiName(String poiName) {
        String normalized = poiName == null ? "" : poiName.trim().toLowerCase(java.util.Locale.ROOT);
        return normalized.isBlank() ? "waypoint" : normalized;
    }

    private Optional<PointOfInterestMemory> findPoi(CompanionEntity companion, String poiName) {
        if (companion == null || companion.getMemorySystem() == null) {
            return Optional.empty();
        }
        String normalized = normalizePoiName(poiName);
        return companion.getMemorySystem().snapshotPointsOfInterest().stream()
            .filter(poi -> poi != null && poi.position() != null)
            .filter(poi -> matchesPoiName(normalized, poi))
            .min(Comparator.comparingDouble(poi -> poi.position().getSquaredDistance(companion.getBlockPos())));
    }

    private boolean matchesPoiName(String poiName, PointOfInterestMemory poi) {
        if (poi == null) {
            return false;
        }
        if (poiName.equals(poi.kind()) || poiName.equals(poi.label())) {
            return true;
        }
        return switch (poiName) {
            case "home" -> "shelter".equals(poi.kind()) || "bed".equals(poi.kind());
            case "mine" -> "resource".equals(poi.kind()) || poi.label().contains("mine");
            case "death_location" -> poi.label().contains("death");
            default -> false;
        };
    }

    private BlockPos resolveCompassTarget(CompanionEntity companion, String poiName) {
        if (companion == null || companion.getWorld() == null) {
            return BlockPos.ORIGIN;
        }
        String normalized = normalizePoiName(poiName);
        return findPoi(companion, normalized)
            .map(PointOfInterestMemory::position)
            .map(BlockPos::toImmutable)
            .orElseGet(() -> companion.getWorld() instanceof ServerWorld serverWorld ? serverWorld.getSpawnPos().toImmutable() : BlockPos.ORIGIN);
    }

    private String poiDirectionReply(CompanionEntity companion, String poiName, BlockPos target) {
        if (companion == null || target == null) {
            return ResponseTemplateLoader.get("memory.poi_not_found", "dialogue:memory:poi_not_found");
        }
        String direction = directionToward(companion.getBlockPos(), target);
        int distance = (int) Math.round(Math.sqrt(companion.getBlockPos().getSquaredDistance(target)));
        return ResponseTemplateLoader.get("memory.poi_location", "dialogue:memory:poi_location")
            + " [" + poiName + ":direction=" + direction + ":distance=" + distance + "]";
    }

    private String directionToward(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return "unknown";
        }
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx >= 0 ? "east" : "west";
        }
        if (Math.abs(dz) > 0) {
            return dz >= 0 ? "south" : "north";
        }
        return "here";
    }

    private double readFollowDistanceOverride(JsonObject params) {
        if (params == null) {
            return -1.0D;
        }
        if (params.has("distance_blocks") && !params.get("distance_blocks").isJsonNull()) {
            try {
                double distance = params.get("distance_blocks").getAsDouble();
                return distance > 0.0D ? distance : -1.0D;
            } catch (RuntimeException exception) {
                AiCompanionMod.LOGGER.debug("Failed to parse follow distance from JSON param", exception);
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

    // ── Test-visible utility methods ────────────────────────────────────────

    static java.util.Optional<dev.aicompanion.mod.behavior.AggressionLevel> resolveAggression(String slot) {
        if (slot == null || slot.isBlank()) {
            return java.util.Optional.empty();
        }
        return switch (slot.toLowerCase(java.util.Locale.ROOT)) {
            case "high", "aggressive" -> java.util.Optional.of(dev.aicompanion.mod.behavior.AggressionLevel.AGGRESSIVE);
            case "low", "defensive" -> java.util.Optional.of(dev.aicompanion.mod.behavior.AggressionLevel.DEFENSIVE);
            case "balanced", "medium" -> java.util.Optional.of(dev.aicompanion.mod.behavior.AggressionLevel.BALANCED);
            default -> java.util.Optional.empty();
        };
    }

    static String normalizeCombatPriorityMode(String mode) {
        if (mode == null || mode.isBlank()) {
            return "";
        }
        return switch (mode.toLowerCase(java.util.Locale.ROOT)) {
            case "ranged", "projectile", "bow" -> "ranged";
            case "melee", "sword" -> "melee";
            default -> "";
        };
    }

    static net.minecraft.util.math.BlockPos resolveFollowOffsetAnchor(
            net.minecraft.util.math.BlockPos origin,
            net.minecraft.util.math.Direction facing,
            String side,
            int distance) {
        if (origin == null || facing == null || side == null) {
            return origin;
        }
        return switch (side.toLowerCase(java.util.Locale.ROOT)) {
            case "left" -> origin.offset(facing.rotateYCounterclockwise(), distance);
            case "right" -> origin.offset(facing.rotateYClockwise(), distance);
            case "back" -> origin.offset(facing.getOpposite(), distance);
            case "front" -> origin.offset(facing, distance);
            default -> origin;
        };
    }

    static net.minecraft.util.math.BlockPos resolveDirectionalExploreAnchor(
            net.minecraft.util.math.BlockPos origin,
            String direction,
            int distance) {
        if (origin == null || direction == null) {
            return origin;
        }
        return switch (direction.toLowerCase(java.util.Locale.ROOT)) {
            case "north" -> origin.add(0, 0, -distance);
            case "south" -> origin.add(0, 0, distance);
            case "east" -> origin.add(distance, 0, 0);
            case "west" -> origin.add(-distance, 0, 0);
            default -> origin;
        };
    }

    static String normalizeExploreDirection(String dir) {
        if (dir == null || dir.isBlank()) {
            return "";
        }
        return switch (dir.toLowerCase(java.util.Locale.ROOT)) {
            case "north", "south", "east", "west" -> dir.toLowerCase(java.util.Locale.ROOT);
            default -> "";
        };
    }

    static String normalizeExploreSearchTarget(String target) {
        if (target == null || target.isBlank()) {
            return "";
        }
        return switch (target.toLowerCase(java.util.Locale.ROOT)) {
            case "mine", "cave", "underground" -> "cave";
            case "village" -> "village";
            case "structure" -> "structure";
            default -> target.toLowerCase(java.util.Locale.ROOT);
        };
    }

    static String normalizeWaitCondition(String condition) {
        if (condition == null || condition.isBlank()) {
            return "";
        }
        return switch (condition.toLowerCase(java.util.Locale.ROOT)) {
            case "weather_clear", "day", "night" -> condition.toLowerCase(java.util.Locale.ROOT);
            default -> "";
        };
    }

    static net.minecraft.util.math.BlockPos findNearestBedForTest(
            java.util.List<net.minecraft.util.math.BlockPos> candidates,
            net.minecraft.util.math.BlockPos origin) {
        if (candidates == null || candidates.isEmpty() || origin == null) {
            return null;
        }
        return candidates.stream()
            .min(java.util.Comparator.comparingDouble(origin::getSquaredDistance))
            .orElse(null);
    }

    static net.minecraft.util.math.BlockPos chooseResolvedAnchor(
            net.minecraft.util.math.BlockPos resolved,
            net.minecraft.util.math.BlockPos fallback) {
        return resolved != null ? resolved : fallback;
    }

    static String resolvePoiKind(String explicitKind, String locationHint) {
        if (explicitKind != null && !explicitKind.isBlank()) {
            return explicitKind;
        }
        if (locationHint == null || locationHint.isBlank()) {
            return "waypoint";
        }
        return RegistryLexicon.resolvePoiName(locationHint);
    }

    static String resolvePoiLabel(String explicitLabel, String locationHint) {
        if (explicitLabel != null && !explicitLabel.isBlank()) {
            // Normalize Korean labels to English canonical names
            String normalized = RegistryLexicon.resolvePoiName(explicitLabel);
            return normalized.isBlank() ? explicitLabel : normalized;
        }
        if (locationHint == null || locationHint.isBlank()) {
            return "saved waypoint";
        }
        return RegistryLexicon.resolvePoiName(locationHint);
    }
}
