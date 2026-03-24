package dev.aicompanion.mod.memory;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class LearningEpisodeTracker {
    private static final String CURRENT_KEY = "CurrentEpisode";
    private static final String STRATEGY_EPISODES_KEY = "StrategyEpisodes";
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9_]+");
    public static final int MAX_EPISODES = 200;
    public static final int MIN_EPISODES_FOR_SELECTION = 5;
    public static final float EXPLORATION_RATE = 0.1F;
    private static final String STEP_MEMORY_CITATIONS_KEY = "planner_step_memory_citations";
    private static final String STEP_CLUSTER_CITATIONS_KEY = "planner_step_cluster_citations";
    private static final String STEP_TARGET_MEMORY_CITATIONS_KEY = "planner_step_target_memory_citations";
    private static final String STEP_TARGET_CLUSTER_CITATIONS_KEY = "planner_step_target_cluster_citations";
    private static final String STEP_METHOD_MEMORY_CITATIONS_KEY = "planner_step_method_memory_citations";
    private static final String STEP_METHOD_CLUSTER_CITATIONS_KEY = "planner_step_method_cluster_citations";
    private static final String STEP_STOP_MEMORY_CITATIONS_KEY = "planner_step_stop_memory_citations";
    private static final String STEP_STOP_CLUSTER_CITATIONS_KEY = "planner_step_stop_cluster_citations";
    private static final String STEP_SELECTED_CLUSTER_CITATION_KEY = "planner_step_selected_cluster_citation";
    private static final String STEP_CLUSTER_EVIDENCE_CITATION_KEY = "planner_step_cluster_evidence_citation";
    private static final String STEP_CLUSTER_EVIDENCE_MOTIF_CITATION_KEY = "planner_step_cluster_evidence_motif_citation";
    private static final String STEP_CLUSTER_ROLE_HISTORY_CITATION_KEY = "planner_step_cluster_role_history_citation";
    private static final String STEP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION_KEY = "planner_step_cluster_role_history_family_citation";
    private static final String STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION_KEY = "planner_step_cluster_role_history_family_group_citation";
    private static final String STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION_KEY = "planner_step_cluster_role_history_family_group_competition_citation";
    private static final String STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION_KEY = "planner_step_cluster_role_history_family_group_trend_citation";
    private static final String STEP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION_KEY = "planner_step_cluster_role_reasoning_summary_citation";
    private static final String STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION_KEY = "planner_step_cluster_role_reasoning_summary_family_citation";
    private static final String STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION_KEY = "planner_step_cluster_role_reasoning_summary_family_group_citation";
    private static final String STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION_KEY = "planner_step_cluster_role_reasoning_summary_family_trend_citation";
    private static final String STEP_SELECTED_TARGET_CLUSTER_CITATION_KEY = "planner_step_selected_target_cluster_citation";
    private static final String STEP_TARGET_CLUSTER_EVIDENCE_CITATION_KEY = "planner_step_target_cluster_evidence_citation";
    private static final String STEP_TARGET_CLUSTER_EVIDENCE_MOTIF_CITATION_KEY = "planner_step_target_cluster_evidence_motif_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_HISTORY_CITATION_KEY = "planner_step_target_cluster_role_history_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_CITATION_KEY = "planner_step_target_cluster_role_history_family_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION_KEY = "planner_step_target_cluster_role_history_family_group_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION_KEY = "planner_step_target_cluster_role_history_family_group_competition_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION_KEY = "planner_step_target_cluster_role_history_family_group_trend_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_CITATION_KEY = "planner_step_target_cluster_role_reasoning_summary_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION_KEY = "planner_step_target_cluster_role_reasoning_summary_family_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION_KEY = "planner_step_target_cluster_role_reasoning_summary_family_group_citation";
    private static final String STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION_KEY = "planner_step_target_cluster_role_reasoning_summary_family_trend_citation";
    private static final String STEP_SELECTED_METHOD_CLUSTER_CITATION_KEY = "planner_step_selected_method_cluster_citation";
    private static final String STEP_METHOD_CLUSTER_EVIDENCE_CITATION_KEY = "planner_step_method_cluster_evidence_citation";
    private static final String STEP_METHOD_CLUSTER_EVIDENCE_MOTIF_CITATION_KEY = "planner_step_method_cluster_evidence_motif_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_HISTORY_CITATION_KEY = "planner_step_method_cluster_role_history_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_CITATION_KEY = "planner_step_method_cluster_role_history_family_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION_KEY = "planner_step_method_cluster_role_history_family_group_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION_KEY = "planner_step_method_cluster_role_history_family_group_competition_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION_KEY = "planner_step_method_cluster_role_history_family_group_trend_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_CITATION_KEY = "planner_step_method_cluster_role_reasoning_summary_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION_KEY = "planner_step_method_cluster_role_reasoning_summary_family_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION_KEY = "planner_step_method_cluster_role_reasoning_summary_family_group_citation";
    private static final String STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION_KEY = "planner_step_method_cluster_role_reasoning_summary_family_trend_citation";
    private static final String STEP_SELECTED_STOP_CLUSTER_CITATION_KEY = "planner_step_selected_stop_cluster_citation";
    private static final String STEP_STOP_CLUSTER_EVIDENCE_CITATION_KEY = "planner_step_stop_cluster_evidence_citation";
    private static final String STEP_STOP_CLUSTER_EVIDENCE_MOTIF_CITATION_KEY = "planner_step_stop_cluster_evidence_motif_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_HISTORY_CITATION_KEY = "planner_step_stop_cluster_role_history_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION_KEY = "planner_step_stop_cluster_role_history_family_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION_KEY = "planner_step_stop_cluster_role_history_family_group_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION_KEY = "planner_step_stop_cluster_role_history_family_group_competition_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION_KEY = "planner_step_stop_cluster_role_history_family_group_trend_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION_KEY = "planner_step_stop_cluster_role_reasoning_summary_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION_KEY = "planner_step_stop_cluster_role_reasoning_summary_family_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION_KEY = "planner_step_stop_cluster_role_reasoning_summary_family_group_citation";
    private static final String STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION_KEY = "planner_step_stop_cluster_role_reasoning_summary_family_trend_citation";
    private static final String STEP_TARGET_RATIONALE_KEY = "planner_step_target_rationale";
    private static final String STEP_METHOD_RATIONALE_KEY = "planner_step_method_rationale";
    private static final String STEP_STOP_RATIONALE_KEY = "planner_step_stop_rationale";

    private EpisodeState currentEpisode;
    private final Deque<StrategyEpisode> strategyEpisodes = new ArrayDeque<>();
    private final Map<String, StrategyPreference> strategyPreferences = new LinkedHashMap<>();

    public Optional<LearningEpisodeOutcome> recordTaskOutcome(
        CompanionTask task,
        boolean success,
        String outcomeKind,
        String detail,
        long gameTime,
        Optional<CompanionTask> nextTask
    ) {
        String episodeKey = this.currentEpisode != null && shouldAttachToCurrent(task, this.currentEpisode)
            ? this.currentEpisode.key()
            : deriveEpisodeKey(task);
        if (episodeKey.isBlank() && this.currentEpisode != null && shouldAttachToCurrent(task, this.currentEpisode)) {
            episodeKey = this.currentEpisode.key();
        }
        if (episodeKey.isBlank()) {
            return Optional.empty();
        }

        if (this.currentEpisode == null) {
            this.currentEpisode = EpisodeState.create(episodeKey, deriveTarget(task), gameTime);
        } else if (!this.currentEpisode.key().equals(episodeKey)) {
            this.currentEpisode = EpisodeState.create(episodeKey, deriveTarget(task), gameTime);
        }

        this.currentEpisode = this.currentEpisode.record(task, success, outcomeKind, detail, gameTime, deriveTarget(task));

        String nextEpisodeKey = nextTask.isPresent() && shouldAttachToCurrent(nextTask.get(), this.currentEpisode)
            ? this.currentEpisode.key()
            : nextTask.map(this::deriveEpisodeKey).orElse("");
        if (nextEpisodeKey.isBlank() && nextTask.isPresent() && shouldAttachToCurrent(nextTask.get(), this.currentEpisode)) {
            nextEpisodeKey = this.currentEpisode.key();
        }
        if (nextTask.isPresent() && this.currentEpisode.key().equals(nextEpisodeKey)) {
            return Optional.empty();
        }

        LearningEpisodeOutcome outcome = this.currentEpisode.finish(gameTime, nextTask.isEmpty() ? "queue-idle" : "episode-switch");
        this.currentEpisode = null;
        return Optional.of(outcome);
    }

    public void writeNbt(NbtCompound nbt) {
        if (this.currentEpisode != null) {
            nbt.put(CURRENT_KEY, this.currentEpisode.toNbt());
        }
        NbtList strategyEpisodesNbt = new NbtList();
        this.strategyEpisodes.forEach(episode -> strategyEpisodesNbt.add(episode.toNbt()));
        nbt.put(STRATEGY_EPISODES_KEY, strategyEpisodesNbt);
    }

    public void readNbt(NbtCompound nbt) {
        this.currentEpisode = nbt.contains(CURRENT_KEY) ? EpisodeState.fromNbt(nbt.getCompound(CURRENT_KEY)) : null;
        this.strategyEpisodes.clear();
        this.strategyPreferences.clear();
        NbtList list = nbt.getList(STRATEGY_EPISODES_KEY, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            StrategyEpisode episode = StrategyEpisode.fromNbt(list.getCompound(i));
            this.strategyEpisodes.addLast(episode);
            applyEpisode(episode, 1);
        }
    }

    public void recordEpisodeResult(String strategy, boolean success, float reward) {
        String normalized = normalizeKey(strategy);
        if (normalized.isBlank()) {
            return;
        }
        StrategyEpisode episode = new StrategyEpisode(normalized, success, reward);
        this.strategyEpisodes.addLast(episode);
        applyEpisode(episode, 1);
        while (this.strategyEpisodes.size() > MAX_EPISODES) {
            StrategyEpisode removed = this.strategyEpisodes.removeFirst();
            applyEpisode(removed, -1);
        }
    }

    public String selectBestStrategy(List<String> availableStrategies) {
        if (availableStrategies == null || availableStrategies.isEmpty()) {
            return "";
        }
        List<String> normalized = availableStrategies.stream()
            .map(this::normalizeKey)
            .filter(value -> !value.isBlank())
            .distinct()
            .toList();
        if (normalized.isEmpty()) {
            return "";
        }
        return normalized.stream()
            .max(Comparator
                .comparingDouble(this::strategySelectionScore)
                .thenComparingInt(this::strategySelectionSamples)
                .thenComparing(Comparator.naturalOrder()))
            .orElse(normalized.getFirst());
    }

    private boolean shouldAttachToCurrent(CompanionTask task, EpisodeState current) {
        if (current == null || task == null) {
            return false;
        }
        return task.source().startsWith("gather-followup") && current.key().startsWith("gather_");
    }

    private String deriveEpisodeKey(CompanionTask task) {
        if (task == null) {
            return "";
        }
        String source = task.source() == null ? "" : task.source();
        String goal = task.goal() == null ? "" : task.goal();
        String target = deriveTarget(task);
        if (source.startsWith("gather-followup") && target.isBlank()) {
            return "";
        }
        if ((source.startsWith("gather-escalation") || source.startsWith("gather-followup") || "gathering_resources".equals(goal))
            && !target.isBlank()) {
            return "gather_" + normalizeKey(target);
        }
        if (("exploration_navigation".equals(goal) || "EXPLORE_AREA".equals(task.actionId()) || "LEAD_WAY".equals(task.actionId()))
            && !target.isBlank()) {
            return "explore_" + normalizeKey(target);
        }
        if (("PREPARE_FARMLAND".equals(task.actionId()) || "PLANT_CROPS".equals(task.actionId()) || "HARVEST_RIPE_CROPS".equals(task.actionId()))
            && !target.isBlank()) {
            return "farm_" + normalizeKey(target);
        }
        return switch (task.actionId()) {
            case "DELIVER_ITEMS_TO_PLAYER" -> "inventory_deliver_to_owner";
            case "STORE_ITEMS_IN_CONTAINER" -> "inventory_store_in_container";
            default -> "";
        };
    }

    private String deriveTarget(CompanionTask task) {
        if (task == null) {
            return "";
        }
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
        return switch (task.actionId()) {
            case "DELIVER_ITEMS_TO_PLAYER" -> "deliver_to_owner";
            case "STORE_ITEMS_IN_CONTAINER" -> "store_in_container";
            default -> "";
        };
    }

    private String normalizeKey(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
        normalized = NON_ALPHANUMERIC.matcher(normalized).replaceAll("_");
        return normalized.replaceAll("_+", "_").replaceAll("^_|_$", "");
    }

    private void applyEpisode(StrategyEpisode episode, int direction) {
        if (episode == null || direction == 0) {
            return;
        }
        StrategyPreference current = this.strategyPreferences.getOrDefault(episode.strategy(), StrategyPreference.empty());
        StrategyPreference updated = current.applyEpisode(episode, direction);
        if (updated.sampleCount() <= 0) {
            this.strategyPreferences.remove(episode.strategy());
            return;
        }
        this.strategyPreferences.put(episode.strategy(), updated);
    }

    private double strategySelectionScore(String strategy) {
        StrategyPreference preference = this.strategyPreferences.get(strategy);
        if (preference == null) {
            return EXPLORATION_RATE;
        }
        if (preference.sampleCount() < MIN_EPISODES_FOR_SELECTION) {
            return EXPLORATION_RATE + preference.averageReward() * EXPLORATION_RATE;
        }
        return preference.successRate() * (1.0D - EXPLORATION_RATE)
            + (EXPLORATION_RATE / Math.max(1, preference.sampleCount()))
            + preference.averageReward() * EXPLORATION_RATE;
    }

    private int strategySelectionSamples(String strategy) {
        return this.strategyPreferences.getOrDefault(strategy, StrategyPreference.empty()).sampleCount();
    }

    private static int readPlannerStepIndex(CompanionTask task) {
        if (task == null || !task.params().has("planner_step_index")) {
            return 1;
        }
        try {
            return Math.max(1, task.params().get("planner_step_index").getAsInt());
        } catch (RuntimeException ignored) {
            return 1;
        }
    }

    private static String readPlannerStepArgSignature(CompanionTask task) {
        if (task == null || !task.params().has("planner_step_arg_signature")) {
            return "";
        }
        try {
            return task.params().get("planner_step_arg_signature").getAsString();
        } catch (RuntimeException ignored) {
            return "";
        }
    }

    private static List<String> readPlannerStepMemoryCitations(CompanionTask task) {
        return readPlannerCitationArray(task, STEP_MEMORY_CITATIONS_KEY);
    }

    private static List<String> readPlannerStepClusterCitations(CompanionTask task) {
        return readPlannerCitationArray(task, STEP_CLUSTER_CITATIONS_KEY);
    }

    private static List<String> readPlannerTargetMemoryCitations(CompanionTask task) {
        return readPlannerCitationArray(task, STEP_TARGET_MEMORY_CITATIONS_KEY);
    }

    private static List<String> readPlannerTargetClusterCitations(CompanionTask task) {
        return readPlannerCitationArray(task, STEP_TARGET_CLUSTER_CITATIONS_KEY);
    }

    private static List<String> readPlannerMethodMemoryCitations(CompanionTask task) {
        return readPlannerCitationArray(task, STEP_METHOD_MEMORY_CITATIONS_KEY);
    }

    private static List<String> readPlannerMethodClusterCitations(CompanionTask task) {
        return readPlannerCitationArray(task, STEP_METHOD_CLUSTER_CITATIONS_KEY);
    }

    private static List<String> readPlannerStopMemoryCitations(CompanionTask task) {
        return readPlannerCitationArray(task, STEP_STOP_MEMORY_CITATIONS_KEY);
    }

    private static List<String> readPlannerStopClusterCitations(CompanionTask task) {
        return readPlannerCitationArray(task, STEP_STOP_CLUSTER_CITATIONS_KEY);
    }

    private static String readPlannerSelectedClusterCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_SELECTED_CLUSTER_CITATION_KEY);
    }

    private static String readPlannerClusterEvidenceCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_EVIDENCE_CITATION_KEY);
    }

    private static String readPlannerClusterEvidenceMotifCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_EVIDENCE_MOTIF_CITATION_KEY);
    }

    private static String readPlannerClusterRoleHistoryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_HISTORY_CITATION_KEY);
    }

    private static String readPlannerClusterRoleHistoryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION_KEY);
    }

    private static String readPlannerClusterRoleHistoryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION_KEY);
    }

    private static String readPlannerClusterRoleHistoryFamilyGroupCompetitionCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION_KEY);
    }

    private static String readPlannerClusterRoleHistoryFamilyGroupTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION_KEY);
    }

    private static String readPlannerClusterRoleReasoningSummaryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION_KEY);
    }

    private static String readPlannerClusterRoleReasoningSummaryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION_KEY);
    }

    private static String readPlannerClusterRoleReasoningSummaryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION_KEY);
    }

    private static String readPlannerClusterRoleReasoningSummaryFamilyTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION_KEY);
    }

    private static String readPlannerSelectedTargetClusterCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_SELECTED_TARGET_CLUSTER_CITATION_KEY);
    }

    private static String readPlannerTargetClusterEvidenceCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_EVIDENCE_CITATION_KEY);
    }

    private static String readPlannerTargetClusterEvidenceMotifCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_EVIDENCE_MOTIF_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleHistoryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_HISTORY_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleHistoryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleHistoryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleHistoryFamilyGroupCompetitionCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleHistoryFamilyGroupTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleReasoningSummaryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleReasoningSummaryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleReasoningSummaryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION_KEY);
    }

    private static String readPlannerTargetClusterRoleReasoningSummaryFamilyTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION_KEY);
    }

    private static String readPlannerSelectedMethodClusterCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_SELECTED_METHOD_CLUSTER_CITATION_KEY);
    }

    private static String readPlannerMethodClusterEvidenceCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_EVIDENCE_CITATION_KEY);
    }

    private static String readPlannerMethodClusterEvidenceMotifCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_EVIDENCE_MOTIF_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleHistoryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_HISTORY_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleHistoryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleHistoryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleHistoryFamilyGroupCompetitionCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleHistoryFamilyGroupTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleReasoningSummaryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleReasoningSummaryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleReasoningSummaryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION_KEY);
    }

    private static String readPlannerMethodClusterRoleReasoningSummaryFamilyTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION_KEY);
    }

    private static String readPlannerSelectedStopClusterCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_SELECTED_STOP_CLUSTER_CITATION_KEY);
    }

    private static String readPlannerStopClusterEvidenceCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_EVIDENCE_CITATION_KEY);
    }

    private static String readPlannerStopClusterEvidenceMotifCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_EVIDENCE_MOTIF_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleHistoryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_HISTORY_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleHistoryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleHistoryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleHistoryFamilyGroupCompetitionCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleHistoryFamilyGroupTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleReasoningSummaryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleReasoningSummaryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleReasoningSummaryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION_KEY);
    }

    private static String readPlannerStopClusterRoleReasoningSummaryFamilyTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION_KEY);
    }

    private static String readPlannerRoleRationale(CompanionTask task, String key) {
        if (task == null || !task.params().has(key)) {
            return "";
        }
        try {
            return task.params().get(key).getAsString();
        } catch (RuntimeException ignored) {
            return "";
        }
    }

    private static List<String> readPlannerCitationArray(CompanionTask task, String key) {
        if (task == null || !task.params().has(key) || !task.params().get(key).isJsonArray()) {
            return List.of();
        }
        java.util.ArrayList<String> citations = new java.util.ArrayList<>();
        task.params().getAsJsonArray(key).forEach(element -> {
            if (element != null && !element.isJsonNull()) {
                String value = element.getAsString();
                if (value != null && !value.isBlank() && !citations.contains(value)) {
                    citations.add(value);
                }
            }
        });
        return List.copyOf(citations);
    }

    private record StrategyEpisode(String strategy, boolean success, float reward) {
        private static final String STRATEGY_KEY = "Strategy";
        private static final String SUCCESS_KEY = "Success";
        private static final String REWARD_KEY = "Reward";

        private NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString(STRATEGY_KEY, this.strategy);
            nbt.putBoolean(SUCCESS_KEY, this.success);
            nbt.putFloat(REWARD_KEY, this.reward);
            return nbt;
        }

        private static StrategyEpisode fromNbt(NbtCompound nbt) {
            return new StrategyEpisode(
                nbt.getString(STRATEGY_KEY).toLowerCase(Locale.ROOT),
                nbt.getBoolean(SUCCESS_KEY),
                nbt.getFloat(REWARD_KEY)
            );
        }
    }

    private record StrategyPreference(int successCount, int failureCount, float rewardTotal, int sampleCount) {
        private static StrategyPreference empty() {
            return new StrategyPreference(0, 0, 0.0F, 0);
        }

        private StrategyPreference applyEpisode(StrategyEpisode episode, int direction) {
            int successes = Math.max(0, this.successCount + (episode.success() ? direction : 0));
            int failures = Math.max(0, this.failureCount + (episode.success() ? 0 : direction));
            int samples = Math.max(0, this.sampleCount + direction);
            float rewards = this.rewardTotal + episode.reward() * direction;
            if (samples == 0) {
                return empty();
            }
            return new StrategyPreference(successes, failures, rewards, samples);
        }

        private double successRate() {
            return this.sampleCount <= 0 ? 0.0D : (double) this.successCount / this.sampleCount;
        }

        private double averageReward() {
            return this.sampleCount <= 0 ? 0.0D : this.rewardTotal / this.sampleCount;
        }
    }

    private record EpisodeState(
        String key,
        String target,
        long startedAt,
        long updatedAt,
        int successCount,
        int failureCount,
        String lastActionId,
        int lastStepIndex,
        String lastStepArgSignature,
        List<String> lastStepMemoryCitations,
        List<String> lastStepClusterCitations,
        String lastStepSelectedClusterCitation,
        String lastStepClusterEvidenceCitation,
        String lastStepClusterEvidenceMotifCitation,
        String lastStepClusterRoleHistoryCitation,
        String lastStepClusterRoleHistoryFamilyCitation,
        String lastStepClusterRoleHistoryFamilyGroupCitation,
        String lastStepClusterRoleHistoryFamilyGroupCompetitionCitation,
        String lastStepClusterRoleHistoryFamilyGroupTrendCitation,
        String lastStepClusterRoleReasoningSummaryCitation,
        String lastStepClusterRoleReasoningSummaryFamilyCitation,
        String lastStepClusterRoleReasoningSummaryFamilyGroupCitation,
        String lastStepClusterRoleReasoningSummaryFamilyTrendCitation,
        List<String> lastStepTargetMemoryCitations,
        List<String> lastStepTargetClusterCitations,
        String lastStepSelectedTargetClusterCitation,
        String lastStepTargetClusterEvidenceCitation,
        String lastStepTargetClusterEvidenceMotifCitation,
        String lastStepTargetClusterRoleHistoryCitation,
        String lastStepTargetClusterRoleHistoryFamilyCitation,
        String lastStepTargetClusterRoleHistoryFamilyGroupCitation,
        String lastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation,
        String lastStepTargetClusterRoleHistoryFamilyGroupTrendCitation,
        String lastStepTargetClusterRoleReasoningSummaryCitation,
        String lastStepTargetClusterRoleReasoningSummaryFamilyCitation,
        String lastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation,
        String lastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation,
        List<String> lastStepMethodMemoryCitations,
        List<String> lastStepMethodClusterCitations,
        String lastStepSelectedMethodClusterCitation,
        String lastStepMethodClusterEvidenceCitation,
        String lastStepMethodClusterEvidenceMotifCitation,
        String lastStepMethodClusterRoleHistoryCitation,
        String lastStepMethodClusterRoleHistoryFamilyCitation,
        String lastStepMethodClusterRoleHistoryFamilyGroupCitation,
        String lastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation,
        String lastStepMethodClusterRoleHistoryFamilyGroupTrendCitation,
        String lastStepMethodClusterRoleReasoningSummaryCitation,
        String lastStepMethodClusterRoleReasoningSummaryFamilyCitation,
        String lastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation,
        String lastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation,
        List<String> lastStepStopConditionMemoryCitations,
        List<String> lastStepStopConditionClusterCitations,
        String lastStepSelectedStopConditionClusterCitation,
        String lastStepStopConditionClusterEvidenceCitation,
        String lastStepStopConditionClusterEvidenceMotifCitation,
        String lastStepStopConditionClusterRoleHistoryCitation,
        String lastStepStopConditionClusterRoleHistoryFamilyCitation,
        String lastStepStopConditionClusterRoleHistoryFamilyGroupCitation,
        String lastStepStopConditionClusterRoleHistoryFamilyGroupCompetitionCitation,
        String lastStepStopConditionClusterRoleHistoryFamilyGroupTrendCitation,
        String lastStepStopConditionClusterRoleReasoningSummaryCitation,
        String lastStepStopConditionClusterRoleReasoningSummaryFamilyCitation,
        String lastStepStopConditionClusterRoleReasoningSummaryFamilyGroupCitation,
        String lastStepStopConditionClusterRoleReasoningSummaryFamilyTrendCitation,
        String lastStepTargetRationale,
        String lastStepMethodRationale,
        String lastStepStopConditionRationale,
        String lastOutcomeKind,
        String lastDetail
    ) {
        private static final String KEY = "Key";
        private static final String TARGET = "Target";
        private static final String STARTED_AT = "StartedAt";
        private static final String UPDATED_AT = "UpdatedAt";
        private static final String SUCCESS_COUNT = "SuccessCount";
        private static final String FAILURE_COUNT = "FailureCount";
        private static final String LAST_ACTION_ID = "LastActionId";
        private static final String LAST_STEP_INDEX = "LastStepIndex";
        private static final String LAST_STEP_ARG_SIGNATURE = "LastStepArgSignature";
        private static final String LAST_STEP_MEMORY_CITATIONS = "LastStepMemoryCitations";
        private static final String LAST_STEP_CLUSTER_CITATIONS = "LastStepClusterCitations";
        private static final String LAST_STEP_SELECTED_CLUSTER_CITATION = "LastStepSelectedClusterCitation";
        private static final String LAST_STEP_CLUSTER_EVIDENCE_CITATION = "LastStepClusterEvidenceCitation";
        private static final String LAST_STEP_CLUSTER_EVIDENCE_MOTIF_CITATION = "LastStepClusterEvidenceMotifCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_HISTORY_CITATION = "LastStepClusterRoleHistoryCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION = "LastStepClusterRoleHistoryFamilyCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION = "LastStepClusterRoleHistoryFamilyGroupCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION = "LastStepClusterRoleHistoryFamilyGroupCompetitionCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION = "LastStepClusterRoleHistoryFamilyGroupTrendCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION = "LastStepClusterRoleReasoningSummaryCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION = "LastStepClusterRoleReasoningSummaryFamilyCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION = "LastStepClusterRoleReasoningSummaryFamilyGroupCitation";
        private static final String LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION = "LastStepClusterRoleReasoningSummaryFamilyTrendCitation";
        private static final String LAST_STEP_TARGET_MEMORY_CITATIONS = "LastStepTargetMemoryCitations";
        private static final String LAST_STEP_TARGET_CLUSTER_CITATIONS = "LastStepTargetClusterCitations";
        private static final String LAST_STEP_SELECTED_TARGET_CLUSTER_CITATION = "LastStepSelectedTargetClusterCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_EVIDENCE_CITATION = "LastStepTargetClusterEvidenceCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_EVIDENCE_MOTIF_CITATION = "LastStepTargetClusterEvidenceMotifCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_CITATION = "LastStepTargetClusterRoleHistoryCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_CITATION = "LastStepTargetClusterRoleHistoryFamilyCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION = "LastStepTargetClusterRoleHistoryFamilyGroupCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION = "LastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION = "LastStepTargetClusterRoleHistoryFamilyGroupTrendCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_CITATION = "LastStepTargetClusterRoleReasoningSummaryCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION = "LastStepTargetClusterRoleReasoningSummaryFamilyCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION = "LastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation";
        private static final String LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION = "LastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation";
        private static final String LAST_STEP_METHOD_MEMORY_CITATIONS = "LastStepMethodMemoryCitations";
        private static final String LAST_STEP_METHOD_CLUSTER_CITATIONS = "LastStepMethodClusterCitations";
        private static final String LAST_STEP_SELECTED_METHOD_CLUSTER_CITATION = "LastStepSelectedMethodClusterCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_EVIDENCE_CITATION = "LastStepMethodClusterEvidenceCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_EVIDENCE_MOTIF_CITATION = "LastStepMethodClusterEvidenceMotifCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_CITATION = "LastStepMethodClusterRoleHistoryCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_CITATION = "LastStepMethodClusterRoleHistoryFamilyCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION = "LastStepMethodClusterRoleHistoryFamilyGroupCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION = "LastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION = "LastStepMethodClusterRoleHistoryFamilyGroupTrendCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_CITATION = "LastStepMethodClusterRoleReasoningSummaryCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION = "LastStepMethodClusterRoleReasoningSummaryFamilyCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION = "LastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation";
        private static final String LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION = "LastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation";
        private static final String LAST_STEP_STOP_MEMORY_CITATIONS = "LastStepStopMemoryCitations";
        private static final String LAST_STEP_STOP_CLUSTER_CITATIONS = "LastStepStopClusterCitations";
        private static final String LAST_STEP_SELECTED_STOP_CLUSTER_CITATION = "LastStepSelectedStopClusterCitation";
        private static final String LAST_STEP_STOP_CLUSTER_EVIDENCE_CITATION = "LastStepStopClusterEvidenceCitation";
        private static final String LAST_STEP_STOP_CLUSTER_EVIDENCE_MOTIF_CITATION = "LastStepStopClusterEvidenceMotifCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_CITATION = "LastStepStopClusterRoleHistoryCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION = "LastStepStopClusterRoleHistoryFamilyCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION = "LastStepStopClusterRoleHistoryFamilyGroupCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION = "LastStepStopClusterRoleHistoryFamilyGroupCompetitionCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION = "LastStepStopClusterRoleHistoryFamilyGroupTrendCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION = "LastStepStopClusterRoleReasoningSummaryCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION = "LastStepStopClusterRoleReasoningSummaryFamilyCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION = "LastStepStopClusterRoleReasoningSummaryFamilyGroupCitation";
        private static final String LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION = "LastStepStopClusterRoleReasoningSummaryFamilyTrendCitation";
        private static final String LAST_STEP_TARGET_RATIONALE = "LastStepTargetRationale";
        private static final String LAST_STEP_METHOD_RATIONALE = "LastStepMethodRationale";
        private static final String LAST_STEP_STOP_RATIONALE = "LastStepStopRationale";
        private static final String LAST_OUTCOME_KIND = "LastOutcomeKind";
        private static final String LAST_DETAIL = "LastDetail";

        private static EpisodeState create(String key, String target, long gameTime) {
            return new EpisodeState(
                key,
                target == null ? "" : target,
                gameTime,
                gameTime,
                0,
                0,
                "",
                1,
                "",
                List.of(),
                List.of(),
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                List.of(),
                List.of(),
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                List.of(),
                List.of(),
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                List.of(),
                List.of(),
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                "",
                ""
            );
        }

        private EpisodeState record(CompanionTask task, boolean success, String outcomeKind, String detail, long gameTime, String fallbackTarget) {
            return new EpisodeState(
                this.key,
                this.target.isBlank() ? fallbackTarget : this.target,
                this.startedAt,
                gameTime,
                this.successCount + (success ? 1 : 0),
                this.failureCount + (success ? 0 : 1),
                task == null || task.actionId() == null ? "" : task.actionId(),
                readPlannerStepIndex(task),
                readPlannerStepArgSignature(task),
                readPlannerStepMemoryCitations(task),
                readPlannerStepClusterCitations(task),
                readPlannerSelectedClusterCitation(task),
                readPlannerClusterEvidenceCitation(task),
                readPlannerClusterEvidenceMotifCitation(task),
                readPlannerClusterRoleHistoryCitation(task),
                readPlannerClusterRoleHistoryFamilyCitation(task),
                readPlannerClusterRoleHistoryFamilyGroupCitation(task),
                readPlannerClusterRoleHistoryFamilyGroupCompetitionCitation(task),
                readPlannerClusterRoleHistoryFamilyGroupTrendCitation(task),
                readPlannerClusterRoleReasoningSummaryCitation(task),
                readPlannerClusterRoleReasoningSummaryFamilyCitation(task),
                readPlannerClusterRoleReasoningSummaryFamilyGroupCitation(task),
                readPlannerClusterRoleReasoningSummaryFamilyTrendCitation(task),
                readPlannerTargetMemoryCitations(task),
                readPlannerTargetClusterCitations(task),
                readPlannerSelectedTargetClusterCitation(task),
                readPlannerTargetClusterEvidenceCitation(task),
                readPlannerTargetClusterEvidenceMotifCitation(task),
                readPlannerTargetClusterRoleHistoryCitation(task),
                readPlannerTargetClusterRoleHistoryFamilyCitation(task),
                readPlannerTargetClusterRoleHistoryFamilyGroupCitation(task),
                readPlannerTargetClusterRoleHistoryFamilyGroupCompetitionCitation(task),
                readPlannerTargetClusterRoleHistoryFamilyGroupTrendCitation(task),
                readPlannerTargetClusterRoleReasoningSummaryCitation(task),
                readPlannerTargetClusterRoleReasoningSummaryFamilyCitation(task),
                readPlannerTargetClusterRoleReasoningSummaryFamilyGroupCitation(task),
                readPlannerTargetClusterRoleReasoningSummaryFamilyTrendCitation(task),
                readPlannerMethodMemoryCitations(task),
                readPlannerMethodClusterCitations(task),
                readPlannerSelectedMethodClusterCitation(task),
                readPlannerMethodClusterEvidenceCitation(task),
                readPlannerMethodClusterEvidenceMotifCitation(task),
                readPlannerMethodClusterRoleHistoryCitation(task),
                readPlannerMethodClusterRoleHistoryFamilyCitation(task),
                readPlannerMethodClusterRoleHistoryFamilyGroupCitation(task),
                readPlannerMethodClusterRoleHistoryFamilyGroupCompetitionCitation(task),
                readPlannerMethodClusterRoleHistoryFamilyGroupTrendCitation(task),
                readPlannerMethodClusterRoleReasoningSummaryCitation(task),
                readPlannerMethodClusterRoleReasoningSummaryFamilyCitation(task),
                readPlannerMethodClusterRoleReasoningSummaryFamilyGroupCitation(task),
                readPlannerMethodClusterRoleReasoningSummaryFamilyTrendCitation(task),
                readPlannerStopMemoryCitations(task),
                readPlannerStopClusterCitations(task),
                readPlannerSelectedStopClusterCitation(task),
                readPlannerStopClusterEvidenceCitation(task),
                readPlannerStopClusterEvidenceMotifCitation(task),
                readPlannerStopClusterRoleHistoryCitation(task),
                readPlannerStopClusterRoleHistoryFamilyCitation(task),
                readPlannerStopClusterRoleHistoryFamilyGroupCitation(task),
                readPlannerStopClusterRoleHistoryFamilyGroupCompetitionCitation(task),
                readPlannerStopClusterRoleHistoryFamilyGroupTrendCitation(task),
                readPlannerStopClusterRoleReasoningSummaryCitation(task),
                readPlannerStopClusterRoleReasoningSummaryFamilyCitation(task),
                readPlannerStopClusterRoleReasoningSummaryFamilyGroupCitation(task),
                readPlannerStopClusterRoleReasoningSummaryFamilyTrendCitation(task),
                readPlannerRoleRationale(task, STEP_TARGET_RATIONALE_KEY),
                readPlannerRoleRationale(task, STEP_METHOD_RATIONALE_KEY),
                readPlannerRoleRationale(task, STEP_STOP_RATIONALE_KEY),
                outcomeKind == null ? "" : outcomeKind,
                detail == null ? "" : detail
            );
        }

        private LearningEpisodeOutcome finish(long gameTime, String reason) {
            boolean success = this.successCount > 0 && this.successCount >= this.failureCount;
            return new LearningEpisodeOutcome(
                this.key,
                this.target,
                success,
                this.successCount,
                this.failureCount,
                Math.max(0L, gameTime - this.startedAt),
                this.lastActionId,
                this.lastStepIndex,
                this.lastStepArgSignature,
                this.lastStepMemoryCitations,
                this.lastStepClusterCitations,
                this.lastStepSelectedClusterCitation,
                this.lastStepClusterEvidenceCitation,
                this.lastStepClusterEvidenceMotifCitation,
                this.lastStepClusterRoleHistoryCitation,
                this.lastStepClusterRoleHistoryFamilyCitation,
                this.lastStepClusterRoleHistoryFamilyGroupCitation,
                this.lastStepClusterRoleHistoryFamilyGroupCompetitionCitation,
                this.lastStepClusterRoleHistoryFamilyGroupTrendCitation,
                this.lastStepClusterRoleReasoningSummaryCitation,
                this.lastStepClusterRoleReasoningSummaryFamilyCitation,
                this.lastStepClusterRoleReasoningSummaryFamilyGroupCitation,
                this.lastStepClusterRoleReasoningSummaryFamilyTrendCitation,
                this.lastStepTargetMemoryCitations,
                this.lastStepTargetClusterCitations,
                this.lastStepSelectedTargetClusterCitation,
                this.lastStepTargetClusterEvidenceCitation,
                this.lastStepTargetClusterEvidenceMotifCitation,
                this.lastStepTargetClusterRoleHistoryCitation,
                this.lastStepTargetClusterRoleHistoryFamilyCitation,
                this.lastStepTargetClusterRoleHistoryFamilyGroupCitation,
                this.lastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation,
                this.lastStepTargetClusterRoleHistoryFamilyGroupTrendCitation,
                this.lastStepTargetClusterRoleReasoningSummaryCitation,
                this.lastStepTargetClusterRoleReasoningSummaryFamilyCitation,
                this.lastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation,
                this.lastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation,
                this.lastStepMethodMemoryCitations,
                this.lastStepMethodClusterCitations,
                this.lastStepSelectedMethodClusterCitation,
                this.lastStepMethodClusterEvidenceCitation,
                this.lastStepMethodClusterEvidenceMotifCitation,
                this.lastStepMethodClusterRoleHistoryCitation,
                this.lastStepMethodClusterRoleHistoryFamilyCitation,
                this.lastStepMethodClusterRoleHistoryFamilyGroupCitation,
                this.lastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation,
                this.lastStepMethodClusterRoleHistoryFamilyGroupTrendCitation,
                this.lastStepMethodClusterRoleReasoningSummaryCitation,
                this.lastStepMethodClusterRoleReasoningSummaryFamilyCitation,
                this.lastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation,
                this.lastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation,
                this.lastStepStopConditionMemoryCitations,
                this.lastStepStopConditionClusterCitations,
                this.lastStepSelectedStopConditionClusterCitation,
                this.lastStepStopConditionClusterEvidenceCitation,
                this.lastStepStopConditionClusterEvidenceMotifCitation,
                this.lastStepStopConditionClusterRoleHistoryCitation,
                this.lastStepStopConditionClusterRoleHistoryFamilyCitation,
                this.lastStepStopConditionClusterRoleHistoryFamilyGroupCitation,
                this.lastStepStopConditionClusterRoleHistoryFamilyGroupCompetitionCitation,
                this.lastStepStopConditionClusterRoleHistoryFamilyGroupTrendCitation,
                this.lastStepStopConditionClusterRoleReasoningSummaryCitation,
                this.lastStepStopConditionClusterRoleReasoningSummaryFamilyCitation,
                this.lastStepStopConditionClusterRoleReasoningSummaryFamilyGroupCitation,
                this.lastStepStopConditionClusterRoleReasoningSummaryFamilyTrendCitation,
                this.lastStepTargetRationale,
                this.lastStepMethodRationale,
                this.lastStepStopConditionRationale,
                this.lastOutcomeKind,
                this.lastDetail,
                reason
            );
        }

        private NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString(KEY, this.key);
            nbt.putString(TARGET, this.target);
            nbt.putLong(STARTED_AT, this.startedAt);
            nbt.putLong(UPDATED_AT, this.updatedAt);
            nbt.putInt(SUCCESS_COUNT, this.successCount);
            nbt.putInt(FAILURE_COUNT, this.failureCount);
            nbt.putString(LAST_ACTION_ID, this.lastActionId);
            nbt.putInt(LAST_STEP_INDEX, this.lastStepIndex);
            nbt.putString(LAST_STEP_ARG_SIGNATURE, this.lastStepArgSignature);
            NbtCompound allCitations = new NbtCompound();
            writeMemoryCitationList(allCitations, "All", this.lastStepMemoryCitations);
            nbt.put(LAST_STEP_MEMORY_CITATIONS, allCitations);
            NbtCompound clusterCitations = new NbtCompound();
            writeMemoryCitationList(clusterCitations, "Cluster", this.lastStepClusterCitations);
            nbt.put(LAST_STEP_CLUSTER_CITATIONS, clusterCitations);
            nbt.putString(LAST_STEP_SELECTED_CLUSTER_CITATION, this.lastStepSelectedClusterCitation);
            nbt.putString(LAST_STEP_CLUSTER_EVIDENCE_CITATION, this.lastStepClusterEvidenceCitation);
            nbt.putString(LAST_STEP_CLUSTER_EVIDENCE_MOTIF_CITATION, this.lastStepClusterEvidenceMotifCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_HISTORY_CITATION, this.lastStepClusterRoleHistoryCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION, this.lastStepClusterRoleHistoryFamilyCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION, this.lastStepClusterRoleHistoryFamilyGroupCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION, this.lastStepClusterRoleHistoryFamilyGroupCompetitionCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION, this.lastStepClusterRoleHistoryFamilyGroupTrendCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION, this.lastStepClusterRoleReasoningSummaryCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION, this.lastStepClusterRoleReasoningSummaryFamilyCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION, this.lastStepClusterRoleReasoningSummaryFamilyGroupCitation);
            nbt.putString(LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION, this.lastStepClusterRoleReasoningSummaryFamilyTrendCitation);
            NbtCompound targetCitations = new NbtCompound();
            writeMemoryCitationList(targetCitations, "Target", this.lastStepTargetMemoryCitations);
            nbt.put(LAST_STEP_TARGET_MEMORY_CITATIONS, targetCitations);
            NbtCompound targetClusterCitations = new NbtCompound();
            writeMemoryCitationList(targetClusterCitations, "TargetCluster", this.lastStepTargetClusterCitations);
            nbt.put(LAST_STEP_TARGET_CLUSTER_CITATIONS, targetClusterCitations);
            nbt.putString(LAST_STEP_SELECTED_TARGET_CLUSTER_CITATION, this.lastStepSelectedTargetClusterCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_EVIDENCE_CITATION, this.lastStepTargetClusterEvidenceCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_EVIDENCE_MOTIF_CITATION, this.lastStepTargetClusterEvidenceMotifCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_CITATION, this.lastStepTargetClusterRoleHistoryCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_CITATION, this.lastStepTargetClusterRoleHistoryFamilyCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION, this.lastStepTargetClusterRoleHistoryFamilyGroupCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION, this.lastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION, this.lastStepTargetClusterRoleHistoryFamilyGroupTrendCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_CITATION, this.lastStepTargetClusterRoleReasoningSummaryCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION, this.lastStepTargetClusterRoleReasoningSummaryFamilyCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION, this.lastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation);
            nbt.putString(LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION, this.lastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation);
            NbtCompound methodCitations = new NbtCompound();
            writeMemoryCitationList(methodCitations, "Method", this.lastStepMethodMemoryCitations);
            nbt.put(LAST_STEP_METHOD_MEMORY_CITATIONS, methodCitations);
            NbtCompound methodClusterCitations = new NbtCompound();
            writeMemoryCitationList(methodClusterCitations, "MethodCluster", this.lastStepMethodClusterCitations);
            nbt.put(LAST_STEP_METHOD_CLUSTER_CITATIONS, methodClusterCitations);
            nbt.putString(LAST_STEP_SELECTED_METHOD_CLUSTER_CITATION, this.lastStepSelectedMethodClusterCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_EVIDENCE_CITATION, this.lastStepMethodClusterEvidenceCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_EVIDENCE_MOTIF_CITATION, this.lastStepMethodClusterEvidenceMotifCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_CITATION, this.lastStepMethodClusterRoleHistoryCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_CITATION, this.lastStepMethodClusterRoleHistoryFamilyCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION, this.lastStepMethodClusterRoleHistoryFamilyGroupCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION, this.lastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION, this.lastStepMethodClusterRoleHistoryFamilyGroupTrendCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_CITATION, this.lastStepMethodClusterRoleReasoningSummaryCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION, this.lastStepMethodClusterRoleReasoningSummaryFamilyCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION, this.lastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation);
            nbt.putString(LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION, this.lastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation);
            NbtCompound stopCitations = new NbtCompound();
            writeMemoryCitationList(stopCitations, "Stop", this.lastStepStopConditionMemoryCitations);
            nbt.put(LAST_STEP_STOP_MEMORY_CITATIONS, stopCitations);
            NbtCompound stopClusterCitations = new NbtCompound();
            writeMemoryCitationList(stopClusterCitations, "StopCluster", this.lastStepStopConditionClusterCitations);
            nbt.put(LAST_STEP_STOP_CLUSTER_CITATIONS, stopClusterCitations);
            nbt.putString(LAST_STEP_SELECTED_STOP_CLUSTER_CITATION, this.lastStepSelectedStopConditionClusterCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_EVIDENCE_CITATION, this.lastStepStopConditionClusterEvidenceCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_EVIDENCE_MOTIF_CITATION, this.lastStepStopConditionClusterEvidenceMotifCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_CITATION, this.lastStepStopConditionClusterRoleHistoryCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION, this.lastStepStopConditionClusterRoleHistoryFamilyCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION, this.lastStepStopConditionClusterRoleHistoryFamilyGroupCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION, this.lastStepStopConditionClusterRoleHistoryFamilyGroupCompetitionCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION, this.lastStepStopConditionClusterRoleHistoryFamilyGroupTrendCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION, this.lastStepStopConditionClusterRoleReasoningSummaryCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION, this.lastStepStopConditionClusterRoleReasoningSummaryFamilyCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION, this.lastStepStopConditionClusterRoleReasoningSummaryFamilyGroupCitation);
            nbt.putString(LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION, this.lastStepStopConditionClusterRoleReasoningSummaryFamilyTrendCitation);
            nbt.putString(LAST_STEP_TARGET_RATIONALE, this.lastStepTargetRationale);
            nbt.putString(LAST_STEP_METHOD_RATIONALE, this.lastStepMethodRationale);
            nbt.putString(LAST_STEP_STOP_RATIONALE, this.lastStepStopConditionRationale);
            nbt.putString(LAST_OUTCOME_KIND, this.lastOutcomeKind);
            nbt.putString(LAST_DETAIL, this.lastDetail);
            return nbt;
        }

        private static EpisodeState fromNbt(NbtCompound nbt) {
            return new EpisodeState(
                nbt.getString(KEY),
                nbt.getString(TARGET),
                nbt.getLong(STARTED_AT),
                nbt.getLong(UPDATED_AT),
                nbt.getInt(SUCCESS_COUNT),
                nbt.getInt(FAILURE_COUNT),
                nbt.getString(LAST_ACTION_ID),
                nbt.getInt(LAST_STEP_INDEX),
                nbt.getString(LAST_STEP_ARG_SIGNATURE),
                readMemoryCitationList(nbt.getCompound(LAST_STEP_MEMORY_CITATIONS)),
                readMemoryCitationList(nbt.getCompound(LAST_STEP_CLUSTER_CITATIONS), "Cluster"),
                nbt.getString(LAST_STEP_SELECTED_CLUSTER_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_EVIDENCE_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_EVIDENCE_MOTIF_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_HISTORY_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION),
                nbt.getString(LAST_STEP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION),
                readMemoryCitationList(nbt.getCompound(LAST_STEP_TARGET_MEMORY_CITATIONS), "Target"),
                readMemoryCitationList(nbt.getCompound(LAST_STEP_TARGET_CLUSTER_CITATIONS), "TargetCluster"),
                nbt.getString(LAST_STEP_SELECTED_TARGET_CLUSTER_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_EVIDENCE_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_EVIDENCE_MOTIF_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION),
                nbt.getString(LAST_STEP_TARGET_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION),
                readMemoryCitationList(nbt.getCompound(LAST_STEP_METHOD_MEMORY_CITATIONS), "Method"),
                readMemoryCitationList(nbt.getCompound(LAST_STEP_METHOD_CLUSTER_CITATIONS), "MethodCluster"),
                nbt.getString(LAST_STEP_SELECTED_METHOD_CLUSTER_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_EVIDENCE_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_EVIDENCE_MOTIF_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION),
                nbt.getString(LAST_STEP_METHOD_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION),
                readMemoryCitationList(nbt.getCompound(LAST_STEP_STOP_MEMORY_CITATIONS), "Stop"),
                readMemoryCitationList(nbt.getCompound(LAST_STEP_STOP_CLUSTER_CITATIONS), "StopCluster"),
                nbt.getString(LAST_STEP_SELECTED_STOP_CLUSTER_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_EVIDENCE_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_EVIDENCE_MOTIF_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_COMPETITION_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_HISTORY_FAMILY_GROUP_TREND_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_GROUP_CITATION),
                nbt.getString(LAST_STEP_STOP_CLUSTER_ROLE_REASONING_SUMMARY_FAMILY_TREND_CITATION),
                nbt.getString(LAST_STEP_TARGET_RATIONALE),
                nbt.getString(LAST_STEP_METHOD_RATIONALE),
                nbt.getString(LAST_STEP_STOP_RATIONALE),
                nbt.getString(LAST_OUTCOME_KIND),
                nbt.getString(LAST_DETAIL)
            );
        }

        private static void writeMemoryCitationList(NbtCompound nbt, String prefix, List<String> values) {
            nbt.putInt(prefix + "Size", values == null ? 0 : values.size());
            if (values == null) {
                return;
            }
            for (int i = 0; i < values.size(); i++) {
                nbt.putString(prefix + "Entry" + i, values.get(i));
            }
        }

        private static List<String> readMemoryCitationList(NbtCompound nbt) {
            return readMemoryCitationList(nbt, "All");
        }

        private static List<String> readMemoryCitationList(NbtCompound nbt, String prefix) {
            if (nbt == null || nbt.isEmpty()) {
                return List.of();
            }
            int size = Math.max(0, nbt.getInt(prefix + "Size"));
            java.util.ArrayList<String> citations = new java.util.ArrayList<>();
            for (int i = 0; i < size; i++) {
                String value = nbt.getString(prefix + "Entry" + i);
                if (!value.isBlank()) {
                    citations.add(value);
                }
            }
            return List.copyOf(citations);
        }
    }
}
