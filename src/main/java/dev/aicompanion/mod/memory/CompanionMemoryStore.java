package dev.aicompanion.mod.memory;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.learning.DemonstrationSample;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class CompanionMemoryStore {
    public List<String> retrievePlanningContext(CompanionEntity companion, int limit) {
        List<String> context = new ArrayList<>();
        appendLimited(context, retrieveSemanticPlanningContext(companion, Math.min(4, Math.max(1, limit))), limit);
        appendLimited(context, retrievePersistentClusterPlanningContext(companion, Math.max(1, limit / 3)), limit);
        appendLimited(context, retrieveRelevantPlanningContext(companion, Math.max(1, limit / 2)), limit);
        appendLimited(context, retrieveRecentPlanningContext(companion, limit), limit);
        return context;
    }

    public List<String> retrieveSemanticPlanningContext(CompanionEntity companion, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        List<String> context = new ArrayList<>();
        appendLimited(
            context,
            rankTypedSummariesWithLearnedBias(
                companion,
                companion.getPlayerPreferenceModel().summarizeSemanticPlanningHints(),
                "semantic",
                focus,
                Math.max(1, limit)
            ),
            limit
        );
        addIfPresent(
            context,
            summarizeSituationReflectionScores(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Situation reuse: "
        );
        addIfPresent(
            context,
            summarizeSituationReflectionScores(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Situation avoid: "
        );
        addIfPresent(
            context,
            summarizeSituationConceptScores(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Situation concepts: "
        );
        addIfPresent(
            context,
            summarizeSituationConceptScores(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Situation risks: "
        );
        addIfPresent(
            context,
            summarizeSemanticSituationReflections(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Semantic situation reflections: "
        );
        addIfPresent(
            context,
            summarizeSemanticSituationReflections(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Semantic situation cautions: "
        );
        addIfPresent(
            context,
            summarizeCauseAwareSituationMemories(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Cause-aware situation memory: "
        );
        addIfPresent(
            context,
            summarizeCauseAwareSituationMemories(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Cause-aware situation cautions: "
        );
        addIfPresent(
            context,
            summarizeSituationMotifMemories(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Situation motifs: "
        );
        addIfPresent(
            context,
            summarizeSituationMotifMemories(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Situation motif cautions: "
        );
        addIfPresent(
            context,
            summarizeSituationMotifEvidence(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Motif evidence memory: "
        );
        addIfPresent(
            context,
            summarizeSituationMotifEvidence(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Motif evidence cautions: "
        );
        addIfPresent(
            context,
            summarizePersistentMotifClusters(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Persistent motif clusters: "
        );
        addIfPresent(
            context,
            summarizePersistentMotifClusters(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Persistent motif cluster cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryClusters(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role history clusters: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryClusters(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role history cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryFamilies(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role history families: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryFamilies(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role history family cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryFamilyGroups(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role history family groups: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryFamilyGroups(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role history family group cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryFamilyGroupCompetitions(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role history family group competition: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryFamilyGroupCompetitions(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role history family group competition cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryFamilyGroupTrends(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role history family group trends: "
        );
        addIfPresent(
            context,
            summarizeRoleHistoryFamilyGroupTrends(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role history family group trend cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaries(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role reasoning summaries: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaryFamilies(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role reasoning summary families: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaryFamilyGroups(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role reasoning family groups: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaryFamilyGroupCompetitions(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role reasoning family-group competition: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaryFamilyTrends(companion.getMemorySystem().snapshotStrategyValues(), focus, true, 2),
            "Role reasoning family trends: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaries(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role reasoning cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaryFamilies(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role reasoning family cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaryFamilyGroups(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role reasoning family group cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaryFamilyGroupCompetitions(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role reasoning family-group competition cautions: "
        );
        addIfPresent(
            context,
            summarizeRoleReasoningSummaryFamilyTrends(companion.getMemorySystem().snapshotStrategyValues(), focus, false, 2),
            "Role reasoning family trend cautions: "
        );
        addIfPresent(
            context,
            summarizeMotifCauseWeights(companion.getMemorySystem().snapshot(), focus, true, 2),
            "Motif cause memory: "
        );
        addIfPresent(
            context,
            summarizeMotifCauseWeights(companion.getMemorySystem().snapshot(), focus, false, 2),
            "Motif cause cautions: "
        );
        addIfPresent(
            context,
            summarizeMotifCauseEvidence(companion.getMemorySystem().snapshot(), focus, true, 2),
            "Motif cause evidence: "
        );
        addIfPresent(
            context,
            summarizeMotifCauseEvidence(companion.getMemorySystem().snapshot(), focus, false, 2),
            "Motif cause evidence cautions: "
        );
        addIfPresent(
            context,
            summarizeMotifCauseExamples(companion.getMemorySystem().snapshot(), focus, true, 2),
            "Motif cause examples: "
        );
        addIfPresent(
            context,
            summarizeMotifCauseExamples(companion.getMemorySystem().snapshot(), focus, false, 2),
            "Motif cause example cautions: "
        );
        addIfPresent(
            context,
            summarizeMotifEpisodeBundles(companion.getMemorySystem().snapshot(), focus, true, 2),
            "Motif episode bundles: "
        );
        addIfPresent(
            context,
            summarizeMotifEpisodeBundles(companion.getMemorySystem().snapshot(), focus, false, 2),
            "Motif episode bundle cautions: "
        );
        addIfPresent(
            context,
            summarizeMotifConsequenceClusters(companion.getMemorySystem().snapshot(), focus, true, 2),
            "Motif consequence memory: "
        );
        addIfPresent(
            context,
            summarizeMotifConsequenceClusters(companion.getMemorySystem().snapshot(), focus, false, 2),
            "Motif consequence cautions: "
        );
        addIfPresent(
            context,
            summarizeMotifTraceMemories(companion.getMemorySystem().snapshot(), focus, true, 2),
            "Motif trace memory: "
        );
        addIfPresent(
            context,
            summarizeMotifTraceMemories(companion.getMemorySystem().snapshot(), focus, false, 2),
            "Motif trace cautions: "
        );
        addIfPresent(
            context,
            companion.getMemorySystem().summarizeTopStrategyValues(3, true, "inventory_", "gather_", "farm_", "explore_"),
            "Reusable strategies: "
        );
        addIfPresent(
            context,
            companion.getMemorySystem().summarizeTopStrategyValues(3, false, "inventory_", "gather_", "farm_", "explore_"),
            "Avoid strategies: "
        );
        return context.stream().limit(Math.max(1, limit)).toList();
    }

    public List<String> retrievePersistentClusterPlanningContext(CompanionEntity companion, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        List<PersistentMotifClusterSummary> clusters = collectPersistentClusterObjects(
            companion.getMemorySystem().snapshotStrategyValues(),
            focus,
            true,
            Math.max(1, limit)
        );
        if (clusters.isEmpty()) {
            return List.of();
        }
        return rankPersistentClusterObjects(companion, clusters, focus, Math.max(1, limit)).stream()
            .map(PersistentMotifClusterSummary::summary)
            .toList();
    }

    public String summarizeStructuredPersistentClusterContext(CompanionEntity companion, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        return rankPersistentClusterObjects(
            companion,
            collectPersistentClusterObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, limit)),
            focus,
            Math.max(1, limit)
        ).stream()
            .map(cluster -> structuredPersistentClusterContext(companion, cluster))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }


    public List<String> retrieveRelevantPlanningContext(CompanionEntity companion, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        List<String> context = new ArrayList<>();
        appendLimited(context, rankTypedSummariesWithLearnedBias(
            companion,
            companion.getMemorySystem().snapshot().stream().map(MemoryEvent::summary).toList(),
            "relevant",
            focus,
            Math.max(1, limit / 2)
        ), limit);
        appendLimited(
            context,
            rankTypedSummariesWithLearnedBias(
                companion,
                companion.getDemonstrationStore().summarizeRelevantPatterns(
                    focus.actionHint(),
                    focus.targetHint(),
                    focus.inventoryHint(),
                    focus.dangerScore(),
                    Math.max(1, limit / 2)
                ),
                "demo",
                focus,
                Math.max(1, limit / 2)
            ),
            limit
        );
        return context.stream().limit(Math.max(1, limit)).toList();
    }

    public List<String> retrieveRecentPlanningContext(CompanionEntity companion, int limit) {
        List<String> context = new ArrayList<>();
        appendLimited(context, companion.getMemorySystem().summarizeRecentPlannerTelemetry(Math.max(1, limit / 3)), limit);
        appendLimited(context, companion.getMemorySystem().summarizeRecentExplorationObservations(Math.max(1, limit / 3)), limit);
        appendLimited(context, companion.getMemorySystem().summarizeRecentTradeObservations(Math.max(1, limit / 3)), limit);
        appendLimited(context, companion.getMemorySystem().summarizeRecentActionFailures(Math.max(1, limit / 3)), limit);
        appendLimited(context, companion.getMemorySystem().summarizeRecentEvaluations(Math.max(1, limit / 3)), limit);
        String explorationTrend = companion.getMemorySystem().summarizeExplorationTargetTrend(3);
        String gatherTrend = companion.getMemorySystem().summarizeGatherResourceTrend(3);
        String farmingTrend = companion.getMemorySystem().summarizeFarmingTargetTrend(3);
        String episodeTrend = companion.getMemorySystem().summarizeEpisodeOutcomeTrend(3);
        String playerFeedbackTrend = companion.getMemorySystem().summarizePlayerFeedbackTrend(3);
        String strategyValueTrend = companion.getMemorySystem().summarizeStrategyValueTrend(3);
        String dialogueFrictionTrend = companion.getMemorySystem().summarizeDialogueFrictionTrend(3);
        addIfPresent(context, explorationTrend, "Exploration trends: ");
        addIfPresent(context, gatherTrend, "Gather trends: ");
        addIfPresent(context, farmingTrend, "Farming trends: ");
        addIfPresent(context, episodeTrend, "Episode trends: ");
        addIfPresent(context, playerFeedbackTrend, "Player feedback trends: ");
        addIfPresent(context, strategyValueTrend, "Strategy values: ");
        addIfPresent(context, dialogueFrictionTrend, "Dialogue friction trends: ");
        addIfPresent(context, companion.getPlayerPreferenceModel().summarizePreferences(), "Player preferences: ");
        appendLimited(context, companion.getMemorySystem().summarizeRecentPlayerFeedback(Math.max(1, limit / 3)), limit);
        appendLimited(context, companion.getMemorySystem().summarizeRecentDialogueFriction(Math.max(1, limit / 3)), limit);
        appendLimited(context, companion.getDemonstrationStore().summarizeTopPatterns(Math.max(1, limit / 3)), limit);
        return context.stream().limit(Math.max(1, limit)).toList();
    }


    public RetrievalBundle buildRetrievalBundle(
        CompanionEntity companion,
        List<String> semanticMemories,
        List<String> relevantMemories,
        List<String> recentMemories,
        List<String> learnedDemonstrations
    ) {
        PlanningFocus focus = derivePlanningFocus(companion);
        List<RetrievalComponent> components = new ArrayList<>();
        List<PersistentMotifClusterSummary> persistentClusters = rankPersistentClusterObjects(
            companion,
            collectPersistentClusterObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size())),
            focus,
            Math.max(1, semanticMemories.size())
        );
        components.addAll(buildRetrievalComponents(companion, "semantic", semanticMemories));
        components.addAll(buildPersistentClusterComponents(companion, persistentClusters));
        components.addAll(buildPersistentEvidenceMotifComponents(companion, persistentClusters));
        components.addAll(buildRoleHistoryClusterComponents(
            companion,
            collectRoleHistoryClusterObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleHistoryFamilyComponents(
            companion,
            collectRoleHistoryFamilyObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleHistoryFamilyGroupComponents(
            companion,
            collectRoleHistoryFamilyGroupObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleHistoryFamilyGroupCompetitionComponents(
            companion,
            collectRoleHistoryFamilyGroupCompetitionObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleHistoryFamilyGroupTrendComponents(
            companion,
            collectRoleHistoryFamilyGroupTrendObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleReasoningSummaryComponents(
            companion,
            collectRoleReasoningSummaryObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleReasoningSummaryFamilyComponents(
            companion,
            collectRoleReasoningSummaryFamilyObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleReasoningSummaryFamilyGroupComponents(
            companion,
            collectRoleReasoningSummaryFamilyGroupObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleReasoningSummaryFamilyGroupCompetitionComponents(
            companion,
            collectRoleReasoningSummaryFamilyGroupCompetitionObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRoleReasoningSummaryFamilyTrendComponents(
            companion,
            collectRoleReasoningSummaryFamilyTrendObjects(companion.getMemorySystem().snapshotStrategyValues(), focus, true, Math.max(1, semanticMemories.size()))
        ));
        components.addAll(buildRetrievalComponents(companion, "relevant", relevantMemories));
        components.addAll(buildRetrievalComponents(companion, "recent", recentMemories));
        components.addAll(buildRetrievalComponents(companion, "demo", learnedDemonstrations));
        String key = String.join("|",
            normalizeBundlePart(focus.actionHint(), "idle"),
            normalizeBundlePart(focus.targetHint(), "none"),
            normalizeBundlePart(focus.inventoryHint(), "none"),
            normalizeBundlePart(firstSummaryToken(semanticMemories), "semantic"),
            normalizeBundlePart(firstPersistentClusterToken(persistentClusters), "cluster"),
            normalizeBundlePart(firstSummaryToken(relevantMemories), "relevant"),
            normalizeBundlePart(firstSummaryToken(learnedDemonstrations), "demo")
        );
        double priorScore = companion.getMemorySystem().getStrategyValue(retrievalBundleScoreKey(key));
        String summary = "bundle=" + key
            + ", prior_score=" + String.format(java.util.Locale.ROOT, "%.2f", priorScore)
            + ", semantic=" + normalizeBundlePart(firstSummaryToken(semanticMemories), "-")
            + ", cluster=" + normalizeBundlePart(firstPersistentClusterToken(persistentClusters), "-")
            + ", relevant=" + normalizeBundlePart(firstSummaryToken(relevantMemories), "-")
            + ", recent=" + normalizeBundlePart(firstSummaryToken(recentMemories), "-")
            + ", demo=" + normalizeBundlePart(firstSummaryToken(learnedDemonstrations), "-");
        String componentPriorSummary = summarizeComponentPriors(components);
        return new RetrievalBundle(key, summary, priorScore, List.copyOf(components), componentPriorSummary);
    }

    public String summarizeStepScopedCitationPriors(CompanionEntity companion, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        if (focus.actionHint().isBlank() || focus.targetHint().isBlank() || focus.stepArgSignature().isBlank()) {
            return "";
        }
        String required = "_action_" + normalizeBundlePart(focus.actionHint(), "idle")
            + "_target_" + normalizeBundlePart(focus.targetHint(), "none")
            + "_step_" + Math.max(1, focus.stepIndex())
            + "_args_" + normalizeBundlePart(focus.stepArgSignature(), "none");
        return companion.getMemorySystem().summarizeTopStrategyValuesContaining(
            Math.max(1, limit),
            true,
            required,
            "retrieval_component_"
        );
    }

    public String summarizeStepRoleCitationPriors(CompanionEntity companion, String role, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        if (focus.actionHint().isBlank() || focus.targetHint().isBlank() || focus.stepArgSignature().isBlank()) {
            return "";
        }
        String required = "_action_" + normalizeBundlePart(focus.actionHint(), "idle")
            + "_target_" + normalizeBundlePart(focus.targetHint(), "none")
            + "_step_" + Math.max(1, focus.stepIndex())
            + "_args_" + normalizeBundlePart(focus.stepArgSignature(), "none")
            + "_role_" + normalizeBundlePart(role, "general");
        return companion.getMemorySystem().summarizeTopStrategyValuesContaining(
            Math.max(1, limit),
            true,
            required,
            "retrieval_component_"
        );
    }

    public String summarizeStepRoleRationalePriors(CompanionEntity companion, String role, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        if (focus.actionHint().isBlank() || focus.targetHint().isBlank() || focus.stepArgSignature().isBlank()) {
            return "";
        }
        String required = "_action_" + normalizeBundlePart(focus.actionHint(), "idle")
            + "_target_" + normalizeBundlePart(focus.targetHint(), "none")
            + "_step_" + Math.max(1, focus.stepIndex())
            + "_args_" + normalizeBundlePart(focus.stepArgSignature(), "none")
            + "_role_" + normalizeBundlePart(role, "general")
            + "_why_";
        return companion.getMemorySystem().snapshotStrategyValues().entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("retrieval_component_"))
            .filter(entry -> entry.getKey().contains(required))
            .filter(entry -> entry.getValue().averageScore() > 0.0D)
            .sorted(java.util.Comparator
                .comparingDouble((java.util.Map.Entry<String, StrategyValueStats> entry) -> -entry.getValue().averageScore())
                .thenComparing((java.util.Map.Entry<String, StrategyValueStats> entry) -> entry.getValue().sampleCount(), java.util.Comparator.reverseOrder())
                .thenComparing(java.util.Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> extractRoleRationaleLabel(entry.getKey()) + "=" + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue().averageScore()))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    public String summarizeStepRoleRationaleVerificationPriors(CompanionEntity companion, String role, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        if (focus.actionHint().isBlank() || focus.targetHint().isBlank() || focus.stepArgSignature().isBlank()) {
            return "";
        }
        String required = "_action_" + normalizeBundlePart(focus.actionHint(), "idle")
            + "_target_" + normalizeBundlePart(focus.targetHint(), "none")
            + "_step_" + Math.max(1, focus.stepIndex())
            + "_args_" + normalizeBundlePart(focus.stepArgSignature(), "none")
            + "_role_" + normalizeBundlePart(role, "general")
            + "_verified_why_";
        return companion.getMemorySystem().snapshotStrategyValues().entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("retrieval_component_"))
            .filter(entry -> entry.getKey().contains(required))
            .filter(entry -> entry.getValue().averageScore() > 0.0D)
            .sorted(java.util.Comparator
                .comparingDouble((java.util.Map.Entry<String, StrategyValueStats> entry) -> -entry.getValue().averageScore())
                .thenComparing((java.util.Map.Entry<String, StrategyValueStats> entry) -> entry.getValue().sampleCount(), java.util.Comparator.reverseOrder())
                .thenComparing(java.util.Map.Entry::getKey))
            .limit(Math.max(1, limit))
            .map(entry -> extractRoleRationaleLabel(entry.getKey()) + "=" + String.format(java.util.Locale.ROOT, "%.2f", entry.getValue().averageScore()))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    public String summarizeStepRoleWinningComponents(CompanionEntity companion, String role, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        if (focus.actionHint().isBlank() || focus.targetHint().isBlank() || focus.stepArgSignature().isBlank()) {
            return "";
        }
        String contextBucket = contextBucketForPlanningFocus(focus);
        String required = "_action_" + normalizeBundlePart(focus.actionHint(), "idle")
            + "_target_" + normalizeBundlePart(focus.targetHint(), "none")
            + "_step_" + Math.max(1, focus.stepIndex())
            + "_args_" + normalizeBundlePart(focus.stepArgSignature(), "none")
            + "_role_" + normalizeBundlePart(role, "general")
            + "_context_" + normalizeBundlePart(contextBucket, "general")
            + "_verified_why_";
        java.util.Map<String, WinnerSummary> winners = new java.util.LinkedHashMap<>();
        for (java.util.Map.Entry<String, StrategyValueStats> entry : companion.getMemorySystem().snapshotStrategyValues().entrySet()) {
            if (!entry.getKey().startsWith("retrieval_component_")
                || !entry.getKey().contains(required)
                || entry.getValue().averageScore() <= 0.0D) {
                continue;
            }
            String winnerKey = extractWinningComponentKey(entry.getKey());
            WinnerSummary candidate = new WinnerSummary(
                winnerKey,
                extractWinningComponentLabel(entry.getKey()),
                extractRoleRationaleLabel(entry.getKey()),
                entry.getValue().averageScore(),
                entry.getValue().sampleCount()
            );
            WinnerSummary existing = winners.get(winnerKey);
            if (existing == null || candidate.score() > existing.score()
                || (candidate.score() == existing.score() && candidate.sampleCount() > existing.sampleCount())) {
                winners.put(winnerKey, candidate);
            }
        }
        return winners.values().stream()
            .sorted(java.util.Comparator
                .comparingDouble(WinnerSummary::score).reversed()
                .thenComparing(WinnerSummary::sampleCount, java.util.Comparator.reverseOrder())
                .thenComparing(WinnerSummary::componentLabel))
            .limit(Math.max(1, limit))
            .map(winner -> winner.componentLabel() + " via " + winner.rationaleLabel()
                + "=" + String.format(java.util.Locale.ROOT, "%.2f", winner.score()))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    public String summarizeStepRoleLosingComponents(CompanionEntity companion, String role, int limit) {
        PlanningFocus focus = derivePlanningFocus(companion);
        if (focus.actionHint().isBlank() || focus.targetHint().isBlank() || focus.stepArgSignature().isBlank()) {
            return "";
        }
        String contextBucket = contextBucketForPlanningFocus(focus);
        String required = "_action_" + normalizeBundlePart(focus.actionHint(), "idle")
            + "_target_" + normalizeBundlePart(focus.targetHint(), "none")
            + "_step_" + Math.max(1, focus.stepIndex())
            + "_args_" + normalizeBundlePart(focus.stepArgSignature(), "none")
            + "_role_" + normalizeBundlePart(role, "general")
            + "_context_" + normalizeBundlePart(contextBucket, "general")
            + "_verified_why_";
        java.util.Map<String, WinnerSummary> losers = new java.util.LinkedHashMap<>();
        for (java.util.Map.Entry<String, StrategyValueStats> entry : companion.getMemorySystem().snapshotStrategyValues().entrySet()) {
            if (!entry.getKey().startsWith("retrieval_component_")
                || !entry.getKey().contains(required)
                || entry.getValue().averageScore() >= 0.0D) {
                continue;
            }
            String loserKey = extractWinningComponentKey(entry.getKey());
            WinnerSummary candidate = new WinnerSummary(
                loserKey,
                extractWinningComponentLabel(entry.getKey()),
                extractRoleRationaleLabel(entry.getKey()),
                entry.getValue().averageScore(),
                entry.getValue().sampleCount()
            );
            WinnerSummary existing = losers.get(loserKey);
            if (existing == null || candidate.score() < existing.score()
                || (candidate.score() == existing.score() && candidate.sampleCount() > existing.sampleCount())) {
                losers.put(loserKey, candidate);
            }
        }
        return losers.values().stream()
            .sorted(java.util.Comparator
                .comparingDouble(WinnerSummary::score)
                .thenComparing(WinnerSummary::sampleCount, java.util.Comparator.reverseOrder())
                .thenComparing(WinnerSummary::componentLabel))
            .limit(Math.max(1, limit))
            .map(loser -> loser.componentLabel() + " via " + loser.rationaleLabel()
                + "=" + String.format(java.util.Locale.ROOT, "%.2f", loser.score()))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    public void recordReflection(CompanionEntity companion, CompanionTask task, boolean success, String detail, long gameTime, BlockPos pos) {
        String summary = "Reflection: action=" + task.actionId()
            + ", goal=" + blankToDash(task.goal())
            + ", result=" + (success ? "success" : "failure")
            + ", detail=" + blankToDash(detail);
        companion.getMemorySystem().record(
            MemoryEventType.REFLECTION,
            summary,
            success ? 2 : 4,
            gameTime,
            pos
        );
    }

    public void recordEvaluation(
        CompanionEntity companion,
        CompanionTask task,
        boolean success,
        String outcomeKind,
        String detail,
        String inventoryBefore,
        String inventoryAfter,
        String destinationDeltaSummary,
        long gameTime,
        BlockPos pos
    ) {
        InventoryDeltaAnalyzer.InventoryDelta inventoryDelta = InventoryDeltaAnalyzer.compare(inventoryBefore, inventoryAfter, readPrimaryTarget(task));
        companion.getBehaviorSettings().setLastRuntimeInventoryDeltaSummary(inventoryDelta.summary());
        String summary = "Evaluation: action=" + task.actionId()
            + ", target=" + blankToDash(readPrimaryTarget(task))
            + ", result=" + (success ? "success" : "failure")
            + ", impact=" + impactLabel(task.actionId(), success)
            + ", destination=" + destinationLabel(task.actionId(), outcomeKind, success, detail)
            + ", inventory_delta=" + inventoryDelta.summary()
            + ", destination_delta=" + blankToDash(destinationDeltaSummary)
            + ", detail=" + blankToDash(detail);
        companion.getMemorySystem().record(
            MemoryEventType.EVALUATION,
            summary,
            success ? 2 : 4,
            gameTime,
            pos
        );
        String strategyKey = PlayerFeedbackLearning.feedbackKeyFor(task);
        if (!strategyKey.isBlank()) {
            double delta = taskStrategyDelta(companion, task, success, outcomeKind, detail, inventoryDelta, destinationDeltaSummary);
            companion.getMemorySystem().recordStrategyValue(
                strategyKey,
                delta,
                gameTime,
                pos,
                "Strategy value updated: key=" + strategyKey + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                    + ", reason=task_" + (success ? "success" : "failure")
            );
        }
        recordStorageSemanticPreference(companion, task, success, inventoryDelta, destinationDeltaSummary);
        recordRetrievedTaskInfluence(companion, task, success, gameTime, pos);
        recordReliedComponentTaskInfluence(companion, task, success, gameTime, pos);
        recordRetrievedBundleTaskInfluence(companion, task, success, gameTime, pos);
    }

    private void recordRetrievedTaskInfluence(CompanionEntity companion, CompanionTask task, boolean success, long gameTime, BlockPos pos) {
        for (String summary : companion.getBehaviorSettings().getPlannerRetrievedMemories()) {
            double delta = retrievalTaskInfluenceDelta(summary, task, success);
            if (delta == 0.0D) {
                continue;
            }
            companion.getMemorySystem().recordStrategyValue(
                retrievalFeedbackKey(summary),
                delta,
                gameTime,
                pos,
                "Retrieved task influence: key=" + retrievalFeedbackKey(summary)
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                    + ", source=" + blankToDash(summary)
            );
        }
    }

    public void recordEpisodeOutcome(CompanionEntity companion, LearningEpisodeOutcome outcome, long gameTime, BlockPos pos) {
        String summary = "Episode: key=" + blankToDash(outcome.key())
            + ", target=" + blankToDash(outcome.target())
            + ", result=" + (outcome.success() ? "success" : "failure")
            + ", steps=" + (outcome.successCount() + outcome.failureCount())
            + ", duration=" + outcome.durationTicks()
            + ", final_action=" + blankToDash(outcome.lastActionId())
            + ", destination=" + destinationLabel(outcome.lastActionId(), outcome.lastOutcomeKind(), outcome.success(), outcome.lastDetail())
            + ", detail=" + blankToDash(outcome.lastDetail());
        companion.getMemorySystem().record(
            MemoryEventType.EVALUATION,
            summary,
            outcome.success() ? 3 : 5,
            gameTime,
            pos
        );
        companion.getMemorySystem().recordActionOutcome(
            "episode_" + outcome.key(),
            outcome.success(),
            gameTime,
            pos,
            "Episode " + outcome.key() + " " + (outcome.success() ? "succeeded" : "failed") + ": " + blankToDash(outcome.lastDetail())
        );
        double delta = episodeStrategyDelta(companion, outcome);
        companion.getMemorySystem().recordStrategyValue(
            outcome.key(),
            delta,
            gameTime,
            pos,
            "Strategy value updated: key=" + outcome.key() + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                + ", reason=episode_" + (outcome.success() ? "success" : "failure")
        );
        recordSituationReflection(companion, outcome, gameTime, pos);
        recordRetrievedEpisodeInfluence(companion, outcome, gameTime, pos);
        recordReliedComponentEpisodeInfluence(companion, outcome, gameTime, pos);
        recordRetrievedBundleEpisodeInfluence(companion, outcome, gameTime, pos);
        companion.getBehaviorSettings().markPlannerRetrievedMemoriesCompleted();
    }

    private void recordSituationReflection(CompanionEntity companion, LearningEpisodeOutcome outcome, long gameTime, BlockPos pos) {
        String actionHint = normalizeActionHint(outcome.lastActionId());
        String targetHint = normalizeTargetHint(outcome.target());
        String inventoryHint = inferInventoryHint(companion.getBehaviorSettings().getLastInventorySummary(), targetHint);
        String supportHint = supportHintForPerception(companion.getPerceptionSnapshot());
        boolean dangerous = companion.getBehaviorSettings().getLastDangerScore() >= 0.6D;
        String contextBucket = contextBucket(inventoryHint, supportHint, dangerous);
        String destination = normalizeBundlePart(
            destinationLabel(outcome.lastActionId(), outcome.lastOutcomeKind(), outcome.success(), outcome.lastDetail()),
            "unknown"
        );
        String finish = normalizeBundlePart(outcome.finishedReason(), "open");
        String feedbackSummary = summarizeFeedbackConsequence(companion, outcome.lastActionId(), outcome.target(), gameTime);
        String summary = "Situation reflection: action=" + blankToDash(actionHint)
            + ", target=" + blankToDash(targetHint)
            + ", context=" + contextBucket
            + ", destination=" + destination
            + ", finish=" + finish
            + ", result=" + (outcome.success() ? "success" : "failure")
            + ", pattern=" + describeSituationPattern(actionHint, targetHint, inventoryHint, supportHint, dangerous, destination, finish);
        companion.getMemorySystem().record(
            MemoryEventType.REFLECTION,
            summary,
            outcome.success() ? 3 : 5,
            gameTime,
            pos
        );
        companion.getMemorySystem().record(
            MemoryEventType.REFLECTION,
            "Motif trace: action=" + blankToDash(actionHint)
                + ", target=" + blankToDash(targetHint)
                + ", context=" + contextBucket
                + ", destination=" + destination
                + ", finish=" + finish
                + ", result=" + (outcome.success() ? "success" : "failure")
                + ", inventory_delta=" + blankToDash(companion.getBehaviorSettings().getLastRuntimeInventoryDeltaSummary())
                + ", destination_delta=" + blankToDash(companion.getBehaviorSettings().getLastRuntimeDestinationDeltaSummary())
                + ", risk=" + (dangerous ? "high" : "low")
                + ", feedback=" + blankToDash(feedbackSummary)
                + ", detail=" + blankToDash(outcome.lastDetail()),
            outcome.success() ? 2 : 4,
            gameTime,
            pos
        );
        String strategyKey = situationReflectionScoreKey(actionHint, targetHint, contextBucket, destination, finish);
        companion.getMemorySystem().recordStrategyValue(
            strategyKey,
            situationReflectionDelta(outcome),
            gameTime,
            pos,
            "Situation reflection updated: key=" + strategyKey
                + ", result=" + (outcome.success() ? "success" : "failure")
                + ", context=" + contextBucket
        );
        String clusterKey = motifClusterScoreKey(actionHint, targetHint, contextBucket, outcome.success());
        companion.getMemorySystem().recordStrategyValue(
            clusterKey,
            persistentMotifClusterDelta(outcome, destination, feedbackSummary, dangerous),
            gameTime,
            pos,
            "Persistent motif cluster updated: key=" + clusterKey
                + ", result=" + (outcome.success() ? "success" : "failure")
                + ", destination=" + destination
                + ", feedback=" + blankToDash(feedbackSummary)
        );
    }

    private String summarizeFeedbackConsequence(CompanionEntity companion, String actionId, String target, long gameTime) {
        String feedbackKey = PlayerFeedbackLearning.feedbackKeyForAction(actionId, target);
        if (feedbackKey.isBlank()) {
            return "none";
        }
        ActionOutcomeStats stats = companion.getMemorySystem().getActionOutcome("player_feedback_" + feedbackKey);
        long recentSignalTime = Long.MIN_VALUE;
        String recentSignal = "";
        for (MemoryEvent event : companion.getMemorySystem().snapshot()) {
            if (event.type() != MemoryEventType.PLAYER_ACTION || event.summary() == null || !event.summary().startsWith("Player feedback: ")) {
                continue;
            }
            if (!feedbackKey.equals(extractSummaryField(event.summary(), "target"))) {
                continue;
            }
            if (event.gameTime() > recentSignalTime && gameTime - event.gameTime() <= 2400L) {
                recentSignalTime = event.gameTime();
                recentSignal = normalizeBundlePart(extractSummaryField(event.summary(), "signal"), "");
            }
        }
        if (stats.successCount() == 0 && stats.failureCount() == 0 && recentSignal.isBlank()) {
            return "none";
        }
        String trendLabel;
        if (stats.successCount() > stats.failureCount()) {
            trendLabel = "accepted";
        } else if (stats.failureCount() > stats.successCount()) {
            trendLabel = "resisted";
        } else if (stats.successCount() + stats.failureCount() > 0) {
            trendLabel = "mixed";
        } else {
            trendLabel = "recent_only";
        }
        String signalLabel = recentSignal.isBlank() ? "none" : recentSignal;
        return trendLabel + ":" + signalLabel + "(" + stats.successCount() + "ok/" + stats.failureCount() + "stop)";
    }

    public void recordRetrievedSatisfactionInfluence(CompanionEntity companion, CompanionTask task, boolean positive, long gameTime, BlockPos pos) {
        for (String summary : companion.getBehaviorSettings().getCompletedPlannerRetrievedMemories()) {
            double delta = retrievalSatisfactionDelta(summary, task, positive);
            if (delta == 0.0D) {
                continue;
            }
            companion.getMemorySystem().recordStrategyValue(
                retrievalFeedbackKey(summary),
                delta,
                gameTime,
                pos,
                "Retrieved satisfaction influence: key=" + retrievalFeedbackKey(summary)
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                    + ", source=" + blankToDash(summary)
            );
        }
        recordReliedComponentSatisfactionInfluence(companion, task, positive, gameTime, pos);
        recordRetrievedBundleSatisfactionInfluence(companion, task, positive, gameTime, pos);
        companion.getBehaviorSettings().clearCompletedPlannerRetrievedMemories();
    }

    public void recordPlayerFeedback(CompanionEntity companion, CompanionTask task, PlayerFeedbackSignal signal, long gameTime, BlockPos pos) {
        String feedbackKey = PlayerFeedbackLearning.feedbackKeyFor(task);
        if (feedbackKey.isBlank()) {
            return;
        }
        boolean positive = signal == PlayerFeedbackSignal.RESUMED || signal == PlayerFeedbackSignal.AFFIRMED;
        String summary = "Player feedback: signal=" + signal.name().toLowerCase(java.util.Locale.ROOT)
            + ", target=" + feedbackKey
            + ", action=" + task.actionId();
        companion.getMemorySystem().record(
            MemoryEventType.PLAYER_ACTION,
            summary,
            positive ? 2 : 4,
            gameTime,
            pos
        );
        companion.getMemorySystem().recordActionOutcome(
            "player_feedback_" + feedbackKey,
            positive,
            gameTime,
            pos,
            summary
        );
        double delta = positive ? 0.8D : -0.9D;
        companion.getMemorySystem().recordStrategyValue(
            feedbackKey,
            delta,
            gameTime,
            pos,
            "Strategy value updated: key=" + feedbackKey + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                + ", reason=player_" + signal.name().toLowerCase(java.util.Locale.ROOT)
        );
    }

    public void recordDemonstration(CompanionEntity companion, CompanionTask task, boolean success, long gameTime) {
        String target = task.params().has("target") ? task.params().get("target").getAsString() : "";
        companion.getDemonstrationStore().record(new DemonstrationSample(
            task.actionId(),
            target,
            success,
            gameTime,
            task.source(),
            task.params()
        ));
        companion.getMemorySystem().record(
            MemoryEventType.DEMONSTRATION,
            "Demonstration: " + task.actionId() + " target=" + blankToDash(target) + " result=" + (success ? "success" : "failure"),
            success ? 2 : 3,
            gameTime,
            companion.getBlockPos()
        );
    }


    static String retrievalBundleScoreKeyForTest(String bundleKey) {
        return retrievalBundleScoreKey(bundleKey);
    }

    static String retrievalComponentScoreKeyForTest(String type, String summary) {
        return retrievalComponentScoreKey(type, summary);
    }

    static String retrievalComponentActionScoreKeyForTest(String type, String summary, String actionHint) {
        return retrievalComponentActionScoreKey(type, summary, actionHint);
    }

    static String retrievalComponentActionTargetScoreKeyForTest(String type, String summary, String actionHint, String targetHint) {
        return retrievalComponentActionTargetScoreKey(type, summary, actionHint, targetHint);
    }

    static String retrievalComponentActionTargetStepScoreKeyForTest(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature
    ) {
        return retrievalComponentActionTargetStepScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature);
    }

    static List<String> selectStepLinkedComponentSummariesForTest(
        List<String> keys,
        List<String> summaries,
        String actionHint,
        String targetHint,
        String stepArgSignature,
        List<String> boundCitations
    ) {
        return selectStepLinkedStoredComponents(keys, summaries, actionHint, targetHint, stepArgSignature, boundCitations).stream()
            .map(StoredReliedComponent::summary)
            .toList();
    }

    static String retrievalComponentActionTargetStepRoleScoreKeyForTest(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role
    ) {
        return retrievalComponentActionTargetStepRoleScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, role);
    }

    static String retrievalComponentActionTargetStepRoleVerificationScoreKeyForTest(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role
    ) {
        return retrievalComponentActionTargetStepRoleVerificationScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, role);
    }

    private static String retrievalBundleScoreKey(String bundleKey) {
        return "retrieval_bundle_" + normalizeBundlePart(bundleKey, "bundle");
    }

    private static String retrievalComponentScoreKey(String type, String summary) {
        return "retrieval_component_" + normalizeBundlePart(type, "memory") + "_" + normalizeBundlePart(summary, "summary");
    }

    static String persistentClusterCitationScoreKeyForTest(String clusterId) {
        return persistentClusterCitationScoreKey(clusterId);
    }

    static String persistentClusterCitationActionScoreKeyForTest(String clusterId, String actionHint) {
        return persistentClusterCitationActionScoreKey(clusterId, actionHint);
    }

    static String persistentClusterCitationActionTargetScoreKeyForTest(String clusterId, String actionHint, String targetHint) {
        return persistentClusterCitationActionTargetScoreKey(clusterId, actionHint, targetHint);
    }

    static String persistentClusterActionBindingWeightKeyForTest(String clusterId, String actionId) {
        return persistentClusterActionBindingWeightKey(clusterId, actionId);
    }

    static String persistentClusterActionBindingTargetWeightKeyForTest(String clusterId, String actionId, String targetHint) {
        return persistentClusterActionBindingTargetWeightKey(clusterId, actionId, targetHint);
    }

    static String persistentClusterActionBindingFactorWeightKeyForTest(String clusterId, String actionId, String factor) {
        return persistentClusterActionBindingFactorWeightKey(clusterId, actionId, factor);
    }

    static String persistentClusterActionBindingTargetFactorWeightKeyForTest(String clusterId, String actionId, String targetHint, String factor) {
        return persistentClusterActionBindingTargetFactorWeightKey(clusterId, actionId, targetHint, factor);
    }

    static String evidenceCitationWeightKeyForTest(String evidenceCitation) {
        return evidenceCitationWeightKey(evidenceCitation);
    }

    static String evidenceMotifKeyForTest(
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        boolean dangerous,
        String evidenceKind,
        boolean success
    ) {
        return evidenceMotifKey(
            actionHint,
            targetHint,
            contextBucket(inventoryHint, supportHint, dangerous),
            evidenceKind,
            success ? "reuse" : "avoid"
        );
    }

    static String evidenceMotifWeightKeyForTest(String motifKey) {
        return evidenceMotifWeightKey(motifKey);
    }

    static String evidenceMotifRetrievalKeyForTest(String motifKey) {
        return evidenceMotifRetrievalKey(motifKey);
    }

    static String evidenceMotifRoleFamilyWeightKeyForTest(String role, String motifKey) {
        return evidenceMotifRoleFamilyWeightKey(role, motifKey);
    }

    static String evidenceMotifRoleHistoryClusterWeightKeyForTest(String role, String motifKey) {
        return evidenceMotifRoleHistoryClusterWeightKey(role, motifKey);
    }

    static String evidenceMotifRoleHistoryClusterRetrievalKeyForTest(String role, String motifKey) {
        return evidenceMotifRoleHistoryClusterRetrievalKey(role, motifKey);
    }

    static String roleHistoryFamilyWeightKeyForTest(String role, String motifKey) {
        return evidenceMotifRoleHistoryFamilyWeightKey(role, motifKey);
    }

    static String roleHistoryFamilyCitationWeightKeyForTest(String familyKey) {
        return roleHistoryFamilyCitationWeightKey(familyKey);
    }

    static String roleHistoryFamilyCitationActionWeightKeyForTest(String familyKey, String actionHint) {
        return roleHistoryFamilyCitationActionWeightKey(familyKey, actionHint);
    }

    static String roleHistoryFamilyCitationActionTargetWeightKeyForTest(String familyKey, String actionHint, String targetHint) {
        return roleHistoryFamilyCitationActionTargetWeightKey(familyKey, actionHint, targetHint);
    }

    static String roleHistoryClusterSummaryForTest(String role, String motifKey, double cumulativeScore, int sampleCount) {
        return RoleHistoryClusterSummary.from(
            evidenceMotifRoleHistoryClusterWeightKey(role, motifKey),
            new StrategyValueStats(cumulativeScore, sampleCount, 0L)
        ).summary();
    }

    static String roleHistoryFamilySummaryForTest(String role, String motifKey, double cumulativeScore, int sampleCount) {
        return RoleHistoryFamilySummary.from(
            evidenceMotifRoleHistoryFamilyWeightKey(role, motifKey),
            new StrategyValueStats(cumulativeScore, sampleCount, 0L)
        ).summary();
    }

    static String roleHistoryFamilyGroupSummaryForTest(String role, String motifKey, double cumulativeScore, int sampleCount) {
        return RoleHistoryFamilyGroupSummary.from(
            roleHistoryFamilyGroupKeyForTest(role, motifKey),
            new StrategyValueStats(cumulativeScore, sampleCount, 0L)
        ).summary();
    }

    static String roleReasoningSummaryFamilyGroupCompetitionKeyForTest(String role, String actionHint, String tendency) {
        return roleReasoningSummaryFamilyGroupCompetitionKey(role, sharedActionStem(sharedActionStem(actionHint)), tendency);
    }

    static String roleReasoningSummaryFamilyGroupCompetitionSummaryForTest(String role, String actionHint, String tendency, double cumulativeScore, int sampleCount) {
        return RoleReasoningSummaryFamilyGroupCompetitionSummary.from(
            roleReasoningSummaryFamilyGroupCompetitionKeyForTest(role, actionHint, tendency),
            new StrategyValueStats(cumulativeScore, sampleCount, 0L)
        ).summary();
    }

    private static String persistentClusterCitationScoreKey(String clusterId) {
        return "persistent_cluster_citation_" + normalizeBundlePart(clusterId, "cluster");
    }

    private static String persistentClusterCitationActionScoreKey(String clusterId, String actionHint) {
        return persistentClusterCitationScoreKey(clusterId) + "_action_" + normalizeBundlePart(actionHint, "idle");
    }

    private static String persistentClusterCitationActionTargetScoreKey(String clusterId, String actionHint, String targetHint) {
        return persistentClusterCitationActionScoreKey(clusterId, actionHint) + "_target_" + normalizeBundlePart(targetHint, "none");
    }

    private static String persistentClusterActionBindingWeightKey(String clusterId, String actionId) {
        return persistentClusterCitationScoreKey(clusterId) + "_binding_action_" + normalizeBundlePart(actionId, "chat");
    }

    private static String persistentClusterActionBindingTargetWeightKey(String clusterId, String actionId, String targetHint) {
        return persistentClusterActionBindingWeightKey(clusterId, actionId) + "_target_" + normalizeBundlePart(targetHint, "none");
    }

    private static String persistentClusterActionBindingFactorWeightKey(String clusterId, String actionId, String factor) {
        return persistentClusterActionBindingWeightKey(clusterId, actionId) + "_factor_" + normalizeBundlePart(factor, "generic");
    }

    private static String persistentClusterActionBindingTargetFactorWeightKey(String clusterId, String actionId, String targetHint, String factor) {
        return persistentClusterActionBindingTargetWeightKey(clusterId, actionId, targetHint) + "_factor_" + normalizeBundlePart(factor, "generic");
    }

    private static String roleHistoryFamilyCitationWeightKey(String familyKey) {
        return "role_history_family_citation_" + normalizeBundlePart(familyKey, "family");
    }

    private static String roleHistoryFamilyCitationActionWeightKey(String familyKey, String actionHint) {
        return roleHistoryFamilyCitationWeightKey(familyKey) + "_action_" + normalizeBundlePart(actionHint, "idle");
    }

    private static String roleHistoryFamilyCitationActionTargetWeightKey(String familyKey, String actionHint, String targetHint) {
        return roleHistoryFamilyCitationActionWeightKey(familyKey, actionHint) + "_target_" + normalizeBundlePart(targetHint, "none");
    }

    private static String roleHistoryFamilyGroupKey(String role, String actionHint, String contextBucket, String tendency) {
        return "role_history_family_group_role_" + normalizeBundlePart(role, "general")
            + "_action_" + normalizeBundlePart(actionHint, "idle")
            + "_context_" + normalizeBundlePart(contextBucket, "neutral_field_stable")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    static String roleHistoryFamilyGroupKeyForTest(String role, String motifKey) {
        RoleEvidenceMotifDescriptor descriptor = parseRoleEvidenceMotifDescriptor(motifKey);
        if (descriptor == null) {
            return "";
        }
        return roleHistoryFamilyGroupKey(role, descriptor.actionHint(), descriptor.contextBucket(), descriptor.tendency());
    }

    private static String roleHistoryFamilyGroupRetrievalKey(String groupKey) {
        return groupKey == null || groupKey.isBlank()
            ? ""
            : "retrieval_component_cluster_evidence_role_history_family_group_ref_" + normalizeBundlePart(groupKey, "role_history_family_group");
    }

    private static String roleHistoryFamilyGroupCompetitionKey(String role, String actionHint, String contextStem, String tendency) {
        return "role_history_family_group_competition_role_" + normalizeBundlePart(role, "general")
            + "_action_" + normalizeBundlePart(actionHint, "idle")
            + "_context_stem_" + normalizeBundlePart(contextStem, "neutral_field")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    private static String roleHistoryFamilyGroupCompetitionRetrievalKey(String competitionKey) {
        return competitionKey == null || competitionKey.isBlank()
            ? ""
            : "retrieval_component_cluster_evidence_role_history_family_group_competition_ref_"
                + normalizeBundlePart(competitionKey, "role_history_family_group_competition");
    }

    private static String roleHistoryFamilyGroupTrendKey(String role, String actionHint, String tendency) {
        return "role_history_family_group_trend_role_" + normalizeBundlePart(role, "general")
            + "_action_" + normalizeBundlePart(actionHint, "idle")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    private static String roleHistoryFamilyGroupTrendRetrievalKey(String trendKey) {
        return trendKey == null || trendKey.isBlank()
            ? ""
            : "retrieval_component_cluster_evidence_role_history_family_group_trend_ref_"
                + normalizeBundlePart(trendKey, "role_history_family_group_trend");
    }

    private static String roleReasoningSummaryKey(String role, String tendency) {
        return "role_reasoning_summary_role_" + normalizeBundlePart(role, "general")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    private static String roleReasoningSummaryCitationWeightKey(String summaryKey) {
        return "role_reasoning_summary_citation_weight_"
            + normalizeBundlePart(summaryKey, "general");
    }

    private static String roleReasoningSummaryRetrievalKey(String summaryKey) {
        return summaryKey == null || summaryKey.isBlank()
            ? ""
            : "retrieval_component_cluster_role_reasoning_summary_ref_"
                + normalizeBundlePart(summaryKey, "role_reasoning_summary");
    }

    private static String roleReasoningSummaryFamilyKey(String role, String actionHint, String tendency) {
        return "role_reasoning_summary_family_role_" + normalizeBundlePart(role, "general")
            + "_action_" + normalizeBundlePart(actionHint, "idle")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    private static String roleReasoningSummaryFamilyRetrievalKey(String familyKey) {
        return familyKey == null || familyKey.isBlank()
            ? ""
            : "retrieval_component_cluster_role_reasoning_summary_family_ref_"
                + normalizeBundlePart(familyKey, "role_reasoning_summary_family");
    }

    private static String roleReasoningSummaryFamilyGroupKey(String role, String actionGroup, String tendency) {
        return "role_reasoning_summary_family_group_role_" + normalizeBundlePart(role, "general")
            + "_action_group_" + normalizeBundlePart(actionGroup, "idle")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    private static String roleReasoningSummaryFamilyGroupRetrievalKey(String groupKey) {
        return groupKey == null || groupKey.isBlank()
            ? ""
            : "retrieval_component_cluster_role_reasoning_summary_family_group_ref_"
                + normalizeBundlePart(groupKey, "role_reasoning_summary_family_group");
    }

    private static String roleReasoningSummaryFamilyGroupCompetitionKey(String role, String actionStem, String tendency) {
        return "role_reasoning_summary_family_group_competition_role_" + normalizeBundlePart(role, "general")
            + "_action_stem_" + normalizeBundlePart(actionStem, "idle")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    private static String roleReasoningSummaryFamilyGroupCompetitionRetrievalKey(String competitionKey) {
        return competitionKey == null || competitionKey.isBlank()
            ? ""
            : "retrieval_component_cluster_role_reasoning_summary_family_group_competition_ref_"
                + normalizeBundlePart(competitionKey, "role_reasoning_summary_family_group_competition");
    }

    private static String roleReasoningSummaryFamilyTrendKey(String role, String tendency) {
        return "role_reasoning_summary_family_trend_role_" + normalizeBundlePart(role, "general")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    private static String roleReasoningSummaryFamilyTrendRetrievalKey(String trendKey) {
        return trendKey == null || trendKey.isBlank()
            ? ""
            : "retrieval_component_cluster_role_reasoning_summary_family_trend_ref_"
                + normalizeBundlePart(trendKey, "role_reasoning_summary_family_trend");
    }

    private static String evidenceCitationWeightKey(String evidenceCitation) {
        return normalizeBundlePart(evidenceCitation, "evidence") + "_evidence_weight";
    }

    private static String evidenceCitationActionWeightKey(String evidenceCitation, String actionId) {
        return evidenceCitationWeightKey(evidenceCitation) + "_action_" + normalizeBundlePart(actionId, "chat");
    }

    private static String evidenceCitationActionTargetWeightKey(String evidenceCitation, String actionId, String targetHint) {
        return evidenceCitationActionWeightKey(evidenceCitation, actionId) + "_target_" + normalizeBundlePart(targetHint, "none");
    }

    private static String evidenceKindWeightKey(String evidenceKind) {
        return "cluster_evidence_kind_" + normalizeBundlePart(evidenceKind, "generic");
    }

    private static String evidenceKindActionWeightKey(String evidenceKind, String actionHint) {
        return evidenceKindWeightKey(evidenceKind) + "_action_" + normalizeBundlePart(actionHint, "idle");
    }

    private static String evidenceMotifKey(
        String actionHint,
        String targetHint,
        String contextBucket,
        String evidenceKind,
        String tendency
    ) {
        return normalizeBundlePart(actionHint, "idle")
            + "|" + normalizeBundlePart(targetHint, "general")
            + "|" + normalizeBundlePart(contextBucket, "neutral_field_stable")
            + "|" + normalizeBundlePart(evidenceKind, "generic")
            + "|" + normalizeBundlePart(tendency, "reuse");
    }

    private static String evidenceMotifWeightKey(String motifKey) {
        return "cluster_evidence_motif_" + normalizeBundlePart(motifKey, "motif");
    }

    private static String evidenceMotifRetrievalKey(String motifKey) {
        return "retrieval_component_cluster_evidence_motif_ref_" + normalizeBundlePart(motifKey, "motif");
    }

    private static String evidenceMotifRoleFamilyWeightKey(String role, String motifKey) {
        return evidenceMotifWeightKey(motifKey) + "_role_" + normalizeBundlePart(role, "general");
    }

    private static String evidenceMotifRoleHistoryClusterKey(RoleEvidenceMotifDescriptor descriptor, String role) {
        if (descriptor == null || role == null || role.isBlank()) {
            return "";
        }
        return "role_history_cluster_role_" + normalizeBundlePart(role, "general")
            + "_action_" + normalizeBundlePart(descriptor.actionHint(), "idle")
            + "_target_" + normalizeBundlePart(descriptor.targetHint(), "general")
            + "_context_" + normalizeBundlePart(descriptor.contextBucket(), "neutral_field_stable")
            + "_kind_" + normalizeBundlePart(descriptor.kind(), "generic")
            + "_tendency_" + normalizeBundlePart(descriptor.tendency(), "reuse");
    }

    private static String evidenceMotifRoleHistoryFamilyKey(RoleEvidenceMotifDescriptor descriptor, String role) {
        if (descriptor == null || role == null || role.isBlank()) {
            return "";
        }
        return "role_history_family_role_" + normalizeBundlePart(role, "general")
            + "_action_" + normalizeBundlePart(descriptor.actionHint(), "idle")
            + "_target_" + normalizeBundlePart(descriptor.targetHint(), "general")
            + "_context_" + normalizeBundlePart(descriptor.contextBucket(), "neutral_field_stable")
            + "_tendency_" + normalizeBundlePart(descriptor.tendency(), "reuse");
    }

    private static String evidenceMotifRoleHistoryClusterWeightKey(String role, String motifKey) {
        RoleEvidenceMotifDescriptor descriptor = parseRoleEvidenceMotifDescriptor(motifKey);
        return descriptor == null ? "" : evidenceMotifRoleHistoryClusterKey(descriptor, role);
    }

    private static String evidenceMotifRoleHistoryClusterRetrievalKey(String role, String motifKey) {
        String clusterKey = evidenceMotifRoleHistoryClusterWeightKey(role, motifKey);
        return clusterKey.isBlank()
            ? ""
            : "retrieval_component_cluster_evidence_role_history_ref_" + normalizeBundlePart(clusterKey, "role_history");
    }

    private static String evidenceMotifRoleHistoryFamilyWeightKey(String role, String motifKey) {
        RoleEvidenceMotifDescriptor descriptor = parseRoleEvidenceMotifDescriptor(motifKey);
        return descriptor == null ? "" : evidenceMotifRoleHistoryFamilyKey(descriptor, role);
    }

    private static String evidenceMotifRoleHistoryFamilyRetrievalKey(String role, String motifKey) {
        String familyKey = evidenceMotifRoleHistoryFamilyWeightKey(role, motifKey);
        return familyKey.isBlank()
            ? ""
            : "retrieval_component_cluster_evidence_role_history_family_ref_" + normalizeBundlePart(familyKey, "role_history_family");
    }

    private static String retrievalComponentActionScoreKey(String type, String summary, String actionHint) {
        return retrievalComponentScoreKey(type, summary) + "_action_" + normalizeBundlePart(actionHint, "idle");
    }

    private static String retrievalComponentActionTargetScoreKey(String type, String summary, String actionHint, String targetHint) {
        return retrievalComponentActionScoreKey(type, summary, actionHint) + "_target_" + normalizeBundlePart(targetHint, "none");
    }

    private static String retrievalComponentActionTargetStepScoreKey(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature
    ) {
        return retrievalComponentActionTargetScoreKey(type, summary, actionHint, targetHint)
            + "_step_" + Math.max(1, stepIndex)
            + "_args_" + normalizeBundlePart(stepArgSignature, "none");
    }

    private static String retrievalComponentActionTargetStepRoleScoreKey(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role
    ) {
        return retrievalComponentActionTargetStepScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature)
            + "_role_" + normalizeBundlePart(role, "general");
    }

    private static String retrievalComponentActionTargetStepRoleRationaleScoreKey(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role,
        String rationale
    ) {
        return retrievalComponentActionTargetStepRoleScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, role)
            + "_why_" + normalizeBundlePart(rationale, "unspecified");
    }

    private static String retrievalComponentActionTargetStepRoleVerificationScoreKey(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role
    ) {
        return retrievalComponentActionTargetStepRoleScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, role)
            + "_verified";
    }

    private static String retrievalComponentActionTargetStepRoleContextVerificationScoreKey(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role,
        String contextBucket
    ) {
        return retrievalComponentActionTargetStepRoleVerificationScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, role)
            + "_context_" + normalizeBundlePart(contextBucket, "general");
    }

    private static String retrievalComponentActionTargetStepRoleRationaleVerificationScoreKey(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role,
        String rationale
    ) {
        return retrievalComponentActionTargetStepRoleVerificationScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, role)
            + "_why_" + normalizeBundlePart(rationale, "unspecified");
    }

    private static String retrievalComponentActionTargetStepRoleContextRationaleVerificationScoreKey(
        String type,
        String summary,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role,
        String contextBucket,
        String rationale
    ) {
        return retrievalComponentActionTargetStepRoleContextVerificationScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, role, contextBucket)
            + "_why_" + normalizeBundlePart(rationale, "unspecified");
    }

    static double retrievalBundleInfluenceDeltaForTest(boolean success, int successCount, int failureCount, boolean silentApproval) {
        return retrievalBundleInfluenceDelta(success, successCount, failureCount, silentApproval);
    }

    private static double retrievalBundleInfluenceDelta(boolean success, int successCount, int failureCount, boolean silentApproval) {
        double delta = success ? 0.80D : -0.95D;
        delta += Math.min(0.45D, successCount * 0.08D);
        delta -= Math.min(0.45D, failureCount * 0.10D);
        if (silentApproval && success) {
            delta += 0.35D;
        }
        return delta;
    }

    static double retrievalComponentInfluenceDeltaForTest(boolean success, double rationaleScore, int successCount, int failureCount, boolean silentApproval) {
        return retrievalComponentInfluenceDelta(success, rationaleScore, successCount, failureCount, silentApproval);
    }

    static double rationaleVerificationDeltaForTest(
        String role,
        String rationale,
        String actionId,
        String targetHint,
        boolean success,
        String outcomeKind,
        String detail,
        String inventoryDeltaSummary,
        String destinationDeltaSummary,
        String workCycleSummary,
        String inventoryHint,
        boolean ownerVisible,
        int nearbyHostileCount,
        boolean night,
        boolean lowHealth,
        int nearbyContainerBlocks,
        int nearbyVillagerCount,
        int nearbyHazardBlocks
    ) {
        return roleRationaleVerificationDelta(
            new RoleRuntimeEvidence(
                actionId,
                targetHint,
                success,
                outcomeKind,
                detail,
                inventoryDeltaSummary,
                destinationDeltaSummary,
                workCycleSummary,
                inventoryHint,
                ownerVisible,
                ownerVisible ? 4.0D : 24.0D,
                nearbyHostileCount,
                night,
                lowHealth,
                nearbyContainerBlocks,
                nearbyVillagerCount,
                nearbyHazardBlocks
            ),
            role,
            rationale
        );
    }

    private static double retrievalComponentInfluenceDelta(boolean success, double rationaleScore, int successCount, int failureCount, boolean silentApproval) {
        double delta = success ? 0.55D : -0.70D;
        delta += Math.min(0.40D, Math.max(0.0D, rationaleScore) * 0.20D);
        delta += Math.min(0.25D, successCount * 0.06D);
        delta -= Math.min(0.30D, failureCount * 0.08D);
        if (silentApproval && success) {
            delta += 0.25D;
        }
        return delta;
    }

    private void recordRetrievedBundleTaskInfluence(CompanionEntity companion, CompanionTask task, boolean success, long gameTime, BlockPos pos) {
        if (companion.getBehaviorSettings().getPlannerRetrievedBundleKey().isBlank()) {
            return;
        }
        double delta = success ? 0.18D : -0.24D;
        companion.getMemorySystem().recordStrategyValue(
            retrievalBundleScoreKey(companion.getBehaviorSettings().getPlannerRetrievedBundleKey()),
            delta,
            gameTime,
            pos,
            "Retrieved bundle task influence: key=" + companion.getBehaviorSettings().getPlannerRetrievedBundleKey()
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                + ", summary=" + blankToDash(companion.getBehaviorSettings().getPlannerRetrievedBundleSummary())
        );
    }

    private void recordReliedComponentTaskInfluence(CompanionEntity companion, CompanionTask task, boolean success, long gameTime, BlockPos pos) {
        String actionHint = actionHintForActionId(task.actionId());
        String targetHint = targetHintForTask(task);
        int stepIndex = plannerStepIndex(task);
        String stepArgSignature = plannerStepArgSignature(task);
        RoleRuntimeEvidence evidence = buildRoleRuntimeEvidence(
            companion,
            task.actionId(),
            targetHint,
            success,
            companion.getBehaviorSettings().getLastRuntimeResult()
                .filter(result -> result.matches(task.id(), task.actionId()))
                .map(dev.aicompanion.mod.behavior.RuntimeTaskResult::outcomeKind)
                .orElse(""),
            companion.getBehaviorSettings().getLastRuntimeResult()
                .filter(result -> result.matches(task.id(), task.actionId()))
                .map(dev.aicompanion.mod.behavior.RuntimeTaskResult::detail)
                .orElse("")
        );
        List<StoredReliedComponent> linkedComponents = selectStepLinkedStoredComponents(
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentKeys(),
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentSummaries(),
            actionHint,
            targetHint,
            stepArgSignature,
            readPlannerStepMemoryCitations(task)
        );
        for (StoredReliedComponent component : linkedComponents) {
            double delta = retrievalComponentInfluenceDelta(success, 1.0D, success ? 1 : 0, success ? 0 : 1, false);
            recordReliedComponentInfluence(
                companion,
                component,
                actionHint,
                targetHint,
                stepIndex,
                stepArgSignature,
                delta,
                gameTime,
                pos,
                "task",
                evidence,
                readPlannerTargetMemoryCitations(task),
                readPlannerMethodMemoryCitations(task),
                readPlannerStopMemoryCitations(task),
                readPlannerRoleRationale(task, "planner_step_target_rationale"),
                readPlannerRoleRationale(task, "planner_step_method_rationale"),
                readPlannerRoleRationale(task, "planner_step_stop_rationale")
            );
        }
        recordStepBoundClusterInfluence(
            companion,
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentKeys(),
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentSummaries(),
            actionHint,
            targetHint,
            stepIndex,
            stepArgSignature,
            retrievalComponentInfluenceDelta(success, 1.4D, success ? 1 : 0, success ? 0 : 1, false) * 1.15D,
            gameTime,
            pos,
            "task-cluster-step",
            evidence,
            readPlannerStepClusterCitations(task),
            readPlannerSelectedClusterCitation(task),
            readPlannerTargetClusterCitations(task),
            readPlannerSelectedTargetClusterCitation(task),
            readPlannerMethodClusterCitations(task),
            readPlannerSelectedMethodClusterCitation(task),
            readPlannerStopClusterCitations(task),
            readPlannerSelectedStopClusterCitation(task),
            readPlannerRoleRationale(task, "planner_step_target_rationale"),
            readPlannerRoleRationale(task, "planner_step_method_rationale"),
            readPlannerRoleRationale(task, "planner_step_stop_rationale")
        );
        recordStepEvidenceCitationInfluence(
            companion,
            task.actionId(),
            actionHint,
            targetHint,
            success,
            success ? 0.42D : -0.54D,
            gameTime,
            pos,
            "task-cluster-evidence",
            readPlannerClusterEvidenceCitation(task),
            readPlannerTargetClusterEvidenceCitation(task),
            readPlannerMethodClusterEvidenceCitation(task),
            readPlannerStopClusterEvidenceCitation(task)
        );
        recordStepEvidenceMotifCitationInfluence(
            companion,
            success,
            success ? 0.36D : -0.46D,
            gameTime,
            pos,
            "task-cluster-evidence-motif",
            readPlannerClusterEvidenceMotifCitation(task),
            readPlannerTargetClusterEvidenceMotifCitation(task),
            readPlannerMethodClusterEvidenceMotifCitation(task),
            readPlannerStopClusterEvidenceMotifCitation(task)
        );
        recordStepRoleHistoryClusterCitationInfluence(
            companion,
            success,
            success ? 0.34D : -0.44D,
            gameTime,
            pos,
            "task-role-history",
            readPlannerClusterRoleHistoryCitation(task),
            readPlannerTargetClusterRoleHistoryCitation(task),
            readPlannerMethodClusterRoleHistoryCitation(task),
            readPlannerStopClusterRoleHistoryCitation(task)
        );
        recordStepRoleHistoryFamilyCitationInfluence(
            companion,
            success,
            success ? 0.30D : -0.40D,
            gameTime,
            pos,
            "task-role-history-family",
            readPlannerClusterRoleHistoryFamilyCitation(task),
            readPlannerTargetClusterRoleHistoryFamilyCitation(task),
            readPlannerMethodClusterRoleHistoryFamilyCitation(task),
            readPlannerStopClusterRoleHistoryFamilyCitation(task)
        );
        recordStepRoleHistoryFamilyGroupCitationInfluence(
            companion,
            success,
            success ? 0.28D : -0.38D,
            gameTime,
            pos,
            "task-role-history-family-group",
            readPlannerClusterRoleHistoryFamilyGroupCitation(task),
            readPlannerTargetClusterRoleHistoryFamilyGroupCitation(task),
            readPlannerMethodClusterRoleHistoryFamilyGroupCitation(task),
            readPlannerStopClusterRoleHistoryFamilyGroupCitation(task)
        );
        recordStepRoleHistoryFamilyGroupCompetitionCitationInfluence(
            companion,
            success,
            success ? 0.24D : -0.34D,
            gameTime,
            pos,
            "task-role-history-family-group-competition",
            readPlannerClusterRoleHistoryFamilyGroupCompetitionCitation(task),
            readPlannerTargetClusterRoleHistoryFamilyGroupCompetitionCitation(task),
            readPlannerMethodClusterRoleHistoryFamilyGroupCompetitionCitation(task),
            readPlannerStopClusterRoleHistoryFamilyGroupCompetitionCitation(task)
        );
        recordStepRoleHistoryFamilyGroupTrendCitationInfluence(
            companion,
            success,
            success ? 0.22D : -0.32D,
            gameTime,
            pos,
            "task-role-history-family-group-trend",
            readPlannerClusterRoleHistoryFamilyGroupTrendCitation(task),
            readPlannerTargetClusterRoleHistoryFamilyGroupTrendCitation(task),
            readPlannerMethodClusterRoleHistoryFamilyGroupTrendCitation(task),
            readPlannerStopClusterRoleHistoryFamilyGroupTrendCitation(task)
        );
        recordStepRoleReasoningSummaryCitationInfluence(
            companion,
            actionHint,
            success,
            success ? 0.18D : -0.28D,
            gameTime,
            pos,
            "task-role-reasoning-summary",
            readPlannerClusterRoleReasoningSummaryCitation(task),
            readPlannerTargetClusterRoleReasoningSummaryCitation(task),
            readPlannerMethodClusterRoleReasoningSummaryCitation(task),
            readPlannerStopClusterRoleReasoningSummaryCitation(task)
        );
        recordStepRoleReasoningSummaryFamilyCitationInfluence(
            companion,
            success,
            success ? 0.16D : -0.26D,
            gameTime,
            pos,
            "task-role-reasoning-summary-family",
            readPlannerClusterRoleReasoningSummaryFamilyCitation(task),
            readPlannerTargetClusterRoleReasoningSummaryFamilyCitation(task),
            readPlannerMethodClusterRoleReasoningSummaryFamilyCitation(task),
            readPlannerStopClusterRoleReasoningSummaryFamilyCitation(task)
        );
        recordStepRoleReasoningSummaryFamilyGroupCitationInfluence(
            companion,
            success,
            success ? 0.14D : -0.24D,
            gameTime,
            pos,
            "task-role-reasoning-summary-family-group",
            readPlannerClusterRoleReasoningSummaryFamilyGroupCitation(task),
            readPlannerTargetClusterRoleReasoningSummaryFamilyGroupCitation(task),
            readPlannerMethodClusterRoleReasoningSummaryFamilyGroupCitation(task),
            readPlannerStopClusterRoleReasoningSummaryFamilyGroupCitation(task)
        );
        recordStepRoleReasoningSummaryFamilyTrendCitationInfluence(
            companion,
            success,
            success ? 0.12D : -0.22D,
            gameTime,
            pos,
            "task-role-reasoning-summary-family-trend",
            readPlannerClusterRoleReasoningSummaryFamilyTrendCitation(task),
            readPlannerTargetClusterRoleReasoningSummaryFamilyTrendCitation(task),
            readPlannerMethodClusterRoleReasoningSummaryFamilyTrendCitation(task),
            readPlannerStopClusterRoleReasoningSummaryFamilyTrendCitation(task)
        );
        recordActionBindingClusterInfluence(
            companion,
            companion.getBehaviorSettings().getPlannerActionClusterBindings(),
            task.actionId(),
            actionHint,
            targetHint,
            success,
            gameTime,
            pos,
            "task-action-binding"
        );
    }

    private void recordRetrievedBundleEpisodeInfluence(CompanionEntity companion, LearningEpisodeOutcome outcome, long gameTime, BlockPos pos) {
        if (companion.getBehaviorSettings().getPlannerRetrievedBundleKey().isBlank()) {
            return;
        }
        double delta = retrievalBundleInfluenceDelta(outcome.success(), outcome.successCount(), outcome.failureCount(), false);
        companion.getMemorySystem().recordStrategyValue(
            retrievalBundleScoreKey(companion.getBehaviorSettings().getPlannerRetrievedBundleKey()),
            delta,
            gameTime,
            pos,
            "Retrieved bundle episode influence: key=" + companion.getBehaviorSettings().getPlannerRetrievedBundleKey()
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                + ", summary=" + blankToDash(companion.getBehaviorSettings().getPlannerRetrievedBundleSummary())
        );
    }

    private void recordReliedComponentEpisodeInfluence(CompanionEntity companion, LearningEpisodeOutcome outcome, long gameTime, BlockPos pos) {
        String actionHint = actionHintForActionId(outcome.lastActionId());
        String targetHint = normalizeTargetHint(outcome.target());
        int stepIndex = Math.max(1, outcome.lastStepIndex());
        String stepArgSignature = normalizeStepArgSignature(outcome.lastStepArgSignature());
        RoleRuntimeEvidence evidence = buildRoleRuntimeEvidence(
            companion,
            outcome.lastActionId(),
            targetHint,
            outcome.success(),
            outcome.lastOutcomeKind(),
            outcome.lastDetail()
        );
        List<StoredReliedComponent> linkedComponents = selectStepLinkedStoredComponents(
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentKeys(),
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentSummaries(),
            actionHint,
            targetHint,
            stepArgSignature,
            outcome.lastStepMemoryCitations()
        );
        for (StoredReliedComponent component : linkedComponents) {
            double rationaleScore = reliedComponentRationaleScore(component.summary());
            double delta = retrievalComponentInfluenceDelta(
                outcome.success(),
                rationaleScore,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            );
            recordReliedComponentInfluence(
                companion,
                component,
                actionHint,
                targetHint,
                stepIndex,
                stepArgSignature,
                delta,
                gameTime,
                pos,
                "episode",
                evidence,
                outcome.lastStepTargetMemoryCitations(),
                outcome.lastStepMethodMemoryCitations(),
                outcome.lastStepStopConditionMemoryCitations(),
                outcome.lastStepTargetRationale(),
                outcome.lastStepMethodRationale(),
                outcome.lastStepStopConditionRationale()
            );
        }
        recordStepBoundClusterInfluence(
            companion,
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentKeys(),
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentSummaries(),
            actionHint,
            targetHint,
            stepIndex,
            stepArgSignature,
            retrievalComponentInfluenceDelta(
                outcome.success(),
                1.5D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 1.20D,
            gameTime,
            pos,
            "episode-cluster-step",
            evidence,
            outcome.lastStepClusterCitations(),
            outcome.lastStepSelectedClusterCitation(),
            outcome.lastStepTargetClusterCitations(),
            outcome.lastStepSelectedTargetClusterCitation(),
            outcome.lastStepMethodClusterCitations(),
            outcome.lastStepSelectedMethodClusterCitation(),
            outcome.lastStepStopConditionClusterCitations(),
            outcome.lastStepSelectedStopConditionClusterCitation(),
            outcome.lastStepTargetRationale(),
            outcome.lastStepMethodRationale(),
            outcome.lastStepStopConditionRationale()
        );
        recordStepEvidenceCitationInfluence(
            companion,
            outcome.lastActionId(),
            actionHint,
            targetHint,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                1.2D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ),
            gameTime,
            pos,
            "episode-cluster-evidence",
            outcome.lastStepClusterEvidenceCitation(),
            outcome.lastStepTargetClusterEvidenceCitation(),
            outcome.lastStepMethodClusterEvidenceCitation(),
            outcome.lastStepStopConditionClusterEvidenceCitation()
        );
        recordStepEvidenceMotifCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                1.0D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.92D,
            gameTime,
            pos,
            "episode-cluster-evidence-motif",
            outcome.lastStepClusterEvidenceMotifCitation(),
            outcome.lastStepTargetClusterEvidenceMotifCitation(),
            outcome.lastStepMethodClusterEvidenceMotifCitation(),
            outcome.lastStepStopConditionClusterEvidenceMotifCitation()
        );
        recordStepRoleHistoryClusterCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.94D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.88D,
            gameTime,
            pos,
            "episode-role-history",
            outcome.lastStepClusterRoleHistoryCitation(),
            outcome.lastStepTargetClusterRoleHistoryCitation(),
            outcome.lastStepMethodClusterRoleHistoryCitation(),
            outcome.lastStepStopConditionClusterRoleHistoryCitation()
        );
        recordStepRoleHistoryFamilyCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.88D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.84D,
            gameTime,
            pos,
            "episode-role-history-family",
            outcome.lastStepClusterRoleHistoryFamilyCitation(),
            outcome.lastStepTargetClusterRoleHistoryFamilyCitation(),
            outcome.lastStepMethodClusterRoleHistoryFamilyCitation(),
            outcome.lastStepStopConditionClusterRoleHistoryFamilyCitation()
        );
        recordStepRoleHistoryFamilyGroupCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.84D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.80D,
            gameTime,
            pos,
            "episode-role-history-family-group",
            outcome.lastStepClusterRoleHistoryFamilyGroupCitation(),
            outcome.lastStepTargetClusterRoleHistoryFamilyGroupCitation(),
            outcome.lastStepMethodClusterRoleHistoryFamilyGroupCitation(),
            outcome.lastStepStopConditionClusterRoleHistoryFamilyGroupCitation()
        );
        recordStepRoleHistoryFamilyGroupCompetitionCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.84D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.74D,
            gameTime,
            pos,
            "episode-role-history-family-group-competition",
            outcome.lastStepClusterRoleHistoryFamilyGroupCompetitionCitation(),
            outcome.lastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation(),
            outcome.lastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation(),
            outcome.lastStepStopConditionClusterRoleHistoryFamilyGroupCompetitionCitation()
        );
        recordStepRoleHistoryFamilyGroupTrendCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.84D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.68D,
            gameTime,
            pos,
            "episode-role-history-family-group-trend",
            outcome.lastStepClusterRoleHistoryFamilyGroupTrendCitation(),
            outcome.lastStepTargetClusterRoleHistoryFamilyGroupTrendCitation(),
            outcome.lastStepMethodClusterRoleHistoryFamilyGroupTrendCitation(),
            outcome.lastStepStopConditionClusterRoleHistoryFamilyGroupTrendCitation()
        );
        recordStepRoleReasoningSummaryCitationInfluence(
            companion,
            actionHint,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.84D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.62D,
            gameTime,
            pos,
            "episode-role-reasoning-summary",
            outcome.lastStepClusterRoleReasoningSummaryCitation(),
            outcome.lastStepTargetClusterRoleReasoningSummaryCitation(),
            outcome.lastStepMethodClusterRoleReasoningSummaryCitation(),
            outcome.lastStepStopConditionClusterRoleReasoningSummaryCitation()
        );
        recordStepRoleReasoningSummaryFamilyCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.82D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.58D,
            gameTime,
            pos,
            "episode-role-reasoning-summary-family",
            outcome.lastStepClusterRoleReasoningSummaryFamilyCitation(),
            outcome.lastStepTargetClusterRoleReasoningSummaryFamilyCitation(),
            outcome.lastStepMethodClusterRoleReasoningSummaryFamilyCitation(),
            outcome.lastStepStopConditionClusterRoleReasoningSummaryFamilyCitation()
        );
        recordStepRoleReasoningSummaryFamilyGroupCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.78D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.54D,
            gameTime,
            pos,
            "episode-role-reasoning-summary-family-group",
            outcome.lastStepClusterRoleReasoningSummaryFamilyGroupCitation(),
            outcome.lastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation(),
            outcome.lastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation(),
            outcome.lastStepStopConditionClusterRoleReasoningSummaryFamilyGroupCitation()
        );
        recordStepRoleReasoningSummaryFamilyTrendCitationInfluence(
            companion,
            outcome.success(),
            retrievalComponentInfluenceDelta(
                outcome.success(),
                0.74D,
                outcome.successCount(),
                outcome.failureCount(),
                "queue-idle".equals(outcome.finishedReason()) && outcome.success()
            ) * 0.50D,
            gameTime,
            pos,
            "episode-role-reasoning-summary-family-trend",
            outcome.lastStepClusterRoleReasoningSummaryFamilyTrendCitation(),
            outcome.lastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation(),
            outcome.lastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation(),
            outcome.lastStepStopConditionClusterRoleReasoningSummaryFamilyTrendCitation()
        );
        recordActionBindingClusterInfluence(
            companion,
            companion.getBehaviorSettings().getPlannerActionClusterBindings(),
            outcome.lastActionId(),
            actionHint,
            targetHint,
            outcome.success(),
            gameTime,
            pos,
            "episode-action-binding"
        );
    }

    private void recordRetrievedBundleSatisfactionInfluence(CompanionEntity companion, CompanionTask task, boolean positive, long gameTime, BlockPos pos) {
        if (companion.getBehaviorSettings().getCompletedPlannerRetrievedBundleKey().isBlank()) {
            return;
        }
        double delta = retrievalBundleInfluenceDelta(positive, positive ? 1 : 0, positive ? 0 : 1, positive);
        companion.getMemorySystem().recordStrategyValue(
            retrievalBundleScoreKey(companion.getBehaviorSettings().getCompletedPlannerRetrievedBundleKey()),
            delta,
            gameTime,
            pos,
            "Retrieved bundle satisfaction influence: key=" + companion.getBehaviorSettings().getCompletedPlannerRetrievedBundleKey()
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                + ", summary=" + blankToDash(companion.getBehaviorSettings().getCompletedPlannerRetrievedBundleSummary())
        );
    }

    private void recordReliedComponentSatisfactionInfluence(CompanionEntity companion, CompanionTask task, boolean positive, long gameTime, BlockPos pos) {
        String actionHint = actionHintForActionId(task.actionId());
        String targetHint = targetHintForTask(task);
        int stepIndex = plannerStepIndex(task);
        String stepArgSignature = plannerStepArgSignature(task);
        RoleRuntimeEvidence evidence = buildRoleRuntimeEvidence(
            companion,
            task.actionId(),
            targetHint,
            positive,
            companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
                .filter(result -> result.matches(task.id(), task.actionId()))
                .map(dev.aicompanion.mod.behavior.RuntimeTaskResult::outcomeKind)
                .orElse(""),
            companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
                .filter(result -> result.matches(task.id(), task.actionId()))
                .map(dev.aicompanion.mod.behavior.RuntimeTaskResult::detail)
                .orElse("")
        );
        List<StoredReliedComponent> linkedComponents = selectStepLinkedStoredComponents(
            companion.getBehaviorSettings().getCompletedPlannerReliedMemoryComponentKeys(),
            companion.getBehaviorSettings().getCompletedPlannerReliedMemoryComponentSummaries(),
            actionHint,
            targetHint,
            stepArgSignature,
            readPlannerStepMemoryCitations(task)
        );
        for (StoredReliedComponent component : linkedComponents) {
            double delta = retrievalComponentInfluenceDelta(positive, reliedComponentRationaleScore(component.summary()), positive ? 1 : 0, positive ? 0 : 1, positive);
            recordReliedComponentInfluence(
                companion,
                component,
                actionHint,
                targetHint,
                stepIndex,
                stepArgSignature,
                delta,
                gameTime,
                pos,
                "satisfaction",
                evidence,
                readPlannerTargetMemoryCitations(task),
                readPlannerMethodMemoryCitations(task),
                readPlannerStopMemoryCitations(task),
                readPlannerRoleRationale(task, "planner_step_target_rationale"),
                readPlannerRoleRationale(task, "planner_step_method_rationale"),
                readPlannerRoleRationale(task, "planner_step_stop_rationale")
            );
        }
        recordStepBoundClusterInfluence(
            companion,
            companion.getBehaviorSettings().getCompletedPlannerReliedMemoryComponentKeys(),
            companion.getBehaviorSettings().getCompletedPlannerReliedMemoryComponentSummaries(),
            actionHint,
            targetHint,
            stepIndex,
            stepArgSignature,
            retrievalComponentInfluenceDelta(positive, 1.5D, positive ? 1 : 0, positive ? 0 : 1, positive) * 1.20D,
            gameTime,
            pos,
            "satisfaction-cluster-step",
            evidence,
            readPlannerStepClusterCitations(task),
            readPlannerSelectedClusterCitation(task),
            readPlannerTargetClusterCitations(task),
            readPlannerSelectedTargetClusterCitation(task),
            readPlannerMethodClusterCitations(task),
            readPlannerSelectedMethodClusterCitation(task),
            readPlannerStopClusterCitations(task),
            readPlannerSelectedStopClusterCitation(task),
            readPlannerRoleRationale(task, "planner_step_target_rationale"),
            readPlannerRoleRationale(task, "planner_step_method_rationale"),
            readPlannerRoleRationale(task, "planner_step_stop_rationale")
        );
        recordStepEvidenceCitationInfluence(
            companion,
            task.actionId(),
            actionHint,
            targetHint,
            positive,
            positive ? 0.48D : -0.58D,
            gameTime,
            pos,
            "satisfaction-cluster-evidence",
            readPlannerClusterEvidenceCitation(task),
            readPlannerTargetClusterEvidenceCitation(task),
            readPlannerMethodClusterEvidenceCitation(task),
            readPlannerStopClusterEvidenceCitation(task)
        );
        recordStepEvidenceMotifCitationInfluence(
            companion,
            positive,
            positive ? 0.40D : -0.50D,
            gameTime,
            pos,
            "satisfaction-cluster-evidence-motif",
            readPlannerClusterEvidenceMotifCitation(task),
            readPlannerTargetClusterEvidenceMotifCitation(task),
            readPlannerMethodClusterEvidenceMotifCitation(task),
            readPlannerStopClusterEvidenceMotifCitation(task)
        );
        recordStepRoleHistoryClusterCitationInfluence(
            companion,
            positive,
            positive ? 0.36D : -0.46D,
            gameTime,
            pos,
            "satisfaction-role-history",
            readPlannerClusterRoleHistoryCitation(task),
            readPlannerTargetClusterRoleHistoryCitation(task),
            readPlannerMethodClusterRoleHistoryCitation(task),
            readPlannerStopClusterRoleHistoryCitation(task)
        );
        recordStepRoleHistoryFamilyCitationInfluence(
            companion,
            positive,
            positive ? 0.32D : -0.42D,
            gameTime,
            pos,
            "satisfaction-role-history-family",
            readPlannerClusterRoleHistoryFamilyCitation(task),
            readPlannerTargetClusterRoleHistoryFamilyCitation(task),
            readPlannerMethodClusterRoleHistoryFamilyCitation(task),
            readPlannerStopClusterRoleHistoryFamilyCitation(task)
        );
        recordStepRoleHistoryFamilyGroupCitationInfluence(
            companion,
            positive,
            positive ? 0.28D : -0.38D,
            gameTime,
            pos,
            "satisfaction-role-history-family-group",
            readPlannerClusterRoleHistoryFamilyGroupCitation(task),
            readPlannerTargetClusterRoleHistoryFamilyGroupCitation(task),
            readPlannerMethodClusterRoleHistoryFamilyGroupCitation(task),
            readPlannerStopClusterRoleHistoryFamilyGroupCitation(task)
        );
        recordStepRoleHistoryFamilyGroupCompetitionCitationInfluence(
            companion,
            positive,
            positive ? 0.24D : -0.34D,
            gameTime,
            pos,
            "satisfaction-role-history-family-group-competition",
            readPlannerClusterRoleHistoryFamilyGroupCompetitionCitation(task),
            readPlannerTargetClusterRoleHistoryFamilyGroupCompetitionCitation(task),
            readPlannerMethodClusterRoleHistoryFamilyGroupCompetitionCitation(task),
            readPlannerStopClusterRoleHistoryFamilyGroupCompetitionCitation(task)
        );
        recordStepRoleHistoryFamilyGroupTrendCitationInfluence(
            companion,
            positive,
            positive ? 0.20D : -0.30D,
            gameTime,
            pos,
            "satisfaction-role-history-family-group-trend",
            readPlannerClusterRoleHistoryFamilyGroupTrendCitation(task),
            readPlannerTargetClusterRoleHistoryFamilyGroupTrendCitation(task),
            readPlannerMethodClusterRoleHistoryFamilyGroupTrendCitation(task),
            readPlannerStopClusterRoleHistoryFamilyGroupTrendCitation(task)
        );
        recordStepRoleReasoningSummaryCitationInfluence(
            companion,
            actionHint,
            positive,
            positive ? 0.16D : -0.26D,
            gameTime,
            pos,
            "satisfaction-role-reasoning-summary",
            readPlannerClusterRoleReasoningSummaryCitation(task),
            readPlannerTargetClusterRoleReasoningSummaryCitation(task),
            readPlannerMethodClusterRoleReasoningSummaryCitation(task),
            readPlannerStopClusterRoleReasoningSummaryCitation(task)
        );
        recordStepRoleReasoningSummaryFamilyCitationInfluence(
            companion,
            positive,
            positive ? 0.14D : -0.24D,
            gameTime,
            pos,
            "satisfaction-role-reasoning-summary-family",
            readPlannerClusterRoleReasoningSummaryFamilyCitation(task),
            readPlannerTargetClusterRoleReasoningSummaryFamilyCitation(task),
            readPlannerMethodClusterRoleReasoningSummaryFamilyCitation(task),
            readPlannerStopClusterRoleReasoningSummaryFamilyCitation(task)
        );
        recordActionBindingClusterInfluence(
            companion,
            companion.getBehaviorSettings().getCompletedPlannerActionClusterBindings(),
            task.actionId(),
            actionHint,
            targetHint,
            positive,
            gameTime,
            pos,
            "satisfaction-action-binding"
        );
    }

    private void recordActionBindingClusterInfluence(
        CompanionEntity companion,
        List<String> bindings,
        String actionId,
        String actionHint,
        String targetHint,
        boolean success,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (bindings == null || bindings.isEmpty() || actionId == null || actionId.isBlank()) {
            return;
        }
        for (String binding : bindings) {
            ParsedActionClusterBinding parsed = parseActionClusterBinding(binding);
            if (parsed == null || parsed.action().isBlank() || !parsed.action().equals(actionId)) {
                continue;
            }
            String selectedClusterId = clusterIdFromCitation(parsed.clusterCitation());
            double adaptiveScale = adaptiveActionClusterScale(companion, selectedClusterId, actionId, actionHint, targetHint, success);
            double selectedDelta = (success ? 0.78D : -0.92D) * adaptiveScale;
            double roleDelta = (success ? 0.52D : -0.60D) * Math.max(0.70D, adaptiveScale * 0.85D);
            recordExactClusterCitationInfluence(companion, parsed.clusterCitation(), actionHint, targetHint, selectedDelta, gameTime, pos, sourceLabel);
            recordExactClusterCitationInfluence(companion, parsed.targetClusterCitation(), actionHint, targetHint, roleDelta, gameTime, pos, sourceLabel + "-target");
            recordExactClusterCitationInfluence(companion, parsed.methodClusterCitation(), actionHint, targetHint, roleDelta, gameTime, pos, sourceLabel + "-method");
            recordExactClusterCitationInfluence(companion, parsed.stopClusterCitation(), actionHint, targetHint, roleDelta, gameTime, pos, sourceLabel + "-stop");
            recordExactEvidenceCitationInfluence(companion, parsed.clusterEvidenceCitation(), actionId, actionHint, targetHint, success, selectedDelta * 0.90D, gameTime, pos, sourceLabel + "-evidence");
            recordExactEvidenceCitationInfluence(companion, parsed.targetClusterEvidenceCitation(), actionId, actionHint, targetHint, success, roleDelta * 0.80D, gameTime, pos, sourceLabel + "-target-evidence");
            recordExactEvidenceCitationInfluence(companion, parsed.methodClusterEvidenceCitation(), actionId, actionHint, targetHint, success, roleDelta * 0.80D, gameTime, pos, sourceLabel + "-method-evidence");
            recordExactEvidenceCitationInfluence(companion, parsed.stopClusterEvidenceCitation(), actionId, actionHint, targetHint, success, roleDelta * 0.80D, gameTime, pos, sourceLabel + "-stop-evidence");
            recordExactEvidenceMotifCitationInfluence(companion, parsed.clusterEvidenceMotifCitation(), success, selectedDelta * 0.84D, gameTime, pos, sourceLabel + "-evidence-motif");
            recordExactEvidenceMotifCitationInfluence(companion, parsed.targetClusterEvidenceMotifCitation(), success, roleDelta * 0.72D, gameTime, pos, sourceLabel + "-target-evidence-motif");
            recordExactEvidenceMotifCitationInfluence(companion, parsed.methodClusterEvidenceMotifCitation(), success, roleDelta * 0.72D, gameTime, pos, sourceLabel + "-method-evidence-motif");
            recordExactEvidenceMotifCitationInfluence(companion, parsed.stopClusterEvidenceMotifCitation(), success, roleDelta * 0.72D, gameTime, pos, sourceLabel + "-stop-evidence-motif");
            recordExactRoleHistoryClusterCitationInfluence(companion, parsed.clusterRoleHistoryCitation(), success, selectedDelta * 0.80D, gameTime, pos, sourceLabel + "-role-history");
            recordExactRoleHistoryClusterCitationInfluence(companion, parsed.targetClusterRoleHistoryCitation(), success, roleDelta * 0.70D, gameTime, pos, sourceLabel + "-target-role-history");
            recordExactRoleHistoryClusterCitationInfluence(companion, parsed.methodClusterRoleHistoryCitation(), success, roleDelta * 0.70D, gameTime, pos, sourceLabel + "-method-role-history");
            recordExactRoleHistoryClusterCitationInfluence(companion, parsed.stopClusterRoleHistoryCitation(), success, roleDelta * 0.70D, gameTime, pos, sourceLabel + "-stop-role-history");
            recordExactRoleHistoryFamilyCitationInfluence(companion, parsed.clusterRoleHistoryFamilyCitation(), success, selectedDelta * 0.76D, gameTime, pos, sourceLabel + "-role-history-family");
            recordExactRoleHistoryFamilyCitationInfluence(companion, parsed.targetClusterRoleHistoryFamilyCitation(), success, roleDelta * 0.66D, gameTime, pos, sourceLabel + "-target-role-history-family");
            recordExactRoleHistoryFamilyCitationInfluence(companion, parsed.methodClusterRoleHistoryFamilyCitation(), success, roleDelta * 0.66D, gameTime, pos, sourceLabel + "-method-role-history-family");
            recordExactRoleHistoryFamilyCitationInfluence(companion, parsed.stopClusterRoleHistoryFamilyCitation(), success, roleDelta * 0.66D, gameTime, pos, sourceLabel + "-stop-role-history-family");
            recordExactRoleHistoryFamilyGroupCitationInfluence(companion, parsed.clusterRoleHistoryFamilyGroupCitation(), success, selectedDelta * 0.72D, gameTime, pos, sourceLabel + "-role-history-family-group");
            recordExactRoleHistoryFamilyGroupCitationInfluence(companion, parsed.targetClusterRoleHistoryFamilyGroupCitation(), success, roleDelta * 0.62D, gameTime, pos, sourceLabel + "-target-role-history-family-group");
            recordExactRoleHistoryFamilyGroupCitationInfluence(companion, parsed.methodClusterRoleHistoryFamilyGroupCitation(), success, roleDelta * 0.62D, gameTime, pos, sourceLabel + "-method-role-history-family-group");
            recordExactRoleHistoryFamilyGroupCitationInfluence(companion, parsed.stopClusterRoleHistoryFamilyGroupCitation(), success, roleDelta * 0.62D, gameTime, pos, sourceLabel + "-stop-role-history-family-group");
            recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(companion, parsed.clusterRoleHistoryFamilyGroupCompetitionCitation(), success, selectedDelta * 0.68D, gameTime, pos, sourceLabel + "-role-history-family-group-competition");
            recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(companion, parsed.targetClusterRoleHistoryFamilyGroupCompetitionCitation(), success, roleDelta * 0.58D, gameTime, pos, sourceLabel + "-target-role-history-family-group-competition");
            recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(companion, parsed.methodClusterRoleHistoryFamilyGroupCompetitionCitation(), success, roleDelta * 0.58D, gameTime, pos, sourceLabel + "-method-role-history-family-group-competition");
            recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(companion, parsed.stopClusterRoleHistoryFamilyGroupCompetitionCitation(), success, roleDelta * 0.58D, gameTime, pos, sourceLabel + "-stop-role-history-family-group-competition");
            recordExactRoleHistoryFamilyGroupTrendCitationInfluence(companion, parsed.clusterRoleHistoryFamilyGroupTrendCitation(), success, selectedDelta * 0.64D, gameTime, pos, sourceLabel + "-role-history-family-group-trend");
            recordExactRoleHistoryFamilyGroupTrendCitationInfluence(companion, parsed.targetClusterRoleHistoryFamilyGroupTrendCitation(), success, roleDelta * 0.54D, gameTime, pos, sourceLabel + "-target-role-history-family-group-trend");
            recordExactRoleHistoryFamilyGroupTrendCitationInfluence(companion, parsed.methodClusterRoleHistoryFamilyGroupTrendCitation(), success, roleDelta * 0.54D, gameTime, pos, sourceLabel + "-method-role-history-family-group-trend");
            recordExactRoleHistoryFamilyGroupTrendCitationInfluence(companion, parsed.stopClusterRoleHistoryFamilyGroupTrendCitation(), success, roleDelta * 0.54D, gameTime, pos, sourceLabel + "-stop-role-history-family-group-trend");
            recordExactRoleReasoningSummaryCitationInfluence(companion, parsed.clusterRoleReasoningSummaryCitation(), actionHint, success, selectedDelta * 0.58D, gameTime, pos, sourceLabel + "-role-reasoning-summary");
            recordExactRoleReasoningSummaryCitationInfluence(companion, parsed.targetClusterRoleReasoningSummaryCitation(), actionHint, success, roleDelta * 0.50D, gameTime, pos, sourceLabel + "-target-role-reasoning-summary");
            recordExactRoleReasoningSummaryCitationInfluence(companion, parsed.methodClusterRoleReasoningSummaryCitation(), actionHint, success, roleDelta * 0.50D, gameTime, pos, sourceLabel + "-method-role-reasoning-summary");
            recordExactRoleReasoningSummaryCitationInfluence(companion, parsed.stopClusterRoleReasoningSummaryCitation(), actionHint, success, roleDelta * 0.50D, gameTime, pos, sourceLabel + "-stop-role-reasoning-summary");
            recordExactRoleReasoningSummaryFamilyCitationInfluence(companion, parsed.clusterRoleReasoningSummaryFamilyCitation(), success, selectedDelta * 0.54D, gameTime, pos, sourceLabel + "-role-reasoning-summary-family");
            recordExactRoleReasoningSummaryFamilyCitationInfluence(companion, parsed.targetClusterRoleReasoningSummaryFamilyCitation(), success, roleDelta * 0.46D, gameTime, pos, sourceLabel + "-target-role-reasoning-summary-family");
            recordExactRoleReasoningSummaryFamilyCitationInfluence(companion, parsed.methodClusterRoleReasoningSummaryFamilyCitation(), success, roleDelta * 0.46D, gameTime, pos, sourceLabel + "-method-role-reasoning-summary-family");
            recordExactRoleReasoningSummaryFamilyCitationInfluence(companion, parsed.stopClusterRoleReasoningSummaryFamilyCitation(), success, roleDelta * 0.46D, gameTime, pos, sourceLabel + "-stop-role-reasoning-summary-family");
            recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(companion, parsed.clusterRoleReasoningSummaryFamilyGroupCitation(), success, selectedDelta * 0.50D, gameTime, pos, sourceLabel + "-role-reasoning-summary-family-group");
            recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(companion, parsed.targetClusterRoleReasoningSummaryFamilyGroupCitation(), success, roleDelta * 0.42D, gameTime, pos, sourceLabel + "-target-role-reasoning-summary-family-group");
            recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(companion, parsed.methodClusterRoleReasoningSummaryFamilyGroupCitation(), success, roleDelta * 0.42D, gameTime, pos, sourceLabel + "-method-role-reasoning-summary-family-group");
            recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(companion, parsed.stopClusterRoleReasoningSummaryFamilyGroupCitation(), success, roleDelta * 0.42D, gameTime, pos, sourceLabel + "-stop-role-reasoning-summary-family-group");
            recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(companion, parsed.clusterRoleReasoningSummaryFamilyTrendCitation(), success, selectedDelta * 0.46D, gameTime, pos, sourceLabel + "-role-reasoning-summary-family-trend");
            recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(companion, parsed.targetClusterRoleReasoningSummaryFamilyTrendCitation(), success, roleDelta * 0.38D, gameTime, pos, sourceLabel + "-target-role-reasoning-summary-family-trend");
            recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(companion, parsed.methodClusterRoleReasoningSummaryFamilyTrendCitation(), success, roleDelta * 0.38D, gameTime, pos, sourceLabel + "-method-role-reasoning-summary-family-trend");
            recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(companion, parsed.stopClusterRoleReasoningSummaryFamilyTrendCitation(), success, roleDelta * 0.38D, gameTime, pos, sourceLabel + "-stop-role-reasoning-summary-family-trend");
            recordAdaptiveActionClusterWeight(companion, selectedClusterId, actionId, actionHint, targetHint, success, gameTime, pos, sourceLabel);
        }
    }

    private void recordExactClusterCitationInfluence(
        CompanionEntity companion,
        String clusterCitation,
        String actionHint,
        String targetHint,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (clusterCitation == null || clusterCitation.isBlank()) {
            return;
        }
        String clusterId = clusterIdFromCitation(clusterCitation);
        if (clusterId.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            persistentClusterCitationScoreKey(clusterId),
            delta,
            gameTime,
            pos,
            "Exact action-cluster influence: id=" + clusterId
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        if (!actionHint.isBlank()) {
            companion.getMemorySystem().recordStrategyValue(
                persistentClusterCitationActionScoreKey(clusterId, actionHint),
                delta,
                gameTime,
                pos,
                "Exact action-cluster action influence: id=" + clusterId
                    + ", source=" + sourceLabel
                    + ", action=" + actionHint
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
            );
        }
        if (!actionHint.isBlank() && !targetHint.isBlank()) {
            companion.getMemorySystem().recordStrategyValue(
                persistentClusterCitationActionTargetScoreKey(clusterId, actionHint, targetHint),
                delta,
                gameTime,
                pos,
                "Exact action-cluster target influence: id=" + clusterId
                    + ", source=" + sourceLabel
                    + ", action=" + actionHint
                    + ", target=" + targetHint
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
            );
        }
    }

    private void recordExactEvidenceCitationInfluence(
        CompanionEntity companion,
        String evidenceCitation,
        String actionId,
        String actionHint,
        String targetHint,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (companion == null || evidenceCitation == null || evidenceCitation.isBlank()) {
            return;
        }
        double adaptiveScale = adaptiveEvidenceCitationScale(companion, evidenceCitation, actionId, actionHint, targetHint, success);
        double appliedDelta = delta * adaptiveScale;
        companion.getMemorySystem().recordStrategyValue(
            evidenceCitation,
            appliedDelta,
            gameTime,
            pos,
            "Exact cluster-evidence influence: key=" + evidenceCitation
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
        recordAdaptiveEvidenceCitationWeight(companion, evidenceCitation, actionId, actionHint, targetHint, success, gameTime, pos, sourceLabel);
        recordEvidenceMotifInfluence(companion, evidenceCitation, actionId, actionHint, targetHint, success, appliedDelta, gameTime, pos, sourceLabel);
    }

    private void recordEvidenceMotifInfluence(
        CompanionEntity companion,
        String evidenceCitation,
        String actionId,
        String actionHint,
        String targetHint,
        boolean success,
        double appliedDelta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (companion == null || evidenceCitation == null || evidenceCitation.isBlank()) {
            return;
        }
        String resolvedActionHint = actionHint == null || actionHint.isBlank()
            ? normalizeActionHint(actionId)
            : normalizeBundlePart(actionHint, "");
        String resolvedTargetHint = normalizeTargetHint(targetHint);
        String inventoryHint = inferInventoryHint(companion.getBehaviorSettings().getLastInventorySummary(), resolvedTargetHint);
        String supportHint = supportHintForPlanningBias(companion);
        String contextBucket = contextBucket(inventoryHint, supportHint, companion.getBehaviorSettings().getLastDangerScore() >= 0.6D);
        String evidenceKind = evidenceKindForCitation(evidenceCitation);
        String motifKey = evidenceMotifKey(resolvedActionHint, resolvedTargetHint, contextBucket, evidenceKind, success ? "reuse" : "avoid");
        double motifDelta = appliedDelta * 0.72D;
        companion.getMemorySystem().recordStrategyValue(
            evidenceMotifWeightKey(motifKey),
            motifDelta,
            gameTime,
            pos,
            "Evidence motif influence: motif=" + motifKey
                + ", evidence=" + evidenceCitation
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", motifDelta)
        );
    }

    private void recordExactEvidenceMotifCitationInfluence(
        CompanionEntity companion,
        String motifCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String motifKey = motifKeyFromCitation(motifCitation);
        if (companion == null || motifKey.isBlank()) {
            return;
        }
        double appliedDelta = success ? delta : delta * 1.08D;
        companion.getMemorySystem().recordStrategyValue(
            evidenceMotifWeightKey(motifKey),
            appliedDelta,
            gameTime,
            pos,
            "Exact evidence-motif citation influence: motif=" + motifKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
    }

    private void recordStepEvidenceCitationInfluence(
        CompanionEntity companion,
        String actionId,
        String actionHint,
        String targetHint,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterEvidenceCitation,
        String targetClusterEvidenceCitation,
        String methodClusterEvidenceCitation,
        String stopClusterEvidenceCitation
    ) {
        recordExactEvidenceCitationInfluence(companion, clusterEvidenceCitation, actionId, actionHint, targetHint, success, delta, gameTime, pos, sourceLabel);
        recordExactEvidenceCitationInfluence(companion, targetClusterEvidenceCitation, actionId, actionHint, targetHint, success, delta * 0.85D, gameTime, pos, sourceLabel + "-target");
        recordExactEvidenceCitationInfluence(companion, methodClusterEvidenceCitation, actionId, actionHint, targetHint, success, delta * 0.85D, gameTime, pos, sourceLabel + "-method");
        recordExactEvidenceCitationInfluence(companion, stopClusterEvidenceCitation, actionId, actionHint, targetHint, success, delta * 0.85D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepEvidenceMotifCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterEvidenceMotifCitation,
        String targetClusterEvidenceMotifCitation,
        String methodClusterEvidenceMotifCitation,
        String stopClusterEvidenceMotifCitation
    ) {
        recordExactEvidenceMotifCitationInfluence(companion, clusterEvidenceMotifCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactEvidenceMotifCitationInfluence(companion, targetClusterEvidenceMotifCitation, success, delta * 0.85D, gameTime, pos, sourceLabel + "-target");
        recordExactEvidenceMotifCitationInfluence(companion, methodClusterEvidenceMotifCitation, success, delta * 0.85D, gameTime, pos, sourceLabel + "-method");
        recordExactEvidenceMotifCitationInfluence(companion, stopClusterEvidenceMotifCitation, success, delta * 0.85D, gameTime, pos, sourceLabel + "-stop");
        recordEvidenceMotifRoleFamilyInfluence(companion, "step", clusterEvidenceMotifCitation, success, delta * 0.75D, gameTime, pos, sourceLabel + "-family");
        recordEvidenceMotifRoleFamilyInfluence(companion, "target", targetClusterEvidenceMotifCitation, success, delta * 0.72D, gameTime, pos, sourceLabel + "-target-family");
        recordEvidenceMotifRoleFamilyInfluence(companion, "method", methodClusterEvidenceMotifCitation, success, delta * 0.72D, gameTime, pos, sourceLabel + "-method-family");
        recordEvidenceMotifRoleFamilyInfluence(companion, "stop", stopClusterEvidenceMotifCitation, success, delta * 0.72D, gameTime, pos, sourceLabel + "-stop-family");
    }

    private void recordStepRoleHistoryClusterCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleHistoryCitation,
        String targetClusterRoleHistoryCitation,
        String methodClusterRoleHistoryCitation,
        String stopClusterRoleHistoryCitation
    ) {
        recordExactRoleHistoryClusterCitationInfluence(companion, clusterRoleHistoryCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleHistoryClusterCitationInfluence(companion, targetClusterRoleHistoryCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleHistoryClusterCitationInfluence(companion, methodClusterRoleHistoryCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleHistoryClusterCitationInfluence(companion, stopClusterRoleHistoryCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepRoleHistoryFamilyCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleHistoryFamilyCitation,
        String targetClusterRoleHistoryFamilyCitation,
        String methodClusterRoleHistoryFamilyCitation,
        String stopClusterRoleHistoryFamilyCitation
    ) {
        recordExactRoleHistoryFamilyCitationInfluence(companion, clusterRoleHistoryFamilyCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleHistoryFamilyCitationInfluence(companion, targetClusterRoleHistoryFamilyCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleHistoryFamilyCitationInfluence(companion, methodClusterRoleHistoryFamilyCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleHistoryFamilyCitationInfluence(companion, stopClusterRoleHistoryFamilyCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepRoleHistoryFamilyGroupCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleHistoryFamilyGroupCitation,
        String targetClusterRoleHistoryFamilyGroupCitation,
        String methodClusterRoleHistoryFamilyGroupCitation,
        String stopClusterRoleHistoryFamilyGroupCitation
    ) {
        recordExactRoleHistoryFamilyGroupCitationInfluence(companion, clusterRoleHistoryFamilyGroupCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleHistoryFamilyGroupCitationInfluence(companion, targetClusterRoleHistoryFamilyGroupCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleHistoryFamilyGroupCitationInfluence(companion, methodClusterRoleHistoryFamilyGroupCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleHistoryFamilyGroupCitationInfluence(companion, stopClusterRoleHistoryFamilyGroupCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepRoleHistoryFamilyGroupCompetitionCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleHistoryFamilyGroupCompetitionCitation,
        String targetClusterRoleHistoryFamilyGroupCompetitionCitation,
        String methodClusterRoleHistoryFamilyGroupCompetitionCitation,
        String stopClusterRoleHistoryFamilyGroupCompetitionCitation
    ) {
        recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(companion, clusterRoleHistoryFamilyGroupCompetitionCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(companion, targetClusterRoleHistoryFamilyGroupCompetitionCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(companion, methodClusterRoleHistoryFamilyGroupCompetitionCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(companion, stopClusterRoleHistoryFamilyGroupCompetitionCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepRoleHistoryFamilyGroupTrendCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleHistoryFamilyGroupTrendCitation,
        String targetClusterRoleHistoryFamilyGroupTrendCitation,
        String methodClusterRoleHistoryFamilyGroupTrendCitation,
        String stopClusterRoleHistoryFamilyGroupTrendCitation
    ) {
        recordExactRoleHistoryFamilyGroupTrendCitationInfluence(companion, clusterRoleHistoryFamilyGroupTrendCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleHistoryFamilyGroupTrendCitationInfluence(companion, targetClusterRoleHistoryFamilyGroupTrendCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleHistoryFamilyGroupTrendCitationInfluence(companion, methodClusterRoleHistoryFamilyGroupTrendCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleHistoryFamilyGroupTrendCitationInfluence(companion, stopClusterRoleHistoryFamilyGroupTrendCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepRoleReasoningSummaryCitationInfluence(
        CompanionEntity companion,
        String actionHint,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleReasoningSummaryCitation,
        String targetClusterRoleReasoningSummaryCitation,
        String methodClusterRoleReasoningSummaryCitation,
        String stopClusterRoleReasoningSummaryCitation
    ) {
        recordExactRoleReasoningSummaryCitationInfluence(companion, clusterRoleReasoningSummaryCitation, actionHint, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleReasoningSummaryCitationInfluence(companion, targetClusterRoleReasoningSummaryCitation, actionHint, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleReasoningSummaryCitationInfluence(companion, methodClusterRoleReasoningSummaryCitation, actionHint, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleReasoningSummaryCitationInfluence(companion, stopClusterRoleReasoningSummaryCitation, actionHint, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepRoleReasoningSummaryFamilyCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleReasoningSummaryFamilyCitation,
        String targetClusterRoleReasoningSummaryFamilyCitation,
        String methodClusterRoleReasoningSummaryFamilyCitation,
        String stopClusterRoleReasoningSummaryFamilyCitation
    ) {
        recordExactRoleReasoningSummaryFamilyCitationInfluence(companion, clusterRoleReasoningSummaryFamilyCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleReasoningSummaryFamilyCitationInfluence(companion, targetClusterRoleReasoningSummaryFamilyCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleReasoningSummaryFamilyCitationInfluence(companion, methodClusterRoleReasoningSummaryFamilyCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleReasoningSummaryFamilyCitationInfluence(companion, stopClusterRoleReasoningSummaryFamilyCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepRoleReasoningSummaryFamilyGroupCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleReasoningSummaryFamilyGroupCitation,
        String targetClusterRoleReasoningSummaryFamilyGroupCitation,
        String methodClusterRoleReasoningSummaryFamilyGroupCitation,
        String stopClusterRoleReasoningSummaryFamilyGroupCitation
    ) {
        recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(companion, clusterRoleReasoningSummaryFamilyGroupCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(companion, targetClusterRoleReasoningSummaryFamilyGroupCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(companion, methodClusterRoleReasoningSummaryFamilyGroupCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(companion, stopClusterRoleReasoningSummaryFamilyGroupCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordStepRoleReasoningSummaryFamilyTrendCitationInfluence(
        CompanionEntity companion,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        String clusterRoleReasoningSummaryFamilyTrendCitation,
        String targetClusterRoleReasoningSummaryFamilyTrendCitation,
        String methodClusterRoleReasoningSummaryFamilyTrendCitation,
        String stopClusterRoleReasoningSummaryFamilyTrendCitation
    ) {
        recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(companion, clusterRoleReasoningSummaryFamilyTrendCitation, success, delta, gameTime, pos, sourceLabel);
        recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(companion, targetClusterRoleReasoningSummaryFamilyTrendCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-target");
        recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(companion, methodClusterRoleReasoningSummaryFamilyTrendCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-method");
        recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(companion, stopClusterRoleReasoningSummaryFamilyTrendCitation, success, delta * 0.82D, gameTime, pos, sourceLabel + "-stop");
    }

    private void recordEvidenceMotifRoleFamilyInfluence(
        CompanionEntity companion,
        String role,
        String motifCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String motifKey = motifKeyFromCitation(motifCitation);
        if (companion == null || motifKey.isBlank() || role == null || role.isBlank()) {
            return;
        }
        double appliedDelta = success ? delta : delta * 1.10D;
        companion.getMemorySystem().recordStrategyValue(
            evidenceMotifRoleFamilyWeightKey(role, motifKey),
            appliedDelta,
            gameTime,
            pos,
            "Evidence motif role-family influence: role=" + role
                + ", motif=" + motifKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
        recordEvidenceMotifRoleHistoryClusterInfluence(companion, role, motifKey, appliedDelta, gameTime, pos, sourceLabel);
    }

    private void recordEvidenceMotifRoleHistoryClusterInfluence(
        CompanionEntity companion,
        String role,
        String motifKey,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String clusterKey = evidenceMotifRoleHistoryClusterWeightKey(role, motifKey);
        if (companion == null || clusterKey.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            clusterKey,
            delta,
            gameTime,
            pos,
            "Evidence motif role-history cluster influence: role=" + role
                + ", motif=" + motifKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
    }

    private void recordExactRoleHistoryClusterCitationInfluence(
        CompanionEntity companion,
        String roleHistoryCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String clusterKey = roleHistoryClusterKeyFromCitation(roleHistoryCitation);
        if (companion == null || clusterKey.isBlank()) {
            return;
        }
        double appliedDelta = success ? Math.abs(delta) : -Math.abs(delta) * 1.06D;
        companion.getMemorySystem().recordStrategyValue(
            clusterKey,
            appliedDelta,
            gameTime,
            pos,
            "Role-history cluster citation influence: cluster=" + clusterKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
        recordRoleHistoryFamilyInfluence(companion, clusterKey, appliedDelta * 0.92D, gameTime, pos, sourceLabel + "-family");
    }

    private void recordRoleHistoryFamilyInfluence(
        CompanionEntity companion,
        String clusterKey,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String familyKey = roleHistoryFamilyKeyFromClusterKey(clusterKey);
        if (companion == null || familyKey.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            familyKey,
            delta,
            gameTime,
            pos,
            "Role-history family influence: family=" + familyKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
    }

    private void recordExactRoleHistoryFamilyCitationInfluence(
        CompanionEntity companion,
        String roleHistoryFamilyCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String familyKey = roleHistoryFamilyKeyFromCitation(roleHistoryFamilyCitation);
        if (companion == null || familyKey.isBlank()) {
            return;
        }
        ParsedRoleHistoryFamilyKey parsedFamily = parseRoleHistoryFamilyKey(familyKey);
        String actionHint = parsedFamily == null ? "" : parsedFamily.actionHint();
        String targetHint = parsedFamily == null ? "" : parsedFamily.targetHint();
        double adaptiveScale = adaptiveRoleHistoryFamilyCitationScale(companion, familyKey, actionHint, targetHint, success);
        double appliedDelta = (success ? Math.abs(delta) : -Math.abs(delta) * 1.06D) * adaptiveScale;
        companion.getMemorySystem().recordStrategyValue(
            familyKey,
            appliedDelta,
            gameTime,
            pos,
            "Role-history family citation influence: family=" + familyKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
        recordRoleHistoryFamilyGroupInfluence(companion, familyKey, appliedDelta * 0.90D, gameTime, pos, sourceLabel + "-group");
        recordAdaptiveRoleHistoryFamilyCitationWeight(companion, familyKey, actionHint, targetHint, success, gameTime, pos, sourceLabel);
    }

    private void recordRoleHistoryFamilyGroupInfluence(
        CompanionEntity companion,
        String familyKey,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String groupKey = roleHistoryFamilyGroupKeyFromFamilyKey(familyKey);
        if (companion == null || groupKey.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            groupKey,
            delta,
            gameTime,
            pos,
            "Role-history family-group influence: group=" + groupKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        recordRoleHistoryFamilyGroupCompetitionInfluence(companion, groupKey, delta * 0.92D, gameTime, pos, sourceLabel + "-competition");
    }

    private double adaptiveRoleHistoryFamilyCitationScale(
        CompanionEntity companion,
        String familyKey,
        String actionHint,
        String targetHint,
        boolean success
    ) {
        if (companion == null || familyKey == null || familyKey.isBlank()) {
            return 1.0D;
        }
        double baseWeight = Math.abs(companion.getMemorySystem().getStrategyValue(roleHistoryFamilyCitationWeightKey(familyKey)));
        double actionWeight = actionHint == null || actionHint.isBlank()
            ? 0.0D
            : Math.abs(companion.getMemorySystem().getStrategyValue(roleHistoryFamilyCitationActionWeightKey(familyKey, actionHint)));
        double targetWeight = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank()
            ? 0.0D
            : Math.abs(companion.getMemorySystem().getStrategyValue(roleHistoryFamilyCitationActionTargetWeightKey(familyKey, actionHint, targetHint)));
        double scale = success
            ? 1.0D + Math.min(0.55D, (baseWeight * 0.10D) + (actionWeight * 0.08D) + (targetWeight * 0.06D))
            : 1.0D + Math.min(0.70D, (baseWeight * 0.12D) + (actionWeight * 0.10D) + (targetWeight * 0.08D));
        return Math.max(0.85D, Math.min(1.75D, scale));
    }

    private void recordAdaptiveRoleHistoryFamilyCitationWeight(
        CompanionEntity companion,
        String familyKey,
        String actionHint,
        String targetHint,
        boolean success,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (companion == null || familyKey == null || familyKey.isBlank()) {
            return;
        }
        double baseDelta = success ? 0.16D : -0.22D;
        companion.getMemorySystem().recordStrategyValue(
            roleHistoryFamilyCitationWeightKey(familyKey),
            baseDelta,
            gameTime,
            pos,
            "Adaptive role-history family weight: family=" + familyKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", baseDelta)
        );
        if (actionHint != null && !actionHint.isBlank()) {
            double actionDelta = success ? 0.18D : -0.24D;
            companion.getMemorySystem().recordStrategyValue(
                roleHistoryFamilyCitationActionWeightKey(familyKey, actionHint),
                actionDelta,
                gameTime,
                pos,
                "Adaptive role-history family action weight: family=" + familyKey
                    + ", action=" + actionHint
                    + ", source=" + sourceLabel
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", actionDelta)
            );
            if (targetHint != null && !targetHint.isBlank()) {
                double targetDelta = success ? 0.20D : -0.26D;
                companion.getMemorySystem().recordStrategyValue(
                    roleHistoryFamilyCitationActionTargetWeightKey(familyKey, actionHint, targetHint),
                    targetDelta,
                    gameTime,
                    pos,
                    "Adaptive role-history family target weight: family=" + familyKey
                        + ", action=" + actionHint
                        + ", target=" + targetHint
                        + ", source=" + sourceLabel
                        + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", targetDelta)
                );
            }
        }
    }

    private void recordExactRoleHistoryFamilyGroupCitationInfluence(
        CompanionEntity companion,
        String roleHistoryFamilyGroupCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String groupKey = roleHistoryFamilyGroupKeyFromCitation(roleHistoryFamilyGroupCitation);
        if (companion == null || groupKey.isBlank()) {
            return;
        }
        double appliedDelta = success ? Math.abs(delta) : -Math.abs(delta) * 1.04D;
        companion.getMemorySystem().recordStrategyValue(
            groupKey,
            appliedDelta,
            gameTime,
            pos,
            "Role-history family-group citation influence: group=" + groupKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
        recordRoleHistoryFamilyGroupCompetitionInfluence(companion, groupKey, appliedDelta * 0.94D, gameTime, pos, sourceLabel + "-competition");
    }

    private void recordExactRoleHistoryFamilyGroupCompetitionCitationInfluence(
        CompanionEntity companion,
        String roleHistoryFamilyGroupCompetitionCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String competitionKey = roleHistoryFamilyGroupCompetitionKeyFromCitation(roleHistoryFamilyGroupCompetitionCitation);
        if (companion == null || competitionKey.isBlank()) {
            return;
        }
        double appliedDelta = success ? Math.abs(delta) : -Math.abs(delta) * 1.05D;
        companion.getMemorySystem().recordStrategyValue(
            competitionKey,
            appliedDelta,
            gameTime,
            pos,
            "Role-history family-group competition citation influence: competition=" + competitionKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
        recordRoleHistoryFamilyGroupTrendInfluence(companion, competitionKey, appliedDelta * 0.92D, gameTime, pos, sourceLabel + "-trend");
    }

    private void recordExactRoleHistoryFamilyGroupTrendCitationInfluence(
        CompanionEntity companion,
        String roleHistoryFamilyGroupTrendCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String trendKey = roleHistoryFamilyGroupTrendKeyFromCitation(roleHistoryFamilyGroupTrendCitation);
        if (companion == null || trendKey.isBlank()) {
            return;
        }
        double appliedDelta = success ? Math.abs(delta) : -Math.abs(delta) * 1.06D;
        companion.getMemorySystem().recordStrategyValue(
            trendKey,
            appliedDelta,
            gameTime,
            pos,
            "Role-history family-group trend citation influence: trend=" + trendKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
    }

    private void recordExactRoleReasoningSummaryCitationInfluence(
        CompanionEntity companion,
        String roleReasoningSummaryCitation,
        String actionHint,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String summaryKey = roleReasoningSummaryKeyFromCitation(roleReasoningSummaryCitation);
        if (companion == null || summaryKey.isBlank()) {
            return;
        }
        double adaptiveScale = adaptiveRoleReasoningSummaryCitationScale(companion, summaryKey, success);
        double appliedDelta = (success ? Math.abs(delta) : -Math.abs(delta) * 1.06D) * adaptiveScale;
        companion.getMemorySystem().recordStrategyValue(
            summaryKey,
            appliedDelta,
            gameTime,
            pos,
            "Role reasoning summary citation influence: summary=" + summaryKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
        companion.getMemorySystem().recordStrategyValue(
            roleReasoningSummaryCitationWeightKey(summaryKey),
            success ? 0.30D * adaptiveScale : -0.36D * adaptiveScale,
            gameTime,
            pos,
            "Role reasoning summary citation weight: summary=" + summaryKey
                + ", source=" + sourceLabel
                + ", scale=" + String.format(java.util.Locale.ROOT, "%.2f", adaptiveScale)
        );
        recordRoleReasoningSummaryFamilyInfluence(companion, summaryKey, actionHint, appliedDelta * 0.92D, gameTime, pos, sourceLabel + "-family");
    }

    private void recordExactRoleReasoningSummaryFamilyCitationInfluence(
        CompanionEntity companion,
        String roleReasoningSummaryFamilyCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String familyKey = roleReasoningSummaryFamilyKeyFromCitation(roleReasoningSummaryFamilyCitation);
        if (companion == null || familyKey.isBlank()) {
            return;
        }
        double appliedDelta = success ? Math.abs(delta) : -Math.abs(delta) * 1.06D;
        companion.getMemorySystem().recordStrategyValue(
            familyKey,
            appliedDelta,
            gameTime,
            pos,
            "Role reasoning summary family citation influence: family=" + familyKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
    }

    private void recordExactRoleReasoningSummaryFamilyGroupCitationInfluence(
        CompanionEntity companion,
        String roleReasoningSummaryFamilyGroupCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String groupKey = roleReasoningSummaryFamilyGroupKeyFromCitation(roleReasoningSummaryFamilyGroupCitation);
        if (companion == null || groupKey.isBlank()) {
            return;
        }
        double appliedDelta = success ? Math.abs(delta) : -Math.abs(delta) * 1.06D;
        companion.getMemorySystem().recordStrategyValue(
            groupKey,
            appliedDelta,
            gameTime,
            pos,
            "Role reasoning summary family-group citation influence: group=" + groupKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
        recordRoleReasoningSummaryFamilyGroupCompetitionInfluence(companion, groupKey, appliedDelta * 0.92D, gameTime, pos, sourceLabel + "-competition");
    }

    private void recordExactRoleReasoningSummaryFamilyTrendCitationInfluence(
        CompanionEntity companion,
        String roleReasoningSummaryFamilyTrendCitation,
        boolean success,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String trendKey = roleReasoningSummaryFamilyTrendKeyFromCitation(roleReasoningSummaryFamilyTrendCitation);
        if (companion == null || trendKey.isBlank()) {
            return;
        }
        double appliedDelta = success ? Math.abs(delta) : -Math.abs(delta) * 1.06D;
        companion.getMemorySystem().recordStrategyValue(
            trendKey,
            appliedDelta,
            gameTime,
            pos,
            "Role reasoning summary family-trend citation influence: trend=" + trendKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", appliedDelta)
        );
    }

    private double adaptiveRoleReasoningSummaryCitationScale(
        CompanionEntity companion,
        String summaryKey,
        boolean success
    ) {
        if (companion == null || summaryKey == null || summaryKey.isBlank()) {
            return 1.0D;
        }
        double history = companion.getMemorySystem().getStrategyValue(
            roleReasoningSummaryCitationWeightKey(summaryKey)
        );
        if (success) {
            return 1.0D + Math.min(0.45D, Math.max(0.0D, history) * 0.08D);
        }
        return 1.0D + Math.min(0.60D, Math.max(0.0D, history) * 0.10D);
    }

    private void recordRoleReasoningSummaryFamilyInfluence(
        CompanionEntity companion,
        String summaryKey,
        String actionHint,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        RoleReasoningSummary summary = RoleReasoningSummary.from(summaryKey, StrategyValueStats.empty());
        String normalizedActionHint = normalizeBundlePart(actionHint, "idle");
        if (companion == null || summary == null || normalizedActionHint.isBlank()) {
            return;
        }
        String familyKey = roleReasoningSummaryFamilyKey(summary.role(), normalizedActionHint, summary.tendency());
        companion.getMemorySystem().recordStrategyValue(
            familyKey,
            delta,
            gameTime,
            pos,
            "Role reasoning summary family influence: family=" + familyKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        recordRoleReasoningSummaryFamilyGroupInfluence(companion, familyKey, delta * 0.90D, gameTime, pos, sourceLabel + "-group");
    }

    private void recordRoleReasoningSummaryFamilyGroupInfluence(
        CompanionEntity companion,
        String familyKey,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        RoleReasoningSummaryFamily family = RoleReasoningSummaryFamily.from(familyKey, StrategyValueStats.empty());
        if (companion == null || family == null) {
            return;
        }
        String actionGroup = sharedActionStem(family.actionHint());
        String groupKey = roleReasoningSummaryFamilyGroupKey(family.role(), actionGroup, family.tendency());
        companion.getMemorySystem().recordStrategyValue(
            groupKey,
            delta,
            gameTime,
            pos,
            "Role reasoning summary family-group influence: group=" + groupKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        recordRoleReasoningSummaryFamilyGroupCompetitionInfluence(companion, groupKey, delta * 0.90D, gameTime, pos, sourceLabel + "-competition");
    }

    private void recordRoleReasoningSummaryFamilyGroupCompetitionInfluence(
        CompanionEntity companion,
        String groupKey,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        RoleReasoningSummaryFamilyGroupSummary group = RoleReasoningSummaryFamilyGroupSummary.from(groupKey, StrategyValueStats.empty());
        if (companion == null || group == null) {
            return;
        }
        String competitionKey = roleReasoningSummaryFamilyGroupCompetitionKey(
            group.role(),
            sharedActionStem(group.actionGroup()),
            group.tendency()
        );
        companion.getMemorySystem().recordStrategyValue(
            competitionKey,
            delta,
            gameTime,
            pos,
            "Role reasoning summary family-group competition influence: competition=" + competitionKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        recordRoleReasoningSummaryFamilyTrendInfluence(companion, group.role(), group.tendency(), delta * 0.88D, gameTime, pos, sourceLabel + "-trend");
    }

    private void recordRoleReasoningSummaryFamilyTrendInfluence(
        CompanionEntity companion,
        String role,
        String tendency,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (companion == null || role == null || role.isBlank()) {
            return;
        }
        String trendKey = roleReasoningSummaryFamilyTrendKey(role, tendency);
        companion.getMemorySystem().recordStrategyValue(
            trendKey,
            delta,
            gameTime,
            pos,
            "Role reasoning summary family trend influence: trend=" + trendKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
    }

    private void recordRoleHistoryFamilyGroupCompetitionInfluence(
        CompanionEntity companion,
        String groupKey,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String competitionKey = roleHistoryFamilyGroupCompetitionKeyFromGroupKey(groupKey);
        if (companion == null || competitionKey.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            competitionKey,
            delta,
            gameTime,
            pos,
            "Role-history family-group competition influence: competition=" + competitionKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        recordRoleHistoryFamilyGroupTrendInfluence(companion, competitionKey, delta * 0.90D, gameTime, pos, sourceLabel + "-trend");
    }

    private void recordRoleHistoryFamilyGroupTrendInfluence(
        CompanionEntity companion,
        String competitionKey,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String trendKey = roleHistoryFamilyGroupTrendKeyFromCompetitionKey(competitionKey);
        if (companion == null || trendKey.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            trendKey,
            delta,
            gameTime,
            pos,
            "Role-history family-group trend influence: trend=" + trendKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        recordRoleReasoningSummaryInfluence(companion, trendKey, delta * 0.88D, gameTime, pos, sourceLabel + "-summary");
    }

    private void recordRoleReasoningSummaryInfluence(
        CompanionEntity companion,
        String trendKey,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        String summaryKey = roleReasoningSummaryKeyFromTrendKey(trendKey);
        if (companion == null || summaryKey.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            summaryKey,
            delta,
            gameTime,
            pos,
            "Role reasoning summary influence: summary=" + summaryKey
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
    }

    private void recordAdaptiveActionClusterWeight(
        CompanionEntity companion,
        String clusterId,
        String actionId,
        String actionHint,
        String targetHint,
        boolean success,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (companion == null || clusterId.isBlank() || actionId == null || actionId.isBlank()) {
            return;
        }
        ActionClusterConsequenceFactors factors = summarizeActionClusterConsequenceFactors(
            actionId,
            targetHint,
            success,
            companion.getBehaviorSettings().getLastRuntimeInventoryDeltaSummary(),
            companion.getBehaviorSettings().getLastRuntimeDestinationDeltaSummary(),
            summarizeFeedbackConsequence(companion, actionId, targetHint, gameTime),
            companion.getBehaviorSettings().getLastDangerScore()
        );
        double baseDelta = (success ? 0.16D : -0.22D) + (factors.combined() * 0.08D);
        companion.getMemorySystem().recordStrategyValue(
            persistentClusterActionBindingWeightKey(clusterId, actionId),
            baseDelta,
            gameTime,
            pos,
            "Adaptive action-cluster weight: id=" + clusterId
                + ", action=" + actionId
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", baseDelta)
        );
        if (!targetHint.isBlank()) {
            double targetDelta = (success ? 0.20D : -0.26D) + (factors.combined() * 0.10D);
            companion.getMemorySystem().recordStrategyValue(
                persistentClusterActionBindingTargetWeightKey(clusterId, actionId, targetHint),
                targetDelta,
                gameTime,
                pos,
                "Adaptive action-cluster target weight: id=" + clusterId
                    + ", action=" + actionId
                    + ", target=" + targetHint
                    + ", source=" + sourceLabel
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", targetDelta)
            );
        }
        if (!actionHint.isBlank()) {
            double familyDelta = (success ? 0.10D : -0.14D) + (factors.combined() * 0.06D);
            companion.getMemorySystem().recordStrategyValue(
                persistentClusterActionBindingWeightKey(clusterId, actionHint.toUpperCase(java.util.Locale.ROOT)),
                familyDelta,
                gameTime,
                pos,
                "Adaptive family-cluster weight: id=" + clusterId
                    + ", family=" + actionHint
                    + ", source=" + sourceLabel
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", familyDelta)
            );
        }
        recordFactorizedActionClusterWeight(companion, clusterId, actionId, targetHint, actionHint, "resource", factors.resource(), gameTime, pos, sourceLabel);
        recordFactorizedActionClusterWeight(companion, clusterId, actionId, targetHint, actionHint, "destination", factors.destination(), gameTime, pos, sourceLabel);
        recordFactorizedActionClusterWeight(companion, clusterId, actionId, targetHint, actionHint, "feedback", factors.feedback(), gameTime, pos, sourceLabel);
        recordFactorizedActionClusterWeight(companion, clusterId, actionId, targetHint, actionHint, "risk", factors.risk(), gameTime, pos, sourceLabel);
    }

    private double adaptiveActionClusterScale(
        CompanionEntity companion,
        String clusterId,
        String actionId,
        String actionHint,
        String targetHint,
        boolean success
    ) {
        if (companion == null || clusterId.isBlank() || actionId == null || actionId.isBlank()) {
            return 1.0D;
        }
        double actionWeight = companion.getMemorySystem().getStrategyValue(persistentClusterActionBindingWeightKey(clusterId, actionId));
        double targetWeight = targetHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(persistentClusterActionBindingTargetWeightKey(clusterId, actionId, targetHint));
        double citationBias = actionHint.isBlank() || targetHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(persistentClusterCitationActionTargetScoreKey(clusterId, actionHint, targetHint));
        double resourceWeight = factorizedActionClusterWeight(companion, clusterId, actionId, targetHint, actionHint, "resource");
        double destinationWeight = factorizedActionClusterWeight(companion, clusterId, actionId, targetHint, actionHint, "destination");
        double feedbackWeight = factorizedActionClusterWeight(companion, clusterId, actionId, targetHint, actionHint, "feedback");
        double riskWeight = factorizedActionClusterWeight(companion, clusterId, actionId, targetHint, actionHint, "risk");
        double scale = 1.0D + Math.min(
            1.15D,
            Math.abs(actionWeight) * 0.12D
                + Math.abs(targetWeight) * 0.15D
                + Math.abs(citationBias) * 0.08D
                + Math.abs(resourceWeight) * 0.10D
                + Math.abs(destinationWeight) * 0.12D
                + Math.abs(feedbackWeight) * 0.11D
                + Math.abs(riskWeight) * 0.09D
        );
        if (success && (actionWeight < -0.40D || targetWeight < -0.40D || resourceWeight < -0.35D || destinationWeight < -0.35D || feedbackWeight < -0.35D || riskWeight < -0.30D)) {
            scale *= 0.85D;
        }
        if (!success && (actionWeight > 0.45D || targetWeight > 0.45D || citationBias > 0.55D || resourceWeight > 0.35D || destinationWeight > 0.35D || feedbackWeight > 0.35D || riskWeight > 0.30D)) {
            scale *= 1.22D;
        }
        return Math.max(0.65D, Math.min(2.25D, scale));
    }

    private void recordFactorizedActionClusterWeight(
        CompanionEntity companion,
        String clusterId,
        String actionId,
        String targetHint,
        String actionHint,
        String factor,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (companion == null || clusterId.isBlank() || actionId == null || actionId.isBlank() || factor == null || factor.isBlank() || Math.abs(delta) < 0.0001D) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            persistentClusterActionBindingFactorWeightKey(clusterId, actionId, factor),
            delta,
            gameTime,
            pos,
            "Adaptive action-cluster factor weight: id=" + clusterId
                + ", action=" + actionId
                + ", factor=" + factor
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        if (!targetHint.isBlank()) {
            companion.getMemorySystem().recordStrategyValue(
                persistentClusterActionBindingTargetFactorWeightKey(clusterId, actionId, targetHint, factor),
                delta * 1.15D,
                gameTime,
                pos,
                "Adaptive action-cluster target factor weight: id=" + clusterId
                    + ", action=" + actionId
                    + ", target=" + targetHint
                    + ", factor=" + factor
                    + ", source=" + sourceLabel
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta * 1.15D)
            );
        }
        if (!actionHint.isBlank()) {
            companion.getMemorySystem().recordStrategyValue(
                persistentClusterActionBindingFactorWeightKey(clusterId, actionHint.toUpperCase(java.util.Locale.ROOT), factor),
                delta * 0.90D,
                gameTime,
                pos,
                "Adaptive family-cluster factor weight: id=" + clusterId
                    + ", family=" + actionHint
                    + ", factor=" + factor
                    + ", source=" + sourceLabel
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta * 0.90D)
            );
        }
    }

    private double factorizedActionClusterWeight(
        CompanionEntity companion,
        String clusterId,
        String actionId,
        String targetHint,
        String actionHint,
        String factor
    ) {
        if (companion == null || clusterId.isBlank() || actionId == null || actionId.isBlank() || factor == null || factor.isBlank()) {
            return 0.0D;
        }
        double exactAction = companion.getMemorySystem().getStrategyValue(persistentClusterActionBindingFactorWeightKey(clusterId, actionId, factor));
        double exactTarget = targetHint == null || targetHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(persistentClusterActionBindingTargetFactorWeightKey(clusterId, actionId, targetHint, factor));
        double familyAction = actionHint == null || actionHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                persistentClusterActionBindingFactorWeightKey(clusterId, actionHint.toUpperCase(java.util.Locale.ROOT), factor)
            );
        double familyTarget = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                persistentClusterActionBindingTargetFactorWeightKey(clusterId, actionHint.toUpperCase(java.util.Locale.ROOT), targetHint, factor)
            );
        return exactAction + (exactTarget * 1.10D) + (familyAction * 0.90D) + (familyTarget * 1.00D);
    }

    private void recordAdaptiveEvidenceCitationWeight(
        CompanionEntity companion,
        String evidenceCitation,
        String actionId,
        String actionHint,
        String targetHint,
        boolean success,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (companion == null || evidenceCitation == null || evidenceCitation.isBlank()) {
            return;
        }
        ActionClusterConsequenceFactors factors = summarizeActionClusterConsequenceFactors(
            actionId,
            targetHint,
            success,
            companion.getBehaviorSettings().getLastRuntimeInventoryDeltaSummary(),
            companion.getBehaviorSettings().getLastRuntimeDestinationDeltaSummary(),
            summarizeFeedbackConsequence(companion, actionId, targetHint, gameTime),
            companion.getBehaviorSettings().getLastDangerScore()
        );
        String evidenceKind = evidenceKindForCitation(evidenceCitation);
        double kindDelta = evidenceKindDelta(evidenceKind, factors);
        double baseDelta = (success ? 0.12D : -0.16D) + (success ? kindDelta : -kindDelta);
        companion.getMemorySystem().recordStrategyValue(
            evidenceCitationWeightKey(evidenceCitation),
            baseDelta,
            gameTime,
            pos,
            "Adaptive cluster-evidence weight: key=" + evidenceCitation
                + ", kind=" + evidenceKind
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", baseDelta)
        );
        if (actionId != null && !actionId.isBlank()) {
            companion.getMemorySystem().recordStrategyValue(
                evidenceCitationActionWeightKey(evidenceCitation, actionId),
                baseDelta * 1.10D,
                gameTime,
                pos,
                "Adaptive cluster-evidence action weight: key=" + evidenceCitation
                    + ", action=" + actionId
                    + ", source=" + sourceLabel
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", baseDelta * 1.10D)
            );
        }
        if (actionId != null && !actionId.isBlank() && targetHint != null && !targetHint.isBlank()) {
            companion.getMemorySystem().recordStrategyValue(
                evidenceCitationActionTargetWeightKey(evidenceCitation, actionId, targetHint),
                baseDelta * 1.18D,
                gameTime,
                pos,
                "Adaptive cluster-evidence target weight: key=" + evidenceCitation
                    + ", action=" + actionId
                    + ", target=" + targetHint
                    + ", source=" + sourceLabel
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", baseDelta * 1.18D)
            );
        }
        companion.getMemorySystem().recordStrategyValue(
            evidenceKindWeightKey(evidenceKind),
            kindDelta,
            gameTime,
            pos,
            "Adaptive evidence-kind weight: kind=" + evidenceKind
                + ", source=" + sourceLabel
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", kindDelta)
        );
        if (actionHint != null && !actionHint.isBlank()) {
            companion.getMemorySystem().recordStrategyValue(
                evidenceKindActionWeightKey(evidenceKind, actionHint),
                kindDelta * 0.92D,
                gameTime,
                pos,
                "Adaptive evidence-kind action weight: kind=" + evidenceKind
                    + ", action=" + actionHint
                    + ", source=" + sourceLabel
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", kindDelta * 0.92D)
            );
        }
    }

    private double adaptiveEvidenceCitationScale(
        CompanionEntity companion,
        String evidenceCitation,
        String actionId,
        String actionHint,
        String targetHint,
        boolean success
    ) {
        if (companion == null || evidenceCitation == null || evidenceCitation.isBlank()) {
            return 1.0D;
        }
        String evidenceKind = evidenceKindForCitation(evidenceCitation);
        double baseWeight = companion.getMemorySystem().getStrategyValue(evidenceCitationWeightKey(evidenceCitation));
        double actionWeight = actionId == null || actionId.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(evidenceCitationActionWeightKey(evidenceCitation, actionId));
        double targetWeight = actionId == null || actionId.isBlank() || targetHint == null || targetHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(evidenceCitationActionTargetWeightKey(evidenceCitation, actionId, targetHint));
        double kindWeight = companion.getMemorySystem().getStrategyValue(evidenceKindWeightKey(evidenceKind));
        double kindActionWeight = actionHint == null || actionHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(evidenceKindActionWeightKey(evidenceKind, actionHint));
        double scale = 1.0D + Math.min(
            1.05D,
            Math.abs(baseWeight) * 0.14D
                + Math.abs(actionWeight) * 0.12D
                + Math.abs(targetWeight) * 0.14D
                + Math.abs(kindWeight) * 0.10D
                + Math.abs(kindActionWeight) * 0.08D
        );
        if (success && (baseWeight < -0.35D || actionWeight < -0.35D || targetWeight < -0.30D)) {
            scale *= 0.84D;
        }
        if (!success && (baseWeight > 0.40D || actionWeight > 0.40D || targetWeight > 0.35D || kindWeight > 0.35D)) {
            scale *= 1.24D;
        }
        return Math.max(0.65D, Math.min(2.30D, scale));
    }

    private static String evidenceKindForCitation(String evidenceCitation) {
        String normalized = normalizeBundlePart(evidenceCitation, "");
        if (normalized.contains("_kind_factor_")) {
            return "factor";
        }
        if (normalized.contains("_kind_bundle_")) {
            return "bundle";
        }
        if (normalized.contains("_kind_cause_")) {
            return "cause";
        }
        return "generic";
    }

    private static double evidenceKindDelta(String evidenceKind, ActionClusterConsequenceFactors factors) {
        return switch (evidenceKind) {
            case "factor" -> dominantFactorMagnitude(factors) * 0.20D;
            case "bundle" -> factors.combined() * 0.18D;
            case "cause" -> ((factors.destination() + factors.feedback() + factors.risk()) / 3.0D) * 0.22D;
            default -> factors.combined() * 0.12D;
        };
    }

    private static double dominantFactorMagnitude(ActionClusterConsequenceFactors factors) {
        return Math.max(
            Math.max(Math.abs(factors.resource()), Math.abs(factors.destination())),
            Math.max(Math.abs(factors.feedback()), Math.abs(factors.risk()))
        );
    }

    private void recordStepBoundClusterInfluence(
        CompanionEntity companion,
        List<String> reliedKeys,
        List<String> reliedSummaries,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        RoleRuntimeEvidence evidence,
        List<String> clusterCitations,
        String selectedClusterCitation,
        List<String> targetClusterCitations,
        String selectedTargetClusterCitation,
        List<String> methodClusterCitations,
        String selectedMethodClusterCitation,
        List<String> stopClusterCitations,
        String selectedStopClusterCitation,
        String targetRationale,
        String methodRationale,
        String stopRationale
    ) {
        if (clusterCitations == null || clusterCitations.isEmpty()) {
            return;
        }
        List<StoredReliedComponent> linkedClusters = selectStepLinkedStoredComponents(
            reliedKeys,
            reliedSummaries,
            actionHint,
            targetHint,
            stepArgSignature,
            clusterCitations
        );
        for (StoredReliedComponent component : linkedClusters) {
            if (!"cluster".equals(summaryTypeForStoredComponent(component.summary()))) {
                continue;
            }
            double componentDelta = delta;
            if (!selectedClusterCitation.isBlank()) {
                componentDelta = selectedClusterCitation.equals(component.key()) ? delta * 1.35D : delta * 0.45D;
            }
            recordReliedComponentInfluence(
                companion,
                component,
                actionHint,
                targetHint,
                stepIndex,
                stepArgSignature,
                componentDelta,
                gameTime,
                pos,
                sourceLabel,
                evidence,
                selectedOrFallbackCitations(selectedTargetClusterCitation, targetClusterCitations),
                selectedOrFallbackCitations(selectedMethodClusterCitation, methodClusterCitations),
                selectedOrFallbackCitations(selectedStopClusterCitation, stopClusterCitations),
                targetRationale,
                methodRationale,
                stopRationale
            );
        }
    }

    private void recordReliedComponentInfluence(
        CompanionEntity companion,
        StoredReliedComponent component,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel,
        RoleRuntimeEvidence evidence,
        List<String> targetCitations,
        List<String> methodCitations,
        List<String> stopCitations,
        String targetRationale,
        String methodRationale,
        String stopRationale
    ) {
        companion.getMemorySystem().recordStrategyValue(
            component.key(),
            delta,
            gameTime,
            pos,
            "Rationale-linked " + sourceLabel + " influence: key=" + component.key()
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                + ", source=" + blankToDash(component.summary())
        );
        if (actionHint.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            retrievalComponentActionScoreKey(summaryTypeForStoredComponent(component.summary()), summaryValueForStoredComponent(component.summary()), actionHint),
            delta,
            gameTime,
            pos,
            "Rationale-linked " + sourceLabel + " action influence: key=" + component.key()
                + ", action=" + actionHint
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        if (targetHint.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            retrievalComponentActionTargetScoreKey(summaryTypeForStoredComponent(component.summary()), summaryValueForStoredComponent(component.summary()), actionHint, targetHint),
            delta,
            gameTime,
            pos,
            "Rationale-linked " + sourceLabel + " target influence: key=" + component.key()
                + ", action=" + actionHint
                + ", target=" + targetHint
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        if (stepArgSignature.isBlank()) {
            return;
        }
        String type = summaryTypeForStoredComponent(component.summary());
        String value = summaryValueForStoredComponent(component.summary());
        recordPersistentClusterCitationInfluence(companion, type, value, actionHint, targetHint, delta, gameTime, pos, sourceLabel);
        companion.getMemorySystem().recordStrategyValue(
            retrievalComponentActionTargetStepScoreKey(type, value, actionHint, targetHint, stepIndex, stepArgSignature),
            delta,
            gameTime,
            pos,
            "Rationale-linked " + sourceLabel + " step influence: key=" + component.key()
                + ", action=" + actionHint
                + ", target=" + targetHint
                + ", step=" + stepIndex
                + ", args=" + stepArgSignature
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        recordRoleSpecificInfluence(companion, component, type, value, actionHint, targetHint, stepIndex, stepArgSignature, "target", targetCitations, targetRationale, delta, evidence, gameTime, pos, sourceLabel);
        recordRoleSpecificInfluence(companion, component, type, value, actionHint, targetHint, stepIndex, stepArgSignature, "method", methodCitations, methodRationale, delta, evidence, gameTime, pos, sourceLabel);
        recordRoleSpecificInfluence(companion, component, type, value, actionHint, targetHint, stepIndex, stepArgSignature, "stop", stopCitations, stopRationale, delta, evidence, gameTime, pos, sourceLabel);
    }

    private void recordPersistentClusterCitationInfluence(
        CompanionEntity companion,
        String type,
        String storedValue,
        String actionHint,
        String targetHint,
        double delta,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (!"cluster".equals(type)) {
            return;
        }
        String clusterId = storedClusterId(storedValue);
        if (clusterId.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            persistentClusterCitationScoreKey(clusterId),
            delta,
            gameTime,
            pos,
            "Persistent cluster " + sourceLabel + " influence: id=" + clusterId
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        if (actionHint.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            persistentClusterCitationActionScoreKey(clusterId, actionHint),
            delta,
            gameTime,
            pos,
            "Persistent cluster " + sourceLabel + " action influence: id=" + clusterId
                + ", action=" + actionHint
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        if (targetHint.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            persistentClusterCitationActionTargetScoreKey(clusterId, actionHint, targetHint),
            delta,
            gameTime,
            pos,
            "Persistent cluster " + sourceLabel + " target influence: id=" + clusterId
                + ", action=" + actionHint
                + ", target=" + targetHint
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
    }

    private void recordRoleSpecificInfluence(
        CompanionEntity companion,
        StoredReliedComponent component,
        String type,
        String value,
        String actionHint,
        String targetHint,
        int stepIndex,
        String stepArgSignature,
        String role,
        List<String> roleCitations,
        String roleRationale,
        double delta,
        RoleRuntimeEvidence evidence,
        long gameTime,
        BlockPos pos,
        String sourceLabel
    ) {
        if (roleCitations == null || roleCitations.isEmpty() || !roleCitations.contains(component.key())) {
            return;
        }
        companion.getMemorySystem().recordStrategyValue(
            retrievalComponentActionTargetStepRoleScoreKey(type, value, actionHint, targetHint, stepIndex, stepArgSignature, role),
            delta,
            gameTime,
            pos,
            "Rationale-linked " + sourceLabel + " " + role + " influence: key=" + component.key()
                + ", step=" + stepIndex
                + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
        );
        String rationale = normalizeRoleRationale(roleRationale);
        if (!rationale.isBlank()) {
            companion.getMemorySystem().recordStrategyValue(
                retrievalComponentActionTargetStepRoleRationaleScoreKey(type, value, actionHint, targetHint, stepIndex, stepArgSignature, role, rationale),
                delta,
                gameTime,
                pos,
                "Rationale-linked " + sourceLabel + " " + role + " rationale influence: key=" + component.key()
                    + ", why=" + rationale
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
            );
        }
        double verificationDelta = roleRationaleVerificationDelta(evidence, role, rationale);
        if (verificationDelta != 0.0D) {
            double weightedVerificationDelta = verificationDelta * roleVerificationComponentWeight(component.summary(), evidence, role, rationale, roleCitations.size());
            String contextBucket = evidence.contextBucket();
            companion.getMemorySystem().recordStrategyValue(
                retrievalComponentActionTargetStepRoleVerificationScoreKey(type, value, actionHint, targetHint, stepIndex, stepArgSignature, role),
                weightedVerificationDelta,
                gameTime,
                pos,
                "Rationale-verification " + sourceLabel + " " + role + " influence: key=" + component.key()
                    + ", verified_delta=" + String.format(java.util.Locale.ROOT, "%.2f", weightedVerificationDelta)
            );
            if (!rationale.isBlank()) {
                companion.getMemorySystem().recordStrategyValue(
                    retrievalComponentActionTargetStepRoleRationaleVerificationScoreKey(type, value, actionHint, targetHint, stepIndex, stepArgSignature, role, rationale),
                    weightedVerificationDelta,
                    gameTime,
                    pos,
                    "Rationale-verification " + sourceLabel + " " + role + " influence: key=" + component.key()
                        + ", why=" + rationale
                        + ", verified_delta=" + String.format(java.util.Locale.ROOT, "%.2f", weightedVerificationDelta)
                );
            }
            companion.getMemorySystem().recordStrategyValue(
                retrievalComponentActionTargetStepRoleContextVerificationScoreKey(type, value, actionHint, targetHint, stepIndex, stepArgSignature, role, contextBucket),
                weightedVerificationDelta,
                gameTime,
                pos,
                "Contextual rationale-verification " + sourceLabel + " " + role + " influence: key=" + component.key()
                    + ", context=" + contextBucket
                    + ", verified_delta=" + String.format(java.util.Locale.ROOT, "%.2f", weightedVerificationDelta)
            );
            if (!rationale.isBlank()) {
                companion.getMemorySystem().recordStrategyValue(
                    retrievalComponentActionTargetStepRoleContextRationaleVerificationScoreKey(type, value, actionHint, targetHint, stepIndex, stepArgSignature, role, contextBucket, rationale),
                    weightedVerificationDelta,
                    gameTime,
                    pos,
                    "Contextual rationale-verification " + sourceLabel + " " + role + " influence: key=" + component.key()
                        + ", context=" + contextBucket
                        + ", why=" + rationale
                        + ", verified_delta=" + String.format(java.util.Locale.ROOT, "%.2f", weightedVerificationDelta)
                );
            }
        }
    }

    private static String extractRoleRationaleLabel(String key) {
        int marker = key.indexOf("_why_");
        if (marker < 0) {
            return key;
        }
        return key.substring(marker + 5).replace('_', ' ');
    }

    private static String extractWinningComponentKey(String key) {
        int actionMarker = key.indexOf("_action_");
        return actionMarker < 0 ? key : key.substring(0, actionMarker);
    }

    private static String extractWinningComponentLabel(String key) {
        String componentKey = extractWinningComponentKey(key);
        if (!componentKey.startsWith("retrieval_component_")) {
            return componentKey;
        }
        String remainder = componentKey.substring("retrieval_component_".length());
        int separator = remainder.indexOf('_');
        if (separator < 0) {
            return remainder.replace('_', ' ');
        }
        String type = remainder.substring(0, separator);
        String value = remainder.substring(separator + 1).replace('_', ' ');
        return type + ":" + value;
    }

    private static String readPlannerRoleRationale(CompanionTask task, String key) {
        if (task == null || !task.params().has(key)) {
            return "";
        }
        try {
            return normalizeRoleRationale(task.params().get(key).getAsString());
        } catch (RuntimeException ignored) {
            return "";
        }
    }

    private static String normalizeRoleRationale(String rationale) {
        return rationale == null ? "" : rationale.trim();
    }

    private RoleRuntimeEvidence buildRoleRuntimeEvidence(
        CompanionEntity companion,
        String actionId,
        String targetHint,
        boolean success,
        String outcomeKind,
        String detail
    ) {
        String rawTarget = targetHint == null ? "" : targetHint;
        dev.aicompanion.mod.ai.CompanionPerceptionSnapshot perception = companion.getPerceptionSnapshot();
        return new RoleRuntimeEvidence(
            actionId,
            normalizeTargetHint(rawTarget),
            success,
            outcomeKind,
            detail,
            companion.getBehaviorSettings().getLastRuntimeInventoryDeltaSummary(),
            companion.getBehaviorSettings().getLastRuntimeDestinationDeltaSummary(),
            companion.getBehaviorSettings().getLastWorkCycleSummary(),
            inferInventoryHint(companion.getBehaviorSettings().getLastInventorySummary(), rawTarget),
            perception.ownerVisible(),
            perception.ownerDistance(),
            perception.nearbyHostileCount(),
            perception.isNight(),
            perception.isCompanionLowHealth(),
            perception.nearbyContainerBlocks(),
            perception.nearbyVillagerCount(),
            perception.nearbyHazardBlocks()
        );
    }

    private static double roleRationaleVerificationDelta(RoleRuntimeEvidence evidence, String role, String rationale) {
        String normalizedRationale = normalizeEvidence(rationale);
        if (evidence == null || normalizedRationale.isBlank()) {
            return 0.0D;
        }
        String normalizedEvidence = evidence.normalizedEvidence();
        double score = 0.0D;
        for (String token : extractEvidenceTokens(normalizedRationale)) {
            if (normalizedEvidence.contains(token)) {
                score += switch (role == null ? "" : role) {
                    case "target" -> 0.18D;
                    case "method" -> 0.16D;
                    case "stop" -> 0.20D;
                    default -> 0.14D;
                };
            }
        }
        String normalizedTarget = normalizeEvidence(evidence.targetHint());
        if ("target".equals(role) && !normalizedTarget.isBlank() && normalizedRationale.contains(normalizedTarget)) {
            score += 0.45D;
        }
        if ("target".equals(role) && !evidence.inventoryHint().isBlank() && normalizedRationale.contains(evidence.inventoryHint())) {
            score += 0.18D;
        }
        if ("method".equals(role)) {
            boolean mentionsOwnerMethod = containsAny(normalizedRationale, "owner", "player", "deliver", "handoff", "give");
            boolean ownerMethodEvidence = containsAny(normalizedEvidence, "owner", "player", "deliver", "handoff", "owner_secured");
            if (mentionsOwnerMethod) {
                score += ownerMethodEvidence ? 0.30D : -0.32D;
            }
            boolean mentionsContainerMethod = containsAny(normalizedRationale, "container", "chest", "barrel", "store", "stash");
            boolean containerMethodEvidence = containsAny(normalizedEvidence, "container", "chest", "barrel", "store", "secured");
            if (mentionsContainerMethod) {
                score += containerMethodEvidence ? 0.30D : -0.32D;
            }
            boolean mentionsVerifiedMethod = containsAny(normalizedRationale, "verified", "confirm", "safe");
            boolean verifiedMethodEvidence = containsAny(normalizedEvidence, "verified", "secured", "completed", "success");
            if (mentionsVerifiedMethod) {
                score += verifiedMethodEvidence ? 0.18D : -0.20D;
            }
        }
        if ("stop".equals(role)) {
            boolean mentionsDanger = containsAny(normalizedRationale, "danger", "hostile", "risk", "unsafe", "hazard");
            boolean dangerEvidence = evidence.nearbyHostileCount() > 0 || evidence.nearbyHazardBlocks() > 0;
            if (mentionsDanger) {
                score += dangerEvidence ? 0.35D : -0.30D;
            }
            if (normalizedRationale.contains("night")) {
                score += evidence.night() ? 0.20D : -0.18D;
            }
            if (containsAny(normalizedRationale, "hurt", "low health", "injured")) {
                score += evidence.lowHealth() ? 0.22D : -0.18D;
            }
            if (containsAny(normalizedRationale, "blocked", "fail", "replan", "retry")) {
                score += (!evidence.success() || containsAny(normalizedEvidence, "failed", "blocked", "unverified")) ? 0.26D : -0.18D;
            }
        }
        if (score == 0.0D) {
            return 0.0D;
        }
        if (score > 0.0D && evidence.success()) {
            score += 0.08D;
        }
        return Math.max(-0.80D, Math.min(0.80D, score));
    }

    private static double roleVerificationComponentWeight(
        String storedSummary,
        RoleRuntimeEvidence evidence,
        String role,
        String rationale,
        int citationCount
    ) {
        if (citationCount <= 1) {
            return 1.0D;
        }
        double matchScore = roleVerificationComponentMatchScore(storedSummary, evidence, role, rationale);
        double normalized = Math.max(0.0D, Math.min(1.0D, matchScore / 2.0D));
        if (normalized <= 0.0D) {
            return 0.35D;
        }
        return 0.35D + (normalized * 0.90D);
    }

    private static String supportHintForPerception(dev.aicompanion.mod.ai.CompanionPerceptionSnapshot perception) {
        if (perception == null) {
            return "field";
        }
        if (perception.ownerVisible() && perception.ownerDistance() <= 8.0D) {
            return "owner_nearby";
        }
        if (perception.nearbyContainerBlocks() > 0) {
            return "container_supported";
        }
        return "field";
    }

    private static String supportHintForPlanningBias(CompanionEntity companion) {
        return supportHintForPerception(companion == null ? null : companion.getPerceptionSnapshot());
    }

    private static String contextBucketForPlanningFocus(PlanningFocus focus) {
        return contextBucket(focus.inventoryHint(), focus.supportHint(), focus.dangerScore() >= 0.6D);
    }

    private static String contextBucket(String inventoryHint, String supportHint, boolean dangerous) {
        String inventoryBucket = inventoryHint == null || inventoryHint.isBlank() ? "neutral" : normalizeBundlePart(inventoryHint, "neutral");
        String supportBucket = supportHint == null || supportHint.isBlank() ? "field" : normalizeBundlePart(supportHint, "field");
        return inventoryBucket + "_" + supportBucket + "_" + (dangerous ? "danger" : "stable");
    }

    static String summarizeSituationReflectionScoresForTest(
        Map<String, StrategyValueStats> strategyValues,
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        double dangerScore,
        boolean positive,
        int limit
    ) {
        return summarizeSituationReflectionScores(
            strategyValues,
            new PlanningFocus(actionHint, targetHint, inventoryHint, supportHint, dangerScore, 1, ""),
            positive,
            limit
        );
    }

    static String summarizeSituationConceptScoresForTest(
        Map<String, StrategyValueStats> strategyValues,
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        double dangerScore,
        boolean positive,
        int limit
    ) {
        return summarizeSituationConceptScores(
            strategyValues,
            new PlanningFocus(actionHint, targetHint, inventoryHint, supportHint, dangerScore, 1, ""),
            positive,
            limit
        );
    }

    static String summarizeSemanticSituationReflectionsForTest(
        Map<String, StrategyValueStats> strategyValues,
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        double dangerScore,
        boolean positive,
        int limit
    ) {
        return summarizeSemanticSituationReflections(
            strategyValues,
            new PlanningFocus(actionHint, targetHint, inventoryHint, supportHint, dangerScore, 1, ""),
            positive,
            limit
        );
    }

    static String summarizeCauseAwareSituationMemoriesForTest(
        Map<String, StrategyValueStats> strategyValues,
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        double dangerScore,
        boolean positive,
        int limit
    ) {
        return summarizeCauseAwareSituationMemories(
            strategyValues,
            new PlanningFocus(actionHint, targetHint, inventoryHint, supportHint, dangerScore, 1, ""),
            positive,
            limit
        );
    }

    static String summarizeSituationMotifMemoriesForTest(
        Map<String, StrategyValueStats> strategyValues,
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        double dangerScore,
        boolean positive,
        int limit
    ) {
        return summarizeSituationMotifMemories(
            strategyValues,
            new PlanningFocus(actionHint, targetHint, inventoryHint, supportHint, dangerScore, 1, ""),
            positive,
            limit
        );
    }

    static String summarizeSituationMotifEvidenceForTest(
        Map<String, StrategyValueStats> strategyValues,
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        double dangerScore,
        boolean positive,
        int limit
    ) {
        return summarizeSituationMotifEvidence(
            strategyValues,
            new PlanningFocus(actionHint, targetHint, inventoryHint, supportHint, dangerScore, 1, ""),
            positive,
            limit
        );
    }

    static String summarizePersistentMotifClustersForTest(
        Map<String, StrategyValueStats> strategyValues,
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        double dangerScore,
        boolean positive,
        int limit
    ) {
        return summarizePersistentMotifClusters(
            strategyValues,
            new PlanningFocus(actionHint, targetHint, inventoryHint, supportHint, dangerScore, 1, ""),
            positive,
            limit
        );
    }

    static String summarizeMotifTraceMemoriesForTest(
        List<MemoryEvent> events,
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        double dangerScore,
        boolean positive,
        int limit
    ) {
        return summarizeMotifTraceMemories(
            events,
            new PlanningFocus(actionHint, targetHint, inventoryHint, supportHint, dangerScore, 1, ""),
            positive,
            limit
        );
    }

    private static String summarizeSituationReflectionScores(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String actionHint = normalizeBundlePart(focus.actionHint(), "");
        String targetHint = normalizeBundlePart(focus.targetHint(), "");
        String contextBucket = contextBucketForPlanningFocus(focus);
        return strategyValues.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("situation_reflection_"))
            .filter(entry -> positive ? entry.getValue().averageScore() > 0.0D : entry.getValue().averageScore() < 0.0D)
            .map(entry -> SituationReflectionSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(actionHint, targetHint, contextBucket))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.label().compareTo(right.label());
            })
            .limit(Math.max(1, limit))
            .map(summary -> summary.label() + "=" + String.format(java.util.Locale.ROOT, "%.2f", summary.score()))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeSituationConceptScores(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectSituationConcepts(strategyValues, focus, positive).stream()
            .limit(Math.max(1, limit))
            .map(concept -> concept.label() + "=" + String.format(java.util.Locale.ROOT, "%.2f", concept.score()))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeSemanticSituationReflections(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectSituationConcepts(strategyValues, focus, positive).stream()
            .limit(Math.max(1, limit))
            .map(concept -> concept.semanticReflection(positive))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeCauseAwareSituationMemories(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectSituationConcepts(strategyValues, focus, positive).stream()
            .limit(Math.max(1, limit))
            .map(concept -> concept.causeAwareReflection(positive))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeSituationMotifMemories(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        java.util.Map<String, SituationMotifAggregate> motifs = new java.util.LinkedHashMap<>();
        for (SituationConceptAggregate concept : collectSituationConcepts(strategyValues, focus, positive)) {
            String motifKey = concept.motifKey();
            motifs.compute(motifKey, (ignored, existing) ->
                existing == null
                    ? SituationMotifAggregate.from(concept)
                    : existing.merge(concept)
            );
        }
        return motifs.values().stream()
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                return Integer.compare(right.sampleCount(), left.sampleCount());
            })
            .limit(Math.max(1, limit))
            .map(motif -> motif.summary(positive))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeSituationMotifEvidence(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        java.util.Map<String, SituationMotifAggregate> motifs = new java.util.LinkedHashMap<>();
        for (SituationConceptAggregate concept : collectSituationConcepts(strategyValues, focus, positive)) {
            String motifKey = concept.motifKey();
            motifs.compute(motifKey, (ignored, existing) ->
                existing == null
                    ? SituationMotifAggregate.from(concept)
                    : existing.merge(concept)
            );
        }
        return motifs.values().stream()
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                return Integer.compare(right.sampleCount(), left.sampleCount());
            })
            .limit(Math.max(1, limit))
            .map(motif -> motif.evidenceSummary(positive))
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeMotifTraceMemories(
        List<MemoryEvent> events,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        java.util.Map<String, MotifTraceAggregate> aggregates = new java.util.LinkedHashMap<>();
        events.stream()
            .filter(event -> event.summary().startsWith("Motif trace: "))
            .map(MotifTraceSummary::from)
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(focus, positive))
            .forEach(summary -> aggregates.compute(summary.aggregateKey(), (ignored, existing) ->
                existing == null ? MotifTraceAggregate.from(summary) : existing.merge(summary)
            ));
        return aggregates.values().stream()
            .sorted((left, right) -> {
                int countComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (countComparison != 0) {
                    return countComparison;
                }
                return Long.compare(right.lastGameTime(), left.lastGameTime());
            })
            .limit(Math.max(1, limit))
            .map(trace -> trace.summary())
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizePersistentMotifClusters(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectPersistentClusterObjects(strategyValues, focus, positive, limit).stream()
            .map(PersistentMotifClusterSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static List<PersistentMotifClusterSummary> collectPersistentClusterObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String contextBucket = contextBucketForPlanningFocus(focus);
        return strategyValues.entrySet().stream()
            .map(entry -> PersistentMotifClusterSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(
                normalizeBundlePart(focus.actionHint(), ""),
                normalizeBundlePart(focus.targetHint(), ""),
                contextBucket,
                positive
            ))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.clusterId().compareTo(right.clusterId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static String summarizeRoleHistoryClusters(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleHistoryClusterObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleHistoryClusterSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static List<RoleHistoryClusterSummary> collectRoleHistoryClusterObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String contextBucket = contextBucketForPlanningFocus(focus);
        return strategyValues.entrySet().stream()
            .map(entry -> RoleHistoryClusterSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(
                normalizeBundlePart(focus.actionHint(), ""),
                normalizeBundlePart(focus.targetHint(), ""),
                contextBucket,
                positive
            ))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.clusterId().compareTo(right.clusterId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static String summarizeRoleHistoryFamilies(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleHistoryFamilyObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleHistoryFamilySummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static List<RoleHistoryFamilySummary> collectRoleHistoryFamilyObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String contextBucket = contextBucketForPlanningFocus(focus);
        return strategyValues.entrySet().stream()
            .map(entry -> RoleHistoryFamilySummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(
                normalizeBundlePart(focus.actionHint(), ""),
                normalizeBundlePart(focus.targetHint(), ""),
                contextBucket,
                positive
            ))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.familyId().compareTo(right.familyId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static String summarizeRoleHistoryFamilyGroups(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleHistoryFamilyGroupObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleHistoryFamilyGroupSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeRoleHistoryFamilyGroupCompetitions(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleHistoryFamilyGroupCompetitionObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleHistoryFamilyGroupCompetitionSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeRoleHistoryFamilyGroupTrends(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleHistoryFamilyGroupTrendObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleHistoryFamilyGroupTrendSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeRoleReasoningSummaries(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleReasoningSummaryObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleReasoningSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeRoleReasoningSummaryFamilies(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleReasoningSummaryFamilyObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleReasoningSummaryFamily::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeRoleReasoningSummaryFamilyGroups(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleReasoningSummaryFamilyGroupObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleReasoningSummaryFamilyGroupSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeRoleReasoningSummaryFamilyGroupCompetitions(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleReasoningSummaryFamilyGroupCompetitionObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleReasoningSummaryFamilyGroupCompetitionSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeRoleReasoningSummaryFamilyTrends(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return collectRoleReasoningSummaryFamilyTrendObjects(strategyValues, focus, positive, limit).stream()
            .map(RoleReasoningSummaryFamilyTrendSummary::summary)
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static List<RoleHistoryFamilyGroupSummary> collectRoleHistoryFamilyGroupObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String contextBucket = contextBucketForPlanningFocus(focus);
        return strategyValues.entrySet().stream()
            .map(entry -> RoleHistoryFamilyGroupSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(
                normalizeBundlePart(focus.actionHint(), ""),
                contextBucket,
                positive
            ))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.groupId().compareTo(right.groupId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static List<RoleHistoryFamilyGroupCompetitionSummary> collectRoleHistoryFamilyGroupCompetitionObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String actionHint = normalizeBundlePart(focus.actionHint(), "");
        String contextStem = sharedSituationStem(contextBucketForPlanningFocus(focus));
        return strategyValues.entrySet().stream()
            .map(entry -> RoleHistoryFamilyGroupCompetitionSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(actionHint, contextStem, positive))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.competitionId().compareTo(right.competitionId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static List<RoleHistoryFamilyGroupTrendSummary> collectRoleHistoryFamilyGroupTrendObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String actionHint = normalizeBundlePart(focus.actionHint(), "");
        return strategyValues.entrySet().stream()
            .map(entry -> RoleHistoryFamilyGroupTrendSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(actionHint, positive))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.trendId().compareTo(right.trendId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static List<RoleReasoningSummary> collectRoleReasoningSummaryObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return strategyValues.entrySet().stream()
            .map(entry -> RoleReasoningSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(positive))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.summaryId().compareTo(right.summaryId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static List<RoleReasoningSummaryFamily> collectRoleReasoningSummaryFamilyObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String actionHint = normalizeBundlePart(focus.actionHint(), "");
        return strategyValues.entrySet().stream()
            .map(entry -> RoleReasoningSummaryFamily.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(actionHint, positive))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.familyId().compareTo(right.familyId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static List<RoleReasoningSummaryFamilyGroupSummary> collectRoleReasoningSummaryFamilyGroupObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String actionGroup = sharedActionStem(focus.actionHint());
        return strategyValues.entrySet().stream()
            .map(entry -> RoleReasoningSummaryFamilyGroupSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(actionGroup, positive))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.groupId().compareTo(right.groupId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static List<RoleReasoningSummaryFamilyGroupCompetitionSummary> collectRoleReasoningSummaryFamilyGroupCompetitionObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        String actionStem = sharedActionStem(sharedActionStem(focus.actionHint()));
        return strategyValues.entrySet().stream()
            .map(entry -> RoleReasoningSummaryFamilyGroupCompetitionSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(actionStem, positive))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.competitionId().compareTo(right.competitionId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private static List<RoleReasoningSummaryFamilyTrendSummary> collectRoleReasoningSummaryFamilyTrendObjects(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        return strategyValues.entrySet().stream()
            .map(entry -> RoleReasoningSummaryFamilyTrendSummary.from(entry.getKey(), entry.getValue()))
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(positive))
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.trendId().compareTo(right.trendId());
            })
            .limit(Math.max(1, limit))
            .toList();
    }

    private List<PersistentMotifClusterSummary> rankPersistentClusterObjects(
        CompanionEntity companion,
        List<PersistentMotifClusterSummary> clusters,
        PlanningFocus focus,
        int limit
    ) {
        if (clusters == null || clusters.isEmpty()) {
            return List.of();
        }
        return clusters.stream()
            .filter(cluster -> cluster != null)
            .map(cluster -> new RankedPersistentCluster(
                cluster,
                combinedRelevanceScore(
                    cluster.summary(),
                    focus,
                    clusterFeatureScore(cluster, focus),
                    learnedRetrievalBias(
                        companion,
                        cluster.summary(),
                        "cluster",
                        focus.actionHint(),
                        focus.targetHint(),
                        focus.inventoryHint(),
                        focus.dangerScore(),
                        focus.stepIndex(),
                        focus.stepArgSignature()
                    ) + persistentClusterCitationBias(companion, cluster, focus)
                )
            ))
            .filter(cluster -> cluster.score() > 0.0D)
            .sorted(java.util.Comparator
                .comparingDouble(RankedPersistentCluster::score)
                .reversed()
                .thenComparing(cluster -> cluster.cluster().clusterId()))
            .limit(Math.max(1, limit))
            .map(RankedPersistentCluster::cluster)
            .toList();
    }

    private static String summarizeMotifConsequenceClusters(
        List<MemoryEvent> events,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        java.util.Map<String, MotifConsequenceAggregate> aggregates = new java.util.LinkedHashMap<>();
        events.stream()
            .filter(event -> event.summary().startsWith("Motif trace: "))
            .map(MotifTraceSummary::from)
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(focus, positive))
            .forEach(summary -> aggregates.compute(summary.clusterKey(), (ignored, existing) ->
                existing == null ? MotifConsequenceAggregate.from(summary) : existing.merge(summary)
            ));
        return aggregates.values().stream()
            .sorted((left, right) -> {
                int countComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (countComparison != 0) {
                    return countComparison;
                }
                return Long.compare(right.lastGameTime(), left.lastGameTime());
            })
            .limit(Math.max(1, limit))
            .map(cluster -> cluster.summary())
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeMotifCauseWeights(
        List<MemoryEvent> events,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        java.util.Map<String, MotifConsequenceAggregate> aggregates = new java.util.LinkedHashMap<>();
        events.stream()
            .filter(event -> event.summary().startsWith("Motif trace: "))
            .map(MotifTraceSummary::from)
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(focus, positive))
            .forEach(summary -> aggregates.compute(summary.clusterKey(), (ignored, existing) ->
                existing == null ? MotifConsequenceAggregate.from(summary) : existing.merge(summary)
            ));
        return aggregates.values().stream()
            .sorted((left, right) -> {
                int causeComparison = Double.compare(right.primaryCauseMagnitude(), left.primaryCauseMagnitude());
                if (causeComparison != 0) {
                    return causeComparison;
                }
                int countComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (countComparison != 0) {
                    return countComparison;
                }
                return Long.compare(right.lastGameTime(), left.lastGameTime());
            })
            .limit(Math.max(1, limit))
            .map(cluster -> cluster.causeSummary())
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeMotifCauseEvidence(
        List<MemoryEvent> events,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        java.util.Map<String, MotifConsequenceAggregate> aggregates = new java.util.LinkedHashMap<>();
        events.stream()
            .filter(event -> event.summary().startsWith("Motif trace: "))
            .map(MotifTraceSummary::from)
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(focus, positive))
            .forEach(summary -> aggregates.compute(summary.clusterKey(), (ignored, existing) ->
                existing == null ? MotifConsequenceAggregate.from(summary) : existing.merge(summary)
            ));
        return aggregates.values().stream()
            .sorted((left, right) -> {
                int causeComparison = Double.compare(right.primaryCauseMagnitude(), left.primaryCauseMagnitude());
                if (causeComparison != 0) {
                    return causeComparison;
                }
                int countComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (countComparison != 0) {
                    return countComparison;
                }
                return Long.compare(right.lastGameTime(), left.lastGameTime());
            })
            .limit(Math.max(1, limit))
            .map(cluster -> cluster.causeEvidenceSummary())
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeMotifCauseExamples(
        List<MemoryEvent> events,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        java.util.Map<String, MotifConsequenceAggregate> aggregates = new java.util.LinkedHashMap<>();
        events.stream()
            .filter(event -> event.summary().startsWith("Motif trace: "))
            .map(MotifTraceSummary::from)
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(focus, positive))
            .forEach(summary -> aggregates.compute(summary.clusterKey(), (ignored, existing) ->
                existing == null ? MotifConsequenceAggregate.from(summary) : existing.merge(summary)
            ));
        return aggregates.values().stream()
            .sorted((left, right) -> {
                int countComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (countComparison != 0) {
                    return countComparison;
                }
                return Long.compare(right.lastGameTime(), left.lastGameTime());
            })
            .limit(Math.max(1, limit))
            .map(cluster -> cluster.causeExampleSummary())
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static String summarizeMotifEpisodeBundles(
        List<MemoryEvent> events,
        PlanningFocus focus,
        boolean positive,
        int limit
    ) {
        java.util.Map<String, MotifConsequenceAggregate> aggregates = new java.util.LinkedHashMap<>();
        events.stream()
            .filter(event -> event.summary().startsWith("Motif trace: "))
            .map(MotifTraceSummary::from)
            .filter(summary -> summary != null)
            .filter(summary -> summary.matches(focus, positive))
            .forEach(summary -> aggregates.compute(summary.clusterKey(), (ignored, existing) ->
                existing == null ? MotifConsequenceAggregate.from(summary) : existing.merge(summary)
            ));
        return aggregates.values().stream()
            .sorted((left, right) -> {
                int countComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (countComparison != 0) {
                    return countComparison;
                }
                return Long.compare(right.lastGameTime(), left.lastGameTime());
            })
            .limit(Math.max(1, limit))
            .map(cluster -> cluster.bundleSummary())
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
    }

    private static List<SituationConceptAggregate> collectSituationConcepts(
        Map<String, StrategyValueStats> strategyValues,
        PlanningFocus focus,
        boolean positive
    ) {
        String actionHint = normalizeBundlePart(focus.actionHint(), "");
        String targetHint = normalizeBundlePart(focus.targetHint(), "");
        String contextBucket = contextBucketForPlanningFocus(focus);
        java.util.Map<String, SituationConceptAggregate> aggregates = new java.util.LinkedHashMap<>();
        strategyValues.forEach((key, stats) -> {
            SituationReflectionSummary summary = SituationReflectionSummary.from(key, stats);
            if (summary == null || (positive ? summary.score() <= 0.0D : summary.score() >= 0.0D)) {
                return;
            }
            if (!summary.matches(actionHint, targetHint, contextBucket)) {
                return;
            }
            String aggregateKey = summary.actionHint() + "|" + summary.targetHint() + "|" + summary.contextBucket();
            aggregates.compute(aggregateKey, (ignored, existing) ->
                existing == null
                    ? SituationConceptAggregate.from(summary)
                    : existing.merge(summary)
            );
        });
        return aggregates.values().stream()
            .sorted((left, right) -> {
                int scoreComparison = positive
                    ? Double.compare(right.score(), left.score())
                    : Double.compare(left.score(), right.score());
                if (scoreComparison != 0) {
                    return scoreComparison;
                }
                int sampleComparison = Integer.compare(right.sampleCount(), left.sampleCount());
                if (sampleComparison != 0) {
                    return sampleComparison;
                }
                return left.label().compareTo(right.label());
            })
            .toList();
    }

    private static String situationReflectionScoreKey(
        String actionHint,
        String targetHint,
        String contextBucket,
        String destination,
        String finish
    ) {
        return "situation_reflection_action_" + normalizeBundlePart(actionHint, "idle")
            + "_target_" + normalizeBundlePart(targetHint, "general")
            + "_context_" + normalizeBundlePart(contextBucket, "neutral_field_stable")
            + "_destination_" + normalizeBundlePart(destination, "unknown")
            + "_finish_" + normalizeBundlePart(finish, "open");
    }

    private static String motifClusterScoreKey(
        String actionHint,
        String targetHint,
        String contextBucket,
        boolean success
    ) {
        return "motif_cluster_action_" + normalizeBundlePart(actionHint, "idle")
            + "_target_" + normalizeBundlePart(targetHint, "general")
            + "_context_" + normalizeBundlePart(contextBucket, "neutral_field_stable")
            + "_result_" + (success ? "success" : "failure");
    }

    private static double situationReflectionDelta(LearningEpisodeOutcome outcome) {
        double delta = outcome.success() ? 1.25D : -1.10D;
        delta += Math.min(0.45D, outcome.successCount() * 0.12D);
        delta -= Math.min(0.50D, outcome.failureCount() * 0.14D);
        if ("queue-idle".equals(outcome.finishedReason()) && outcome.success()) {
            delta += 0.20D;
        }
        if ("episode-switch".equals(outcome.finishedReason()) && !outcome.success()) {
            delta -= 0.15D;
        }
        return Math.max(-1.80D, Math.min(1.80D, delta));
    }

    private static double persistentMotifClusterDelta(
        LearningEpisodeOutcome outcome,
        String destination,
        String feedbackSummary,
        boolean dangerous
    ) {
        double delta = outcome.success() ? 0.95D : -0.90D;
        String normalizedDestination = normalizeBundlePart(destination, "unknown");
        String normalizedFeedback = normalizeBundlePart(feedbackSummary, "none");
        if (normalizedDestination.contains("secured")) {
            delta += 0.25D;
        } else if (normalizedDestination.contains("unknown") || normalizedDestination.contains("failed")) {
            delta -= 0.20D;
        }
        if (normalizedFeedback.startsWith("accepted") || normalizedFeedback.contains("affirmed")) {
            delta += 0.20D;
        } else if (normalizedFeedback.startsWith("resisted") || normalizedFeedback.contains("cancelled") || normalizedFeedback.contains("reinstructed")) {
            delta -= 0.25D;
        }
        if (dangerous) {
            delta -= 0.18D;
        }
        return Math.max(-1.60D, Math.min(1.60D, delta));
    }

    private static String describeSituationPattern(
        String actionHint,
        String targetHint,
        String inventoryHint,
        String supportHint,
        boolean dangerous,
        String destination,
        String finish
    ) {
        String normalizedInventory = inventoryHint == null || inventoryHint.isBlank() ? "neutral" : inventoryHint;
        String normalizedSupport = supportHint == null || supportHint.isBlank() ? "field" : supportHint.replace('_', ' ');
        String normalizedAction = actionHint == null || actionHint.isBlank() ? "idle" : actionHint;
        String normalizedTarget = targetHint == null || targetHint.isBlank() ? "-" : targetHint;
        return normalizedAction
            + " " + normalizedTarget
            + " with " + normalizedInventory
            + " inventory in " + normalizedSupport
            + " context under " + (dangerous ? "danger" : "stable")
            + " conditions favored " + destination + " and ended " + finish;
    }

    private static String normalizeActionHint(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return "";
        }
        return switch (actionId) {
            case "GATHER_RESOURCE" -> "gather";
            case "EXPLORE_AREA", "LEAD_WAY" -> "explore";
            case "DELIVER_ITEMS_TO_PLAYER", "STORE_ITEMS_IN_CONTAINER", "RETRIEVE_ITEMS_FROM_CONTAINER",
                "TAKE_ITEMS_FROM_PLAYER", "SORT_INVENTORY", "EQUIP_ITEM", "DROP_ITEMS" -> "inventory";
            case "PLANT_CROPS", "HARVEST_RIPE_CROPS", "PREPARE_FARMLAND" -> "farm";
            case "COMBAT_SUPPORT" -> "combat";
            case "BUILD_STRUCTURE", "DIG_TERRAIN" -> "build";
            case "CRAFT_RECIPE", "SMELT_ITEMS" -> "craft";
            case "FEED_ANIMALS", "BREED_ANIMALS", "SHEAR_SHEEP", "MILK_COW" -> "animal";
            default -> normalizeBundlePart(actionId.toLowerCase(java.util.Locale.ROOT), "");
        };
    }

    private record SituationReflectionSummary(
        String actionHint,
        String targetHint,
        String contextBucket,
        String destination,
        String finish,
        double score,
        int sampleCount
    ) {
        private boolean matches(String actionHint, String targetHint, String contextBucket) {
            boolean actionMatches = actionHint == null || actionHint.isBlank() || this.actionHint.equals(actionHint);
            boolean targetMatches = targetHint == null || targetHint.isBlank() || this.targetHint.equals(targetHint) || "general".equals(this.targetHint);
            boolean contextMatches = contextBucket == null
                || contextBucket.isBlank()
                || this.contextBucket.equals(contextBucket)
                || sharedSituationStem(this.contextBucket).equals(sharedSituationStem(contextBucket));
            return actionMatches && targetMatches && contextMatches;
        }

        private String label() {
            return actionHint + "/" + targetHint + " @ " + contextBucket + " -> " + destination + " (" + finish + ")";
        }

        private static SituationReflectionSummary from(String key, StrategyValueStats stats) {
            String normalized = key == null ? "" : key;
            if (!normalized.startsWith("situation_reflection_action_")) {
                return null;
            }
            String actionHint = between(normalized, "_action_", "_target_");
            String targetHint = between(normalized, "_target_", "_context_");
            String contextBucket = between(normalized, "_context_", "_destination_");
            String destination = between(normalized, "_destination_", "_finish_");
            String finish = after(normalized, "_finish_");
            if (actionHint.isBlank() || contextBucket.isBlank() || destination.isBlank()) {
                return null;
            }
            return new SituationReflectionSummary(
                actionHint,
                targetHint.isBlank() ? "general" : targetHint,
                contextBucket,
                destination,
                finish.isBlank() ? "open" : finish,
                stats.averageScore(),
                stats.sampleCount()
            );
        }
    }

    private record PersistentMotifClusterSummary(
        String actionHint,
        String targetHint,
        String contextBucket,
        boolean success,
        double score,
        int sampleCount
    ) {
        private static PersistentMotifClusterSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "motif_cluster_action_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int targetIndex = remainder.indexOf("_target_");
            int contextIndex = remainder.indexOf("_context_");
            int resultIndex = remainder.indexOf("_result_");
            if (targetIndex < 0 || contextIndex < 0 || resultIndex < 0 || targetIndex >= contextIndex || contextIndex >= resultIndex) {
                return null;
            }
            String action = remainder.substring(0, targetIndex);
            String target = remainder.substring(targetIndex + "_target_".length(), contextIndex);
            String context = remainder.substring(contextIndex + "_context_".length(), resultIndex);
            String result = remainder.substring(resultIndex + "_result_".length());
            return new PersistentMotifClusterSummary(
                normalizeBundlePart(action, "idle"),
                normalizeBundlePart(target, "general"),
                normalizeBundlePart(context, "neutral_field_stable"),
                "success".equals(result),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionHint, String targetHint, String contextBucket, boolean positive) {
            if (this.success != positive) {
                return false;
            }
            boolean actionMatches = actionHint.isBlank() || this.actionHint.equals(actionHint);
            boolean targetMatches = targetHint.isBlank() || this.targetHint.equals(targetHint) || "general".equals(this.targetHint);
            boolean contextMatches = this.contextBucket.equals(contextBucket)
                || sharedSituationStem(this.contextBucket).equals(sharedSituationStem(contextBucket));
            return actionMatches && targetMatches && contextMatches;
        }

        private String clusterId() {
            return this.actionHint + "/" + this.targetHint + "@" + this.contextBucket + "#" + (this.success ? "success" : "failure");
        }

        private JsonObject metadata() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.clusterId());
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("target", this.targetHint);
            metadata.addProperty("inventory", parsed.inventory());
            metadata.addProperty("support", parsed.support());
            metadata.addProperty("danger", parsed.danger());
            metadata.addProperty("result", this.success ? "success" : "failure");
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            return "Persistent cluster: id=" + this.clusterId()
                + ", action=" + this.actionHint
                + ", target=" + this.targetHint
                + ", inventory=" + parsed.inventory()
                + ", support=" + parsed.support()
                + ", danger=" + parsed.danger()
                + ", result=" + (this.success ? "success" : "failure")
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }

        private String structuredContextSummary() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            return "{id=" + this.clusterId()
                + ", action=" + this.actionHint
                + ", target=" + this.targetHint
                + ", inventory=" + parsed.inventory()
                + ", support=" + parsed.support()
                + ", danger=" + parsed.danger()
                + ", result=" + (this.success ? "success" : "failure")
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount
                + "}";
        }
    }

    private record SituationConceptAggregate(
        String actionHint,
        String targetHint,
        String contextBucket,
        String dominantDestination,
        String dominantFinish,
        double cumulativeScore,
        int sampleCount
    ) {
        private static SituationConceptAggregate from(SituationReflectionSummary summary) {
            return new SituationConceptAggregate(
                summary.actionHint(),
                summary.targetHint(),
                summary.contextBucket(),
                summary.destination(),
                summary.finish(),
                summary.score() * Math.max(1, summary.sampleCount()),
                Math.max(1, summary.sampleCount())
            );
        }

        private SituationConceptAggregate merge(SituationReflectionSummary summary) {
            double incomingWeight = summary.score() * Math.max(1, summary.sampleCount());
            boolean preferIncoming = Math.abs(incomingWeight) > Math.abs(this.cumulativeScore)
                || (Math.abs(incomingWeight) == Math.abs(this.cumulativeScore) && summary.sampleCount() > this.sampleCount);
            return new SituationConceptAggregate(
                this.actionHint,
                this.targetHint,
                this.contextBucket,
                preferIncoming ? summary.destination() : this.dominantDestination,
                preferIncoming ? summary.finish() : this.dominantFinish,
                this.cumulativeScore + incomingWeight,
                this.sampleCount + Math.max(1, summary.sampleCount())
            );
        }

        private double score() {
            if (this.sampleCount <= 0) {
                return 0.0D;
            }
            return this.cumulativeScore / this.sampleCount;
        }

        private String label() {
            return actionHint + "/" + targetHint + " @ " + contextBucket
                + " tends " + dominantDestination + " (" + dominantFinish + ")";
        }

        private String semanticReflection(boolean positive) {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            String inventory = parsed.inventory();
            String support = parsed.support();
            String danger = parsed.danger();
            String targetLabel = this.targetHint == null || this.targetHint.isBlank() ? "general work" : this.targetHint;
            String supportLabel = support.replace('_', ' ');
            String behavior = positive ? "usually works best" : "often breaks down";
            return "When handling " + targetLabel
                + " with " + inventory
                + " inventory in " + supportLabel
                + " / " + danger
                + " context, " + this.actionHint
                + " " + behavior
                + " by favoring " + this.dominantDestination
                + " and ending " + this.dominantFinish;
        }

        private String causeAwareReflection(boolean positive) {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            String inventory = parsed.inventory();
            String support = parsed.support();
            String danger = parsed.danger();
            String targetLabel = this.targetHint == null || this.targetHint.isBlank() ? "general work" : this.targetHint;
            String cause = inferCauseLabel(support, danger, this.dominantDestination, this.dominantFinish);
            String tendency = positive ? "reusable" : "risky";
            return "Situation " + tendency + ": " + this.actionHint + " on " + targetLabel
                + " tends to be " + cause
                + " when inventory is " + inventory
                + ", support is " + support.replace('_', ' ')
                + ", and the loop ends " + this.dominantFinish;
        }

        private String motifKey() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            return this.actionHint + "|"
                + inferCauseLabel(parsed.support(), parsed.danger(), this.dominantDestination, this.dominantFinish) + "|"
                + parsed.inventory() + "|"
                + parsed.support() + "|"
                + parsed.danger();
        }

        private static String inferCauseLabel(String support, String danger, String destination, String finish) {
            if ("owner".equals(support) || support.startsWith("owner")) {
                return destination.contains("owner") ? "owner-handoff friendly" : "owner-near but mismatched";
            }
            if (support.contains("container")) {
                if (destination.contains("container")) {
                    return "storage-supported";
                }
                return "container-visible but underused";
            }
            if ("danger".equals(danger)) {
                return finish.contains("switch") ? "field-risk fragile" : "field-risk pressured";
            }
            if (destination.contains("unknown")) {
                return "unsupported carry loop";
            }
            return "context-aligned";
        }
    }

    private record SituationMotifAggregate(
        String actionHint,
        String causeLabel,
        String inventory,
        String support,
        String danger,
        String dominantTarget,
        String dominantDestination,
        String dominantFinish,
        double cumulativeScore,
        int sampleCount
    ) {
        private static SituationMotifAggregate from(SituationConceptAggregate concept) {
            ParsedSituationContext parsed = parseSituationContext(concept.contextBucket());
            return new SituationMotifAggregate(
                concept.actionHint(),
                SituationConceptAggregate.inferCauseLabel(parsed.support(), parsed.danger(), concept.dominantDestination(), concept.dominantFinish()),
                parsed.inventory(),
                parsed.support(),
                parsed.danger(),
                concept.targetHint(),
                concept.dominantDestination(),
                concept.dominantFinish(),
                concept.score() * Math.max(1, concept.sampleCount()),
                Math.max(1, concept.sampleCount())
            );
        }

        private SituationMotifAggregate merge(SituationConceptAggregate concept) {
            double incomingWeight = concept.score() * Math.max(1, concept.sampleCount());
            boolean preferIncoming = Math.abs(incomingWeight) > Math.abs(this.cumulativeScore)
                || (Math.abs(incomingWeight) == Math.abs(this.cumulativeScore) && concept.sampleCount() > this.sampleCount);
            return new SituationMotifAggregate(
                this.actionHint,
                this.causeLabel,
                this.inventory,
                this.support,
                this.danger,
                preferIncoming ? concept.targetHint() : this.dominantTarget,
                preferIncoming ? concept.dominantDestination() : this.dominantDestination,
                preferIncoming ? concept.dominantFinish() : this.dominantFinish,
                this.cumulativeScore + incomingWeight,
                this.sampleCount + Math.max(1, concept.sampleCount())
            );
        }

        private double score() {
            if (this.sampleCount <= 0) {
                return 0.0D;
            }
            return this.cumulativeScore / this.sampleCount;
        }

        private String summary(boolean positive) {
            String tendency = positive ? "Reusable motif" : "Risk motif";
            String target = this.dominantTarget == null || this.dominantTarget.isBlank() ? "general" : this.dominantTarget;
            return tendency + ": " + this.actionHint
                + " " + this.causeLabel
                + " for " + target
                + " with evidence=" + this.inventory + "/" + this.support + "/" + this.danger
                + " -> " + this.dominantDestination + " (" + this.dominantFinish + ")"
                + " x" + this.sampleCount;
        }

        private String evidenceSummary(boolean positive) {
            String tendency = positive ? "trusted because" : "avoided because";
            String target = this.dominantTarget == null || this.dominantTarget.isBlank() ? "general" : this.dominantTarget;
            return "Motif " + tendency + " " + this.actionHint
                + " on " + target
                + " repeatedly showed " + this.causeLabel
                + " with evidence " + this.inventory + "/" + this.support + "/" + this.danger
                + ", destination=" + this.dominantDestination
                + ", finish=" + this.dominantFinish
                + ", samples=" + this.sampleCount
                + ", avg=" + String.format(java.util.Locale.ROOT, "%.2f", score());
        }
    }

    private record ParsedSituationContext(String inventory, String support, String danger) {
    }

    private record MotifTraceSummary(
        String actionHint,
        String targetHint,
        String contextBucket,
        String destination,
        String finish,
        boolean success,
        String inventoryDelta,
        String destinationDelta,
        String riskLabel,
        String playerFeedback,
        String detail,
        long gameTime
    ) {
        private boolean matches(PlanningFocus focus, boolean positive) {
            if (this.success != positive) {
                return false;
            }
            String actionHint = normalizeBundlePart(focus.actionHint(), "");
            String targetHint = normalizeBundlePart(focus.targetHint(), "");
            String contextBucket = contextBucketForPlanningFocus(focus);
            boolean actionMatches = actionHint.isBlank() || this.actionHint.equals(actionHint);
            boolean targetMatches = targetHint.isBlank() || this.targetHint.equals(targetHint) || "general".equals(this.targetHint);
            boolean contextMatches = this.contextBucket.equals(contextBucket)
                || sharedSituationStem(this.contextBucket).equals(sharedSituationStem(contextBucket));
            return actionMatches && targetMatches && contextMatches;
        }

        private String aggregateKey() {
            return this.actionHint + "|" + this.targetHint + "|" + this.contextBucket + "|" + this.destination + "|" + this.finish + "|" + this.success;
        }

        private String clusterKey() {
            return this.actionHint + "|" + this.targetHint + "|" + this.contextBucket + "|" + this.success;
        }

        private static MotifTraceSummary from(MemoryEvent event) {
            if (event == null || event.summary() == null || !event.summary().startsWith("Motif trace: ")) {
                return null;
            }
            String summary = event.summary();
            String action = extractSummaryField(summary, "action");
            String target = extractSummaryField(summary, "target");
            String context = extractSummaryField(summary, "context");
            String destination = extractSummaryField(summary, "destination");
            String finish = extractSummaryField(summary, "finish");
            String result = extractSummaryField(summary, "result");
            String inventoryDelta = extractSummaryField(summary, "inventory_delta");
            String destinationDelta = extractSummaryField(summary, "destination_delta");
            String riskLabel = extractSummaryField(summary, "risk");
            String playerFeedback = extractSummaryField(summary, "feedback");
            String detail = extractSummaryField(summary, "detail");
            if (action.isBlank() || context.isBlank() || destination.isBlank()) {
                return null;
            }
            return new MotifTraceSummary(
                normalizeBundlePart(action, "idle"),
                normalizeBundlePart(target, "general"),
                normalizeBundlePart(context, "neutral_field_stable"),
                normalizeBundlePart(destination, "unknown"),
                normalizeBundlePart(finish, "open"),
                "success".equalsIgnoreCase(result),
                inventoryDelta,
                destinationDelta,
                riskLabel,
                playerFeedback,
                detail,
                event.gameTime()
            );
        }
    }

    private record MotifConsequenceAggregate(
        String actionHint,
        String targetHint,
        String contextBucket,
        boolean success,
        String dominantDestination,
        String dominantFinish,
        String dominantFeedback,
        String dominantRisk,
        String latestInventoryDelta,
        String latestDestinationDelta,
        String latestDetail,
        String traceHistory,
        double inventoryCauseScore,
        double destinationCauseScore,
        double feedbackCauseScore,
        double riskCauseScore,
        long lastGameTime,
        int sampleCount
    ) {
        private static MotifConsequenceAggregate from(MotifTraceSummary summary) {
            return new MotifConsequenceAggregate(
                summary.actionHint(),
                summary.targetHint(),
                summary.contextBucket(),
                summary.success(),
                summary.destination(),
                summary.finish(),
                summary.playerFeedback(),
                summary.riskLabel(),
                summary.inventoryDelta(),
                summary.destinationDelta(),
                summary.detail(),
                traceSnippet(summary),
                inventoryCauseContribution(summary),
                destinationCauseContribution(summary),
                feedbackCauseContribution(summary),
                riskCauseContribution(summary),
                summary.gameTime(),
                1
            );
        }

        private MotifConsequenceAggregate merge(MotifTraceSummary summary) {
            boolean preferIncoming = summary.gameTime() >= this.lastGameTime;
            return new MotifConsequenceAggregate(
                this.actionHint,
                this.targetHint,
                this.contextBucket,
                this.success,
                chooseDominant(preferIncoming, this.dominantDestination, summary.destination()),
                chooseDominant(preferIncoming, this.dominantFinish, summary.finish()),
                chooseDominant(preferIncoming, this.dominantFeedback, summary.playerFeedback()),
                chooseDominant(preferIncoming, this.dominantRisk, summary.riskLabel()),
                preferIncoming ? summary.inventoryDelta() : this.latestInventoryDelta,
                preferIncoming ? summary.destinationDelta() : this.latestDestinationDelta,
                preferIncoming ? summary.detail() : this.latestDetail,
                mergeTraceHistory(this.traceHistory, traceSnippet(summary), preferIncoming),
                this.inventoryCauseScore + inventoryCauseContribution(summary),
                this.destinationCauseScore + destinationCauseContribution(summary),
                this.feedbackCauseScore + feedbackCauseContribution(summary),
                this.riskCauseScore + riskCauseContribution(summary),
                Math.max(this.lastGameTime, summary.gameTime()),
                this.sampleCount + 1
            );
        }

        private String summary() {
            return this.actionHint + "/" + this.targetHint
                + " @ " + this.contextBucket
                + " repeated x" + this.sampleCount
                + ", dominant=" + blankToDashStatic(this.dominantDestination) + "(" + blankToDashStatic(this.dominantFinish) + ")"
                + ", feedback=" + blankToDashStatic(this.dominantFeedback)
                + ", risk=" + blankToDashStatic(this.dominantRisk)
                + ", inventory=" + blankToDashStatic(this.latestInventoryDelta)
                + ", destination_delta=" + blankToDashStatic(this.latestDestinationDelta)
                + ", traces=" + blankToDashStatic(this.traceHistory)
                + ", latest=" + blankToDashStatic(this.latestDetail);
        }

        private String causeSummary() {
            return this.actionHint + "/" + this.targetHint
                + " @ " + this.contextBucket
                + " learns via " + primaryCauseLabel()
                + " [inventory=" + formatCause(this.inventoryCauseScore)
                + ", destination=" + formatCause(this.destinationCauseScore)
                + ", feedback=" + formatCause(this.feedbackCauseScore)
                + ", risk=" + formatCause(this.riskCauseScore)
                + "] x" + this.sampleCount;
        }

        private String causeEvidenceSummary() {
            return this.actionHint + "/" + this.targetHint
                + " @ " + this.contextBucket
                + " because " + primaryCauseLabel()
                + " from traces " + blankToDashStatic(this.traceHistory)
                + ", destination=" + blankToDashStatic(this.dominantDestination)
                + ", feedback=" + blankToDashStatic(this.dominantFeedback)
                + ", risk=" + blankToDashStatic(this.dominantRisk);
        }

        private String causeExampleSummary() {
            return this.actionHint + "/" + this.targetHint
                + " @ " + this.contextBucket
                + " example: " + primaryCauseLabel()
                + " with " + blankToDashStatic(this.traceHistory)
                + ", inventory=" + blankToDashStatic(this.latestInventoryDelta)
                + ", destination_delta=" + blankToDashStatic(this.latestDestinationDelta)
                + ", latest=" + blankToDashStatic(this.latestDetail);
        }

        private String bundleSummary() {
            return this.actionHint + "/" + this.targetHint
                + " @ " + this.contextBucket
                + " bundle x" + this.sampleCount
                + " -> " + blankToDashStatic(this.dominantDestination) + "(" + blankToDashStatic(this.dominantFinish) + ")"
                + ", cause=" + primaryCauseLabel()
                + ", traces=" + blankToDashStatic(this.traceHistory)
                + ", latest=" + blankToDashStatic(this.latestDetail);
        }

        private double primaryCauseMagnitude() {
            return Math.max(
                Math.max(Math.abs(this.inventoryCauseScore), Math.abs(this.destinationCauseScore)),
                Math.max(Math.abs(this.feedbackCauseScore), Math.abs(this.riskCauseScore))
            );
        }

        private String primaryCauseLabel() {
            double inventory = Math.abs(this.inventoryCauseScore);
            double destination = Math.abs(this.destinationCauseScore);
            double feedback = Math.abs(this.feedbackCauseScore);
            double risk = Math.abs(this.riskCauseScore);
            if (feedback >= inventory && feedback >= destination && feedback >= risk) {
                return this.feedbackCauseScore >= 0.0D ? "player acceptance" : "player resistance";
            }
            if (destination >= inventory && destination >= risk) {
                return this.destinationCauseScore >= 0.0D ? "destination secured" : "destination instability";
            }
            if (inventory >= risk) {
                return this.inventoryCauseScore >= 0.0D ? "resource gain" : "resource loss";
            }
            return this.riskCauseScore >= 0.0D ? "risk stability" : "risk pressure";
        }

        private static String chooseDominant(boolean preferIncoming, String existing, String incoming) {
            if (incoming == null || incoming.isBlank() || "-".equals(incoming)) {
                return existing;
            }
            if (existing == null || existing.isBlank() || "-".equals(existing)) {
                return incoming;
            }
            return preferIncoming ? incoming : existing;
        }

        private static double inventoryCauseContribution(MotifTraceSummary summary) {
            String delta = blankToDashStatic(summary.inventoryDelta()).toLowerCase(java.util.Locale.ROOT);
            if (delta.contains("+")) {
                return 1.0D;
            }
            if (delta.contains("-")) {
                return -1.0D;
            }
            return 0.0D;
        }

        private static double destinationCauseContribution(MotifTraceSummary summary) {
            String destination = blankToDashStatic(summary.destination()).toLowerCase(java.util.Locale.ROOT);
            String delta = blankToDashStatic(summary.destinationDelta()).toLowerCase(java.util.Locale.ROOT);
            if (destination.contains("secured") || delta.contains("+")) {
                return 1.1D;
            }
            if (destination.contains("unknown") || destination.contains("failed") || delta.contains("-")) {
                return -1.1D;
            }
            return 0.0D;
        }

        private static double feedbackCauseContribution(MotifTraceSummary summary) {
            String feedback = blankToDashStatic(summary.playerFeedback()).toLowerCase(java.util.Locale.ROOT);
            if (feedback.startsWith("accepted") || feedback.contains("affirmed") || feedback.contains("resumed")) {
                return 1.2D;
            }
            if (feedback.startsWith("resisted") || feedback.contains("cancelled") || feedback.contains("reinstructed") || feedback.contains("paused")) {
                return -1.2D;
            }
            if (feedback.startsWith("mixed")) {
                return -0.2D;
            }
            return 0.0D;
        }

        private static double riskCauseContribution(MotifTraceSummary summary) {
            String risk = blankToDashStatic(summary.riskLabel()).toLowerCase(java.util.Locale.ROOT);
            return switch (risk) {
                case "low" -> 0.7D;
                case "high" -> -0.9D;
                default -> 0.0D;
            };
        }

        private static String formatCause(double score) {
            return String.format(java.util.Locale.ROOT, "%.1f", score);
        }

        private static String traceSnippet(MotifTraceSummary summary) {
            return blankToDashStatic(summary.destination())
                + "(" + blankToDashStatic(summary.finish()) + ")"
                + "/feedback=" + blankToDashStatic(summary.playerFeedback())
                + "/risk=" + blankToDashStatic(summary.riskLabel());
        }

        private static String mergeTraceHistory(String existing, String incoming, boolean preferIncoming) {
            String normalizedExisting = existing == null ? "" : existing.trim();
            String normalizedIncoming = incoming == null ? "" : incoming.trim();
            if (normalizedExisting.isBlank()) {
                return normalizedIncoming;
            }
            if (normalizedIncoming.isBlank() || normalizedExisting.contains(normalizedIncoming)) {
                return normalizedExisting;
            }
            String merged = preferIncoming
                ? normalizedIncoming + " <= " + normalizedExisting
                : normalizedExisting + " <= " + normalizedIncoming;
            String[] parts = merged.split(" <= ");
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < Math.min(3, parts.length); i++) {
                if (i > 0) {
                    builder.append(" <= ");
                }
                builder.append(parts[i]);
            }
            return builder.toString();
        }
    }

    private record MotifTraceAggregate(
        String actionHint,
        String targetHint,
        String contextBucket,
        String destination,
        String finish,
        boolean success,
        String latestInventoryDelta,
        String latestDestinationDelta,
        String dominantRiskLabel,
        String latestPlayerFeedback,
        String latestDetail,
        long lastGameTime,
        int sampleCount
    ) {
        private static MotifTraceAggregate from(MotifTraceSummary summary) {
            return new MotifTraceAggregate(
                summary.actionHint(),
                summary.targetHint(),
                summary.contextBucket(),
                summary.destination(),
                summary.finish(),
                summary.success(),
                summary.inventoryDelta(),
                summary.destinationDelta(),
                summary.riskLabel(),
                summary.playerFeedback(),
                summary.detail(),
                summary.gameTime(),
                1
            );
        }

        private MotifTraceAggregate merge(MotifTraceSummary summary) {
            boolean preferIncoming = summary.gameTime() >= this.lastGameTime;
            return new MotifTraceAggregate(
                this.actionHint,
                this.targetHint,
                this.contextBucket,
                this.destination,
                this.finish,
                this.success,
                preferIncoming ? summary.inventoryDelta() : this.latestInventoryDelta,
                preferIncoming ? summary.destinationDelta() : this.latestDestinationDelta,
                preferIncoming ? summary.riskLabel() : this.dominantRiskLabel,
                preferIncoming ? summary.playerFeedback() : this.latestPlayerFeedback,
                preferIncoming ? summary.detail() : this.latestDetail,
                Math.max(this.lastGameTime, summary.gameTime()),
                this.sampleCount + 1
            );
        }

        private String summary() {
            return this.actionHint + "/" + this.targetHint
                + " @ " + this.contextBucket
                + " -> " + this.destination + "(" + this.finish + ")"
                + " x" + this.sampleCount
                + ", risk=" + blankToDashStatic(this.dominantRiskLabel)
                + ", inventory=" + blankToDashStatic(this.latestInventoryDelta)
                + ", destination_delta=" + blankToDashStatic(this.latestDestinationDelta)
                + ", feedback=" + blankToDashStatic(this.latestPlayerFeedback)
                + ", latest=" + blankToDashStatic(this.latestDetail);
        }
    }

    private static ParsedSituationContext parseSituationContext(String contextBucket) {
        if (contextBucket == null || contextBucket.isBlank()) {
            return new ParsedSituationContext("neutral", "field", "stable");
        }
        int firstUnderscore = contextBucket.indexOf('_');
        int lastUnderscore = contextBucket.lastIndexOf('_');
        if (firstUnderscore < 0 || lastUnderscore <= firstUnderscore) {
            return new ParsedSituationContext(normalizeBundlePart(contextBucket, "neutral"), "field", "stable");
        }
        String inventory = contextBucket.substring(0, firstUnderscore);
        String support = contextBucket.substring(firstUnderscore + 1, lastUnderscore);
        String danger = contextBucket.substring(lastUnderscore + 1);
        return new ParsedSituationContext(
            inventory.isBlank() ? "neutral" : inventory,
            support.isBlank() ? "field" : support,
            danger.isBlank() ? "stable" : danger
        );
    }

    private static String extractSummaryField(String summary, String field) {
        if (summary == null || summary.isBlank() || field == null || field.isBlank()) {
            return "";
        }
        String token = field + "=";
        int start = summary.indexOf(token);
        if (start < 0) {
            return "";
        }
        start += token.length();
        int end = summary.indexOf(", ", start);
        if (end < 0) {
            end = summary.length();
        }
        return summary.substring(start, end).trim();
    }

    private static int parseSummaryInt(String summary, String field) {
        String value = extractSummaryField(summary, field);
        if (value.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static String blankToDashStatic(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String sharedSituationStem(String contextBucket) {
        if (contextBucket == null || contextBucket.isBlank()) {
            return "";
        }
        int lastUnderscore = contextBucket.lastIndexOf('_');
        return lastUnderscore > 0 ? contextBucket.substring(0, lastUnderscore) : contextBucket;
    }

    private static String sharedActionStem(String actionHint) {
        String normalized = normalizeBundlePart(actionHint, "");
        if (normalized.isBlank()) {
            return "";
        }
        int underscore = normalized.indexOf('_');
        return underscore > 0 ? normalized.substring(0, underscore) : normalized;
    }

    private static String between(String value, String startToken, String endToken) {
        if (value == null || value.isBlank()) {
            return "";
        }
        int startIndex = value.indexOf(startToken);
        if (startIndex < 0) {
            return "";
        }
        startIndex += startToken.length();
        int endIndex = value.indexOf(endToken, startIndex);
        if (endIndex < 0 || endIndex <= startIndex) {
            return "";
        }
        return value.substring(startIndex, endIndex);
    }

    private static String after(String value, String token) {
        if (value == null || value.isBlank()) {
            return "";
        }
        int startIndex = value.indexOf(token);
        if (startIndex < 0) {
            return "";
        }
        startIndex += token.length();
        if (startIndex >= value.length()) {
            return "";
        }
        return value.substring(startIndex);
    }

    private static double roleVerificationComponentMatchScore(
        String storedSummary,
        RoleRuntimeEvidence evidence,
        String role,
        String rationale
    ) {
        if (storedSummary == null || storedSummary.isBlank() || evidence == null) {
            return 0.0D;
        }
        String type = summaryTypeForStoredComponent(storedSummary);
        String value = summaryValueForStoredComponent(storedSummary);
        RetrievalComponent component = new RetrievalComponent(type, value, "", 0.0D);
        String normalizedEvidence = normalizeEvidence((role == null ? "" : role) + " "
            + (rationale == null ? "" : rationale) + " "
            + evidence.normalizedEvidence());
        return rationaleMatchScore(component, normalizedEvidence);
    }

    private record RoleRuntimeEvidence(
        String actionId,
        String targetHint,
        boolean success,
        String outcomeKind,
        String detail,
        String inventoryDeltaSummary,
        String destinationDeltaSummary,
        String workCycleSummary,
        String inventoryHint,
        boolean ownerVisible,
        double ownerDistance,
        int nearbyHostileCount,
        boolean night,
        boolean lowHealth,
        int nearbyContainerBlocks,
        int nearbyVillagerCount,
        int nearbyHazardBlocks
    ) {
        private RoleRuntimeEvidence {
            actionId = actionId == null ? "" : actionId;
            targetHint = targetHint == null ? "" : targetHint;
            outcomeKind = outcomeKind == null ? "" : outcomeKind;
            detail = detail == null ? "" : detail;
            inventoryDeltaSummary = inventoryDeltaSummary == null ? "" : inventoryDeltaSummary;
            destinationDeltaSummary = destinationDeltaSummary == null ? "" : destinationDeltaSummary;
            workCycleSummary = workCycleSummary == null ? "" : workCycleSummary;
            inventoryHint = inventoryHint == null ? "" : inventoryHint;
        }

        private String contextBucket() {
            String supportHint = this.ownerVisible && this.ownerDistance <= 8.0D
                ? "owner_nearby"
                : this.nearbyContainerBlocks > 0 ? "container_supported" : "field";
            return CompanionMemoryStore.contextBucket(this.inventoryHint, supportHint, this.nearbyHostileCount > 0 || this.nearbyHazardBlocks > 0);
        }

        private String normalizedEvidence() {
            StringBuilder builder = new StringBuilder();
            builder.append(actionId).append(' ')
                .append(targetHint).append(' ')
                .append(outcomeKind).append(' ')
                .append(detail).append(' ')
                .append(inventoryDeltaSummary).append(' ')
                .append(destinationDeltaSummary).append(' ')
                .append(workCycleSummary).append(' ')
                .append(inventoryHint).append(' ');
            if (ownerVisible) {
                builder.append("owner player visible deliver handoff ");
            }
            if (ownerVisible && ownerDistance <= 8.0D) {
                builder.append("owner nearby close escort support ");
            }
            if (nearbyContainerBlocks > 0) {
                builder.append("container chest barrel storage nearby ");
            }
            if (nearbyVillagerCount > 0) {
                builder.append("villager merchant trade nearby ");
            }
            if (nearbyHostileCount > 0 || nearbyHazardBlocks > 0) {
                builder.append("danger hostile hazard risk ");
            }
            if (night) {
                builder.append("night dark ");
            }
            if (lowHealth) {
                builder.append("low health hurt injured ");
            }
            if (success) {
                builder.append("success completed verified ");
            } else {
                builder.append("failed blocked retry replan unverified ");
            }
            return normalizeEvidence(builder.toString());
        }
    }

    private static String firstSummaryToken(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        String value = values.getFirst();
        if (value == null || value.isBlank()) {
            return "";
        }
        int separator = value.indexOf('=');
        if (separator > 0) {
            return value.substring(0, separator).trim();
        }
        separator = value.indexOf(':');
        return separator > 0 ? value.substring(0, separator).trim() : value.trim();
    }

    private List<RetrievalComponent> buildRetrievalComponents(CompanionEntity companion, String type, List<String> summaries) {
        if (summaries == null || summaries.isEmpty()) {
            return List.of();
        }
        List<RetrievalComponent> components = new ArrayList<>();
        for (String summary : summaries) {
            if (summary == null || summary.isBlank()) {
                continue;
            }
            components.add(new RetrievalComponent(
                type,
                summary,
                retrievalComponentScoreKey(type, summary),
                companion.getMemorySystem().getStrategyValue(retrievalComponentScoreKey(type, summary))
            ));
        }
        return components;
    }

    private List<RetrievalComponent> buildPersistentClusterComponents(
        CompanionEntity companion,
        List<PersistentMotifClusterSummary> clusters
    ) {
        if (clusters == null || clusters.isEmpty()) {
            return List.of();
        }
        PlanningFocus focus = derivePlanningFocus(companion);
        List<RetrievalComponent> components = new ArrayList<>();
        for (PersistentMotifClusterSummary cluster : clusters) {
            if (cluster == null) {
                continue;
            }
            String summary = cluster.summary();
            components.add(new RetrievalComponent(
                "cluster",
                summary,
                retrievalComponentScoreKey("cluster", summary),
                companion.getMemorySystem().getStrategyValue(retrievalComponentScoreKey("cluster", summary))
                    + companion.getMemorySystem().getStrategyValue(persistentClusterCitationScoreKey(cluster.clusterId())),
                buildPersistentClusterMetadata(companion, cluster)
            ));
            String factorEvidence = persistentClusterFactorEvidenceSummary(companion, cluster);
            if (!factorEvidence.isBlank()) {
                JsonObject factorMetadata = buildPersistentClusterMetadata(companion, cluster);
                factorMetadata.addProperty("evidence_kind", "factor");
                components.add(new RetrievalComponent(
                    "cluster_evidence",
                    "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=factor, detail=" + factorEvidence,
                    retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=factor, detail=" + factorEvidence),
                    companion.getMemorySystem().getStrategyValue(
                        retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=factor, detail=" + factorEvidence)
                    ) + evidenceCitationBias(
                        companion,
                        retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=factor, detail=" + factorEvidence),
                        actionIdForPlanningFocus(focus),
                        focus.actionHint(),
                        focus.targetHint()
                    ),
                    factorMetadata
                ));
            }
            String bundleEvidence = persistentClusterEpisodeBundleSummary(companion, cluster);
            if (!bundleEvidence.isBlank()) {
                JsonObject bundleMetadata = buildPersistentClusterMetadata(companion, cluster);
                bundleMetadata.addProperty("evidence_kind", "bundle");
                components.add(new RetrievalComponent(
                    "cluster_evidence",
                    "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=bundle, detail=" + bundleEvidence,
                    retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=bundle, detail=" + bundleEvidence),
                    companion.getMemorySystem().getStrategyValue(
                        retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=bundle, detail=" + bundleEvidence)
                    ) + evidenceCitationBias(
                        companion,
                        retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=bundle, detail=" + bundleEvidence),
                        actionIdForPlanningFocus(focus),
                        focus.actionHint(),
                        focus.targetHint()
                    ),
                    bundleMetadata
                ));
            }
            String causeEvidence = persistentClusterCauseEvidenceSummary(companion, cluster);
            if (!causeEvidence.isBlank()) {
                JsonObject causeMetadata = buildPersistentClusterMetadata(companion, cluster);
                causeMetadata.addProperty("evidence_kind", "cause");
                components.add(new RetrievalComponent(
                    "cluster_evidence",
                    "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=cause, detail=" + causeEvidence,
                    retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=cause, detail=" + causeEvidence),
                    companion.getMemorySystem().getStrategyValue(
                        retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=cause, detail=" + causeEvidence)
                    ) + evidenceCitationBias(
                        companion,
                        retrievalComponentScoreKey("cluster_evidence", "Cluster evidence: cluster=" + cluster.clusterId() + ", kind=cause, detail=" + causeEvidence),
                        actionIdForPlanningFocus(focus),
                        focus.actionHint(),
                        focus.targetHint()
                    ),
                    causeMetadata
                ));
            }
        }
        return components;
    }

    private List<RetrievalComponent> buildPersistentEvidenceMotifComponents(
        CompanionEntity companion,
        List<PersistentMotifClusterSummary> clusters
    ) {
        if (companion == null || clusters == null || clusters.isEmpty()) {
            return List.of();
        }
        java.util.Map<String, EvidenceMotifSummary> motifs = new java.util.LinkedHashMap<>();
        for (PersistentMotifClusterSummary cluster : clusters) {
            if (cluster == null) {
                continue;
            }
            addEvidenceMotif(motifs, companion, cluster, "factor", persistentClusterFactorEvidenceSummary(companion, cluster));
            addEvidenceMotif(motifs, companion, cluster, "bundle", persistentClusterEpisodeBundleSummary(companion, cluster));
            addEvidenceMotif(motifs, companion, cluster, "cause", persistentClusterCauseEvidenceSummary(companion, cluster));
        }
        List<RetrievalComponent> components = new ArrayList<>(motifs.values().stream()
            .sorted(java.util.Comparator
                .comparingDouble(EvidenceMotifSummary::score)
                .reversed()
                .thenComparing(EvidenceMotifSummary::key))
            .limit(Math.max(1, clusters.size()))
            .map(motif -> new RetrievalComponent(
                "cluster_evidence_motif",
                motif.summary(),
                evidenceMotifRetrievalKey(motif.key()),
                motif.score(),
                motif.metadata()
            ))
            .toList());
        components.addAll(buildEvidenceMotifRoleFamilyComponents(companion, motifs.values()));
        return List.copyOf(components);
    }

    private List<RetrievalComponent> buildEvidenceMotifRoleFamilyComponents(
        CompanionEntity companion,
        java.util.Collection<EvidenceMotifSummary> motifs
    ) {
        if (companion == null || motifs == null || motifs.isEmpty()) {
            return List.of();
        }
        java.util.ArrayList<RoleEvidenceMotifFamilySummary> families = new java.util.ArrayList<>();
        for (EvidenceMotifSummary motif : motifs) {
            if (motif == null) {
                continue;
            }
            for (String role : List.of("target", "method", "stop")) {
                double roleBias = companion.getMemorySystem().getStrategyValue(evidenceMotifRoleFamilyWeightKey(role, motif.key()));
                if (Math.abs(roleBias) < 0.12D) {
                    continue;
                }
                families.add(RoleEvidenceMotifFamilySummary.from(role, motif, roleBias));
            }
        }
        return families.stream()
            .sorted(java.util.Comparator
                .comparingDouble(RoleEvidenceMotifFamilySummary::score)
                .reversed()
                .thenComparing(RoleEvidenceMotifFamilySummary::key))
            .limit(6)
            .map(family -> new RetrievalComponent(
                "cluster_evidence_role_family",
                family.summary(),
                retrievalComponentScoreKey("cluster_evidence_role_family", family.summary()),
                family.score(),
                family.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleHistoryClusterComponents(
        CompanionEntity companion,
        List<RoleHistoryClusterSummary> clusters
    ) {
        if (companion == null || clusters == null || clusters.isEmpty()) {
            return List.of();
        }
        return clusters.stream()
            .filter(cluster -> cluster != null)
            .sorted(java.util.Comparator
                .comparingDouble(RoleHistoryClusterSummary::score)
                .reversed()
                .thenComparing(RoleHistoryClusterSummary::clusterId))
            .limit(6)
            .map(cluster -> new RetrievalComponent(
                "cluster_evidence_role_history",
                cluster.summary(),
                evidenceMotifRoleHistoryClusterRetrievalKey(cluster.role(), cluster.motifKey()),
                cluster.score(),
                cluster.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleHistoryFamilyComponents(
        CompanionEntity companion,
        List<RoleHistoryFamilySummary> families
    ) {
        if (companion == null || families == null || families.isEmpty()) {
            return List.of();
        }
        return families.stream()
            .filter(family -> family != null)
            .map(family -> new RankedRoleHistoryFamily(
                family,
                family.score() + roleHistoryFamilyCitationBias(companion, family)
            ))
            .sorted(java.util.Comparator
                .comparingDouble(RankedRoleHistoryFamily::score)
                .reversed()
                .thenComparing(entry -> entry.family().familyId()))
            .limit(6)
            .map(entry -> new RetrievalComponent(
                "cluster_evidence_role_history_family",
                entry.family().summary(),
                evidenceMotifRoleHistoryFamilyRetrievalKey(entry.family().role(), entry.family().familyMotifKey()),
                entry.score(),
                entry.family().metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleHistoryFamilyGroupComponents(
        CompanionEntity companion,
        List<RoleHistoryFamilyGroupSummary> groups
    ) {
        if (companion == null || groups == null || groups.isEmpty()) {
            return List.of();
        }
        return groups.stream()
            .filter(group -> group != null)
            .sorted(java.util.Comparator
                .comparingDouble((RoleHistoryFamilyGroupSummary group) -> group.score() + roleHistoryFamilyGroupCompetitionBias(companion, group))
                .reversed()
                .thenComparing(RoleHistoryFamilyGroupSummary::groupId))
            .limit(6)
            .map(group -> new RetrievalComponent(
                "cluster_evidence_role_history_family_group",
                group.summary(),
                roleHistoryFamilyGroupRetrievalKey(group.groupKey()),
                group.score(),
                group.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleHistoryFamilyGroupCompetitionComponents(
        CompanionEntity companion,
        List<RoleHistoryFamilyGroupCompetitionSummary> competitions
    ) {
        if (companion == null || competitions == null || competitions.isEmpty()) {
            return List.of();
        }
        return competitions.stream()
            .filter(competition -> competition != null)
            .sorted(java.util.Comparator
                .comparingDouble(RoleHistoryFamilyGroupCompetitionSummary::score)
                .reversed()
                .thenComparing(RoleHistoryFamilyGroupCompetitionSummary::competitionId))
            .limit(4)
            .map(competition -> new RetrievalComponent(
                "cluster_evidence_role_history_family_group_competition",
                competition.summary(),
                roleHistoryFamilyGroupCompetitionRetrievalKey(competition.competitionKey()),
                competition.score(),
                competition.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleHistoryFamilyGroupTrendComponents(
        CompanionEntity companion,
        List<RoleHistoryFamilyGroupTrendSummary> trends
    ) {
        if (companion == null || trends == null || trends.isEmpty()) {
            return List.of();
        }
        return trends.stream()
            .filter(trend -> trend != null)
            .sorted(java.util.Comparator
                .comparingDouble(RoleHistoryFamilyGroupTrendSummary::score)
                .reversed()
                .thenComparing(RoleHistoryFamilyGroupTrendSummary::trendId))
            .limit(4)
            .map(trend -> new RetrievalComponent(
                "cluster_evidence_role_history_family_group_trend",
                trend.summary(),
                roleHistoryFamilyGroupTrendRetrievalKey(trend.trendKey()),
                trend.score(),
                trend.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleReasoningSummaryComponents(
        CompanionEntity companion,
        List<RoleReasoningSummary> summaries
    ) {
        if (companion == null || summaries == null || summaries.isEmpty()) {
            return List.of();
        }
        return summaries.stream()
            .filter(summary -> summary != null)
            .sorted(java.util.Comparator
                .comparingDouble((RoleReasoningSummary summary) -> summary.score() + roleReasoningSummaryCitationBias(companion, summary))
                .reversed()
                .thenComparing(RoleReasoningSummary::summaryId))
            .limit(4)
            .map(summary -> new RetrievalComponent(
                "cluster_role_reasoning_summary",
                summary.summary(),
                roleReasoningSummaryRetrievalKey(summary.summaryKey()),
                summary.score() + roleReasoningSummaryCitationBias(companion, summary),
                summary.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleReasoningSummaryFamilyComponents(
        CompanionEntity companion,
        List<RoleReasoningSummaryFamily> families
    ) {
        if (companion == null || families == null || families.isEmpty()) {
            return List.of();
        }
        return families.stream()
            .filter(summary -> summary != null)
            .sorted(java.util.Comparator
                .comparingDouble(RoleReasoningSummaryFamily::score)
                .reversed()
                .thenComparing(RoleReasoningSummaryFamily::familyId))
            .limit(4)
            .map(summary -> new RetrievalComponent(
                "cluster_role_reasoning_summary_family",
                summary.summary(),
                roleReasoningSummaryFamilyRetrievalKey(summary.familyKey()),
                summary.score(),
                summary.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleReasoningSummaryFamilyGroupComponents(
        CompanionEntity companion,
        List<RoleReasoningSummaryFamilyGroupSummary> groups
    ) {
        if (companion == null || groups == null || groups.isEmpty()) {
            return List.of();
        }
        return groups.stream()
            .filter(group -> group != null)
            .sorted(java.util.Comparator
                .comparingDouble((RoleReasoningSummaryFamilyGroupSummary group) -> group.score() + roleReasoningSummaryFamilyGroupCompetitionBias(companion, group))
                .reversed()
                .thenComparing(RoleReasoningSummaryFamilyGroupSummary::groupId))
            .limit(4)
            .map(group -> new RetrievalComponent(
                "cluster_role_reasoning_summary_family_group",
                group.summary(),
                roleReasoningSummaryFamilyGroupRetrievalKey(group.groupKey()),
                group.score() + roleReasoningSummaryFamilyGroupCompetitionBias(companion, group),
                group.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleReasoningSummaryFamilyGroupCompetitionComponents(
        CompanionEntity companion,
        List<RoleReasoningSummaryFamilyGroupCompetitionSummary> competitions
    ) {
        if (companion == null || competitions == null || competitions.isEmpty()) {
            return List.of();
        }
        return competitions.stream()
            .filter(competition -> competition != null)
            .sorted(java.util.Comparator
                .comparingDouble(RoleReasoningSummaryFamilyGroupCompetitionSummary::score)
                .reversed()
                .thenComparing(RoleReasoningSummaryFamilyGroupCompetitionSummary::competitionId))
            .limit(4)
            .map(competition -> new RetrievalComponent(
                "cluster_role_reasoning_summary_family_group_competition",
                competition.summary(),
                roleReasoningSummaryFamilyGroupCompetitionRetrievalKey(competition.competitionKey()),
                competition.score(),
                competition.metadata()
            ))
            .toList();
    }

    private List<RetrievalComponent> buildRoleReasoningSummaryFamilyTrendComponents(
        CompanionEntity companion,
        List<RoleReasoningSummaryFamilyTrendSummary> trends
    ) {
        if (companion == null || trends == null || trends.isEmpty()) {
            return List.of();
        }
        return trends.stream()
            .filter(trend -> trend != null)
            .sorted(java.util.Comparator
                .comparingDouble(RoleReasoningSummaryFamilyTrendSummary::score)
                .reversed()
                .thenComparing(RoleReasoningSummaryFamilyTrendSummary::trendId))
            .limit(4)
            .map(trend -> new RetrievalComponent(
                "cluster_role_reasoning_summary_family_trend",
                trend.summary(),
                roleReasoningSummaryFamilyTrendRetrievalKey(trend.trendKey()),
                trend.score(),
                trend.metadata()
            ))
            .toList();
    }

    private double roleReasoningSummaryCitationBias(
        CompanionEntity companion,
        RoleReasoningSummary summary
    ) {
        if (companion == null || summary == null) {
            return 0.0D;
        }
        return companion.getMemorySystem().getStrategyValue(
            roleReasoningSummaryCitationWeightKey(summary.summaryKey())
        );
    }

    private double roleHistoryFamilyCitationBias(
        CompanionEntity companion,
        RoleHistoryFamilySummary family
    ) {
        if (companion == null || family == null) {
            return 0.0D;
        }
        String familyKey = evidenceMotifRoleHistoryFamilyWeightKey(family.role(), family.familyMotifKey());
        if (familyKey.isBlank()) {
            return 0.0D;
        }
        double baseBias = companion.getMemorySystem().getStrategyValue(roleHistoryFamilyCitationWeightKey(familyKey));
        double actionBias = family.actionHint().isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(roleHistoryFamilyCitationActionWeightKey(familyKey, family.actionHint()));
        double targetBias = family.actionHint().isBlank() || family.targetHint().isBlank() || "general".equals(family.targetHint())
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                roleHistoryFamilyCitationActionTargetWeightKey(familyKey, family.actionHint(), family.targetHint())
            );
        return (baseBias * 1.00D)
            + (actionBias * 1.16D)
            + (targetBias * 1.28D);
    }

    private double roleHistoryFamilyGroupCompetitionBias(
        CompanionEntity companion,
        RoleHistoryFamilyGroupSummary group
    ) {
        if (companion == null || group == null) {
            return 0.0D;
        }
        String competitionKey = roleHistoryFamilyGroupCompetitionKey(
            group.role(),
            group.actionHint(),
            sharedSituationStem(group.contextBucket()),
            group.tendency()
        );
        if (competitionKey.isBlank()) {
            return 0.0D;
        }
        return companion.getMemorySystem().getStrategyValue(competitionKey) * 0.28D
            + companion.getMemorySystem().getStrategyValue(
                roleHistoryFamilyGroupTrendKey(group.role(), group.actionHint(), group.tendency())
            ) * 0.18D
            + companion.getMemorySystem().getStrategyValue(
                roleReasoningSummaryKey(group.role(), group.tendency())
            ) * 0.14D;
    }

    private double roleReasoningSummaryFamilyGroupCompetitionBias(
        CompanionEntity companion,
        RoleReasoningSummaryFamilyGroupSummary group
    ) {
        if (companion == null || group == null) {
            return 0.0D;
        }
        String competitionKey = roleReasoningSummaryFamilyGroupCompetitionKey(
            group.role(),
            sharedActionStem(group.actionGroup()),
            group.tendency()
        );
        if (competitionKey.isBlank()) {
            return 0.0D;
        }
        return companion.getMemorySystem().getStrategyValue(competitionKey) * 0.26D
            + companion.getMemorySystem().getStrategyValue(
                roleReasoningSummaryFamilyTrendKey(group.role(), group.tendency())
            ) * 0.18D
            + companion.getMemorySystem().getStrategyValue(
                roleReasoningSummaryKey(group.role(), group.tendency())
            ) * 0.12D;
    }

    private void addEvidenceMotif(
        java.util.Map<String, EvidenceMotifSummary> motifs,
        CompanionEntity companion,
        PersistentMotifClusterSummary cluster,
        String kind,
        String detail
    ) {
        if (motifs == null || companion == null || cluster == null || kind == null || kind.isBlank() || detail == null || detail.isBlank()) {
            return;
        }
        String tendency = cluster.success() ? "reuse" : "avoid";
        String key = evidenceMotifKey(cluster.actionHint(), cluster.targetHint(), cluster.contextBucket(), kind, tendency);
        double kindBias = companion.getMemorySystem().getStrategyValue(evidenceKindWeightKey(kind));
        double actionBias = companion.getMemorySystem().getStrategyValue(evidenceKindActionWeightKey(kind, cluster.actionHint()));
        double motifBias = companion.getMemorySystem().getStrategyValue(evidenceMotifWeightKey(key));
        double roleBias = Math.max(
            Math.abs(companion.getMemorySystem().getStrategyValue(evidenceMotifRoleFamilyWeightKey("target", key))),
            Math.max(
                Math.abs(companion.getMemorySystem().getStrategyValue(evidenceMotifRoleFamilyWeightKey("method", key))),
                Math.abs(companion.getMemorySystem().getStrategyValue(evidenceMotifRoleFamilyWeightKey("stop", key)))
            )
        );
        double score = Math.abs(cluster.score()) * 0.35D
            + Math.max(0.0D, cluster.sampleCount() * 0.10D)
            + (kindBias * 0.90D)
            + (actionBias * 0.80D)
            + (motifBias * 1.05D)
            + (roleBias * 0.92D);
        motifs.compute(key, (ignored, existing) ->
            existing == null
                ? EvidenceMotifSummary.from(cluster, kind, tendency, detail, score)
                : existing.merge(detail, score, cluster.sampleCount())
        );
    }

    private JsonObject buildPersistentClusterMetadata(CompanionEntity companion, PersistentMotifClusterSummary cluster) {
        JsonObject metadata = cluster.metadata();
        metadata.addProperty("factor_evidence", persistentClusterFactorEvidenceSummary(companion, cluster));
        metadata.addProperty("episode_bundle", persistentClusterEpisodeBundleSummary(companion, cluster));
        metadata.addProperty("cause_evidence", persistentClusterCauseEvidenceSummary(companion, cluster));
        return metadata;
    }

    private String structuredPersistentClusterContext(CompanionEntity companion, PersistentMotifClusterSummary cluster) {
        if (cluster == null) {
            return "";
        }
        String factorEvidence = persistentClusterFactorEvidenceSummary(companion, cluster);
        String bundle = persistentClusterEpisodeBundleSummary(companion, cluster);
        String causeEvidence = persistentClusterCauseEvidenceSummary(companion, cluster);
        String motif = persistentClusterEvidenceMotifSummary(companion, cluster);
        String base = cluster.structuredContextSummary();
        if (base.endsWith("}")) {
            base = base.substring(0, base.length() - 1);
        }
        return base
            + ", factor_evidence=" + blankToDashStatic(factorEvidence)
            + ", episode_bundle=" + blankToDashStatic(bundle)
            + ", cause_evidence=" + blankToDashStatic(causeEvidence)
            + ", evidence_motif=" + blankToDashStatic(motif)
            + "}";
    }

    private static String firstPersistentClusterToken(List<PersistentMotifClusterSummary> clusters) {
        if (clusters == null || clusters.isEmpty() || clusters.getFirst() == null) {
            return "";
        }
        return clusters.getFirst().clusterId();
    }

    private static String summarizeComponentPriors(List<RetrievalComponent> components) {
        return components.stream()
            .filter(component -> Math.abs(component.priorScore()) >= 0.05D)
            .sorted(java.util.Comparator
                .comparingDouble(RetrievalComponent::priorScore)
                .reversed()
                .thenComparing(RetrievalComponent::key))
            .limit(4)
            .map(component -> component.type() + ":" + normalizeBundlePart(firstSummaryToken(List.of(component.summary())), "memory")
                + "=" + String.format(java.util.Locale.ROOT, "%.2f", component.priorScore()))
            .reduce((left, right) -> left + " | " + right)
            .orElse("-");
    }

    private static String normalizeEvidence(String value) {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static List<String> extractEvidenceTokens(String summary) {
        String normalized = normalizeEvidence(summary);
        if (normalized.isBlank()) {
            return List.of();
        }
        List<String> tokens = new ArrayList<>();
        for (String token : normalized.split("\\s+")) {
            if (token.length() >= 4 && !tokens.contains(token)) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private static double reliedComponentRationaleScore(String summary) {
        String normalized = normalizeEvidence(summary);
        if (normalized.isBlank()) {
            return 1.0D;
        }
        return Math.min(3.0D, Math.max(1.0D, extractEvidenceTokens(normalized).size() * 0.35D));
    }

    private static List<StoredReliedComponent> selectStepLinkedStoredComponents(
        List<String> keys,
        List<String> summaries,
        String actionHint,
        String targetHint,
        String stepArgSignature,
        List<String> boundCitations
    ) {
        if (keys == null || summaries == null || keys.isEmpty() || summaries.isEmpty()) {
            return List.of();
        }
        List<String> citationFilter = boundCitations == null ? List.of() : boundCitations.stream()
            .filter(value -> value != null && !value.isBlank())
            .distinct()
            .toList();
        String evidence = normalizeEvidence((actionHint == null ? "" : actionHint) + " "
            + (targetHint == null ? "" : targetHint) + " "
            + (stepArgSignature == null ? "" : stepArgSignature));
        List<RankedStoredReliedComponent> ranked = new ArrayList<>();
        for (int i = 0; i < Math.min(keys.size(), summaries.size()); i++) {
            String key = keys.get(i);
            String summary = summaries.get(i);
            if (key == null || key.isBlank() || summary == null || summary.isBlank()) {
                continue;
            }
            if (!citationFilter.isEmpty() && !citationFilter.contains(key)) {
                continue;
            }
            double score = stepLinkedStoredComponentScore(summary, evidence, actionHint, targetHint, stepArgSignature);
            ranked.add(new RankedStoredReliedComponent(new StoredReliedComponent(key, summary), score));
        }
        List<StoredReliedComponent> selected = ranked.stream()
            .filter(component -> component.score() > 0.0D)
            .sorted(java.util.Comparator
                .comparingDouble(RankedStoredReliedComponent::score)
                .reversed()
                .thenComparing(component -> component.component().key()))
            .limit(2)
            .map(RankedStoredReliedComponent::component)
            .toList();
        if (!selected.isEmpty()) {
            return selected;
        }
        return ranked.stream().limit(1).map(RankedStoredReliedComponent::component).toList();
    }

    private static List<String> readPlannerStepMemoryCitations(CompanionTask task) {
        if (task == null || !task.params().has("planner_step_memory_citations") || !task.params().get("planner_step_memory_citations").isJsonArray()) {
            return List.of();
        }
        java.util.ArrayList<String> citations = new java.util.ArrayList<>();
        task.params().getAsJsonArray("planner_step_memory_citations").forEach(element -> {
            if (element != null && !element.isJsonNull()) {
                String value = element.getAsString();
                if (value != null && !value.isBlank() && !citations.contains(value)) {
                    citations.add(value);
                }
            }
        });
        return List.copyOf(citations);
    }

    private static List<String> readPlannerStepClusterCitations(CompanionTask task) {
        return readPlannerCitationList(task, "planner_step_cluster_citations");
    }

    private static String readPlannerSelectedClusterCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_selected_cluster_citation");
    }

    private static String readPlannerClusterEvidenceCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_evidence_citation");
    }

    private static String readPlannerClusterEvidenceMotifCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_evidence_motif_citation");
    }

    private static String readPlannerClusterRoleHistoryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_history_citation");
    }

    private static String readPlannerClusterRoleHistoryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_history_family_citation");
    }

    private static String readPlannerClusterRoleHistoryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_history_family_group_citation");
    }

    private static String readPlannerClusterRoleHistoryFamilyGroupCompetitionCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_history_family_group_competition_citation");
    }

    private static String readPlannerClusterRoleHistoryFamilyGroupTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_history_family_group_trend_citation");
    }

    private static String readPlannerClusterRoleReasoningSummaryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_reasoning_summary_citation");
    }

    private static String readPlannerClusterRoleReasoningSummaryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_reasoning_summary_family_citation");
    }

    private static String readPlannerClusterRoleReasoningSummaryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_reasoning_summary_family_group_citation");
    }

    private static String readPlannerClusterRoleReasoningSummaryFamilyTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_cluster_role_reasoning_summary_family_trend_citation");
    }

    private static List<String> readPlannerTargetMemoryCitations(CompanionTask task) {
        return readPlannerCitationList(task, "planner_step_target_memory_citations");
    }

    private static List<String> readPlannerTargetClusterCitations(CompanionTask task) {
        return readPlannerCitationList(task, "planner_step_target_cluster_citations");
    }

    private static String readPlannerSelectedTargetClusterCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_selected_target_cluster_citation");
    }

    private static String readPlannerTargetClusterEvidenceCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_evidence_citation");
    }

    private static String readPlannerTargetClusterEvidenceMotifCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_evidence_motif_citation");
    }

    private static String readPlannerTargetClusterRoleHistoryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_history_citation");
    }

    private static String readPlannerTargetClusterRoleHistoryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_history_family_citation");
    }

    private static String readPlannerTargetClusterRoleHistoryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_history_family_group_citation");
    }

    private static String readPlannerTargetClusterRoleHistoryFamilyGroupCompetitionCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_history_family_group_competition_citation");
    }

    private static String readPlannerTargetClusterRoleHistoryFamilyGroupTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_history_family_group_trend_citation");
    }

    private static String readPlannerTargetClusterRoleReasoningSummaryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_reasoning_summary_citation");
    }

    private static String readPlannerTargetClusterRoleReasoningSummaryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_reasoning_summary_family_citation");
    }

    private static String readPlannerTargetClusterRoleReasoningSummaryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_reasoning_summary_family_group_citation");
    }

    private static String readPlannerTargetClusterRoleReasoningSummaryFamilyTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_target_cluster_role_reasoning_summary_family_trend_citation");
    }

    private static List<String> readPlannerMethodMemoryCitations(CompanionTask task) {
        return readPlannerCitationList(task, "planner_step_method_memory_citations");
    }

    private static List<String> readPlannerMethodClusterCitations(CompanionTask task) {
        return readPlannerCitationList(task, "planner_step_method_cluster_citations");
    }

    private static String readPlannerSelectedMethodClusterCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_selected_method_cluster_citation");
    }

    private static String readPlannerMethodClusterEvidenceCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_evidence_citation");
    }

    private static String readPlannerMethodClusterEvidenceMotifCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_evidence_motif_citation");
    }

    private static String readPlannerMethodClusterRoleHistoryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_history_citation");
    }

    private static String readPlannerMethodClusterRoleHistoryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_history_family_citation");
    }

    private static String readPlannerMethodClusterRoleHistoryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_history_family_group_citation");
    }

    private static String readPlannerMethodClusterRoleHistoryFamilyGroupCompetitionCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_history_family_group_competition_citation");
    }

    private static String readPlannerMethodClusterRoleHistoryFamilyGroupTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_history_family_group_trend_citation");
    }

    private static String readPlannerMethodClusterRoleReasoningSummaryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_reasoning_summary_citation");
    }

    private static String readPlannerMethodClusterRoleReasoningSummaryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_reasoning_summary_family_citation");
    }

    private static String readPlannerMethodClusterRoleReasoningSummaryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_reasoning_summary_family_group_citation");
    }

    private static String readPlannerMethodClusterRoleReasoningSummaryFamilyTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_method_cluster_role_reasoning_summary_family_trend_citation");
    }

    private static List<String> readPlannerStopMemoryCitations(CompanionTask task) {
        return readPlannerCitationList(task, "planner_step_stop_memory_citations");
    }

    private static List<String> readPlannerStopClusterCitations(CompanionTask task) {
        return readPlannerCitationList(task, "planner_step_stop_cluster_citations");
    }

    private static String readPlannerSelectedStopClusterCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_selected_stop_cluster_citation");
    }

    private static String readPlannerStopClusterEvidenceCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_evidence_citation");
    }

    private static String readPlannerStopClusterEvidenceMotifCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_evidence_motif_citation");
    }

    private static String readPlannerStopClusterRoleHistoryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_history_citation");
    }

    private static String readPlannerStopClusterRoleHistoryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_history_family_citation");
    }

    private static String readPlannerStopClusterRoleHistoryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_history_family_group_citation");
    }

    private static String readPlannerStopClusterRoleHistoryFamilyGroupCompetitionCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_history_family_group_competition_citation");
    }

    private static String readPlannerStopClusterRoleHistoryFamilyGroupTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_history_family_group_trend_citation");
    }

    private static String readPlannerStopClusterRoleReasoningSummaryCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_reasoning_summary_citation");
    }

    private static String readPlannerStopClusterRoleReasoningSummaryFamilyCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_reasoning_summary_family_citation");
    }

    private static String readPlannerStopClusterRoleReasoningSummaryFamilyGroupCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_reasoning_summary_family_group_citation");
    }

    private static String readPlannerStopClusterRoleReasoningSummaryFamilyTrendCitation(CompanionTask task) {
        return readPlannerRoleRationale(task, "planner_step_stop_cluster_role_reasoning_summary_family_trend_citation");
    }

    private static List<String> readPlannerCitationList(CompanionTask task, String key) {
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

    private static double stepLinkedStoredComponentScore(
        String storedSummary,
        String normalizedEvidence,
        String actionHint,
        String targetHint,
        String stepArgSignature
    ) {
        String summaryType = summaryTypeForStoredComponent(storedSummary);
        String summaryValue = summaryValueForStoredComponent(storedSummary);
        String normalizedSummary = normalizeEvidence(summaryValue + " " + summaryType);
        if (normalizedSummary.isBlank()) {
            return 0.0D;
        }
        double score = 0.0D;
        for (String token : extractEvidenceTokens(summaryValue + " " + summaryType)) {
            if (normalizedEvidence.contains(token)) {
                score += switch (summaryType) {
                    case "semantic" -> 1.00D;
                    case "demo" -> 1.10D;
                    case "relevant" -> 0.95D;
                    case "recent" -> 0.75D;
                    default -> 0.60D;
                };
            }
        }
        String normalizedTarget = targetHint == null ? "" : targetHint.toLowerCase(java.util.Locale.ROOT);
        if (!normalizedTarget.isBlank() && normalizedSummary.contains(normalizedTarget)) {
            score += 1.00D;
        }
        String normalizedStepSignature = normalizeEvidence(stepArgSignature);
        if (!normalizedStepSignature.isBlank() && normalizedSummary.contains(firstSummaryToken(List.of(summaryValue)).toLowerCase(java.util.Locale.ROOT))) {
            score += 0.35D;
        }
        if (actionHint != null && !actionHint.isBlank()) {
            score += switch (actionHint) {
                case "gather" -> containsAny(normalizedSummary, "gather", "resource", "harvest", "wood", "stone") ? 0.55D : 0.0D;
                case "inventory" -> containsAny(normalizedSummary, "inventory", "deliver", "owner", "container", "store", "retrieve") ? 0.55D : 0.0D;
                case "explore" -> containsAny(normalizedSummary, "explore", "lead", "poi", "village", "cave") ? 0.50D : 0.0D;
                case "farm" -> containsAny(normalizedSummary, "farm", "crop", "plant", "harvest") ? 0.50D : 0.0D;
                case "combat" -> containsAny(normalizedSummary, "combat", "hostile", "threat") ? 0.50D : 0.0D;
                default -> normalizedSummary.contains(actionHint) ? 0.30D : 0.0D;
            };
        }
        return score;
    }

    private static String normalizeBundlePart(String value, String fallback) {
        String normalized = value == null || value.isBlank() ? fallback : value.toLowerCase(java.util.Locale.ROOT);
        normalized = normalized.replaceAll("[^a-z0-9]+", "_");
        normalized = normalized.replaceAll("_+", "_").replaceAll("^_|_$", "");
        if (normalized.isBlank()) {
            normalized = fallback;
        }
        if (normalized.length() > 18) {
            normalized = normalized.substring(0, 18);
        }
        return normalized;
    }

    private void recordStorageSemanticPreference(
        CompanionEntity companion,
        CompanionTask task,
        boolean success,
        InventoryDeltaAnalyzer.InventoryDelta inventoryDelta,
        String destinationDeltaSummary
    ) {
        String destination = switch (task.actionId()) {
            case "DELIVER_ITEMS_TO_PLAYER" -> "owner";
            case "STORE_ITEMS_IN_CONTAINER" -> "container";
            default -> "";
        };
        if (destination.isBlank()) {
            return;
        }
        DestinationDeltaSnapshot snapshot = DestinationDeltaSnapshot.parse(destinationDeltaSummary);
        if (snapshot == null) {
            return;
        }
        String resourceClass = classifyStorageResourceClass(task, inventoryDelta);
        if (resourceClass.isBlank()) {
            return;
        }
        int signal = success ? Math.max(1, Math.max(snapshot.targetDelta(), snapshot.gain()) / 4) : -1;
        companion.getPlayerPreferenceModel().recordStorageExperience(destination, resourceClass, signal);
    }

    private String classifyStorageResourceClass(CompanionTask task, InventoryDeltaAnalyzer.InventoryDelta inventoryDelta) {
        String target = readPrimaryTarget(task);
        String itemHint = switch (task.actionId()) {
            case "DELIVER_ITEMS_TO_PLAYER", "STORE_ITEMS_IN_CONTAINER", "DROP_ITEMS" -> inventoryDelta.largestLossItem();
            case "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER" -> inventoryDelta.largestGainItem();
            default -> "";
        };
        return classifyResourceClass(!target.isBlank() ? target : itemHint);
    }

    private String classifyResourceClass(String targetOrItem) {
        String normalized = targetOrItem == null ? "" : targetOrItem.toLowerCase(java.util.Locale.ROOT);
        if (normalized.isBlank()) {
            return "";
        }
        if (normalized.contains("diamond")
            || normalized.contains("emerald")
            || normalized.contains("netherite")
            || normalized.contains("iron_ingot")
            || normalized.contains("gold_ingot")
            || normalized.contains("shield")
            || normalized.contains("pickaxe")
            || normalized.contains("sword")) {
            return "rare";
        }
        if (normalized.equals("wood")
            || normalized.equals("stone")
            || normalized.equals("dirt")
            || normalized.equals("sand")
            || normalized.contains("log")
            || normalized.contains("wood")
            || normalized.contains("stem")
            || normalized.contains("hyphae")
            || normalized.contains("stone")
            || normalized.contains("cobblestone")
            || normalized.contains("deepslate")
            || normalized.contains("dirt")
            || normalized.contains("sand")
            || normalized.contains("gravel")
            || normalized.contains("planks")) {
            return "bulk";
        }
        return "standard";
    }

    private double taskStrategyDelta(CompanionEntity companion, CompanionTask task, boolean success, String outcomeKind, String detail, InventoryDeltaAnalyzer.InventoryDelta inventoryDelta, String destinationDeltaSummary) {
        double dangerPenalty = Math.min(0.75D, companion.getBehaviorSettings().getLastDangerScore() * 0.12D);
        double base = success ? 0.85D : -1.00D;
        double familyBias = switch (task.actionId()) {
            case "GATHER_RESOURCE", "HARVEST_RIPE_CROPS", "PLANT_CROPS" -> success ? 0.35D : -0.25D;
            case "EXPLORE_AREA", "LEAD_WAY" -> success ? 0.20D : -0.20D;
            case "COMBAT_SUPPORT" -> success ? 0.15D : -0.35D;
            case "DELIVER_ITEMS_TO_PLAYER", "STORE_ITEMS_IN_CONTAINER", "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER" -> success ? 0.10D : -0.15D;
            default -> 0.0D;
        };
        double inventoryBias = inventoryStrategyDelta(task, success, inventoryDelta);
        double destinationBias = destinationStrategyDelta(task.actionId(), outcomeKind, success, detail)
            + destinationInventoryDeltaBias(task.actionId(), success, destinationDeltaSummary);
        return base + familyBias + inventoryBias + destinationBias - (success ? dangerPenalty : dangerPenalty * 0.5D);
    }

    private double inventoryStrategyDelta(CompanionTask task, boolean success, InventoryDeltaAnalyzer.InventoryDelta inventoryDelta) {
        int net = inventoryDelta.netChange();
        return switch (task.actionId()) {
            case "GATHER_RESOURCE", "HARVEST_RIPE_CROPS" -> {
                if (success && inventoryDelta.targetDelta() > 0) {
                    yield Math.min(0.90D, inventoryDelta.targetDelta() * 0.08D + Math.max(0, net) * 0.02D);
                }
                if (success && net > 0) {
                    yield Math.min(0.45D, net * 0.04D);
                }
                if (!success && inventoryDelta.totalLoss() > 0) {
                    yield -Math.min(0.70D, inventoryDelta.totalLoss() * 0.06D);
                }
                yield success ? -0.20D : 0.0D;
            }
            case "PLANT_CROPS", "PREPARE_FARMLAND" -> {
                if (success && inventoryDelta.targetDelta() >= -2 && inventoryDelta.totalLoss() <= 2) {
                    yield 0.15D;
                }
                if (!success && inventoryDelta.totalLoss() > 0) {
                    yield -Math.min(0.40D, inventoryDelta.totalLoss() * 0.05D);
                }
                yield 0.0D;
            }
            case "DELIVER_ITEMS_TO_PLAYER", "STORE_ITEMS_IN_CONTAINER", "DROP_ITEMS" -> {
                if (success && inventoryDelta.totalLoss() > 0) {
                    yield Math.min(0.70D, inventoryDelta.totalLoss() * 0.05D);
                }
                if (!success && inventoryDelta.totalLoss() > 0) {
                    yield -Math.min(0.50D, inventoryDelta.totalLoss() * 0.04D);
                }
                yield success ? -0.15D : 0.0D;
            }
            case "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER" -> {
                if (success && inventoryDelta.totalGain() > 0) {
                    yield Math.min(0.70D, inventoryDelta.totalGain() * 0.05D);
                }
                if (!success && inventoryDelta.totalLoss() > 0) {
                    yield -Math.min(0.40D, inventoryDelta.totalLoss() * 0.04D);
                }
                yield success ? -0.15D : 0.0D;
            }
            case "CRAFT_RECIPE", "SMELT_ITEMS" -> {
                if (success && inventoryDelta.targetDelta() > 0) {
                    yield Math.min(0.60D, inventoryDelta.targetDelta() * 0.07D);
                }
                if (!success && inventoryDelta.totalLoss() > 0) {
                    yield -Math.min(0.40D, inventoryDelta.totalLoss() * 0.04D);
                }
                yield 0.0D;
            }
            default -> {
                if (success && net > 0) {
                    yield Math.min(0.25D, net * 0.02D);
                }
                if (!success && inventoryDelta.totalLoss() > 0) {
                    yield -Math.min(0.25D, inventoryDelta.totalLoss() * 0.02D);
                }
                yield 0.0D;
            }
        };
    }


    private double destinationInventoryDeltaBias(String actionId, boolean success, String destinationDeltaSummary) {
        DestinationDeltaSnapshot snapshot = DestinationDeltaSnapshot.parse(destinationDeltaSummary);
        if (snapshot == null) {
            return 0.0D;
        }
        return switch (actionId == null ? "" : actionId) {
            case "DELIVER_ITEMS_TO_PLAYER" -> success
                ? Math.min(0.90D, Math.max(0, snapshot.targetDelta()) * 0.08D + Math.max(0, snapshot.net()) * 0.03D)
                : -Math.min(0.45D, Math.max(0, -snapshot.net()) * 0.03D);
            case "STORE_ITEMS_IN_CONTAINER" -> success
                ? Math.min(0.95D, Math.max(0, snapshot.targetDelta()) * 0.08D + Math.max(0, snapshot.net()) * 0.03D)
                : -Math.min(0.55D, Math.max(0, -snapshot.net()) * 0.03D);
            case "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER" -> success
                ? Math.min(0.40D, Math.max(0, -snapshot.targetDelta()) * 0.05D + Math.max(0, -snapshot.net()) * 0.02D)
                : -Math.min(0.35D, Math.max(0, snapshot.net()) * 0.02D);
            default -> 0.0D;
        };
    }

    static double actionClusterFactorSignalForTest(
        String factor,
        String actionId,
        String targetHint,
        boolean success,
        String inventoryDeltaSummary,
        String destinationDeltaSummary,
        String feedbackSummary,
        double dangerScore
    ) {
        return summarizeActionClusterConsequenceFactors(
            actionId,
            targetHint,
            success,
            inventoryDeltaSummary,
            destinationDeltaSummary,
            feedbackSummary,
            dangerScore
        ).valueFor(factor);
    }

    private static ActionClusterConsequenceFactors summarizeActionClusterConsequenceFactors(
        String actionId,
        String targetHint,
        boolean success,
        String inventoryDeltaSummary,
        String destinationDeltaSummary,
        String feedbackSummary,
        double dangerScore
    ) {
        RuntimeInventoryDeltaSnapshot inventory = RuntimeInventoryDeltaSnapshot.parse(inventoryDeltaSummary);
        double resource = resourceConsequenceSignal(actionId, success, inventory);
        double destination = destinationInventoryDeltaBiasStatic(actionId, success, destinationDeltaSummary);
        double feedback = feedbackConsequenceSignal(feedbackSummary, success);
        double risk = riskConsequenceSignal(dangerScore, success);
        if (!targetHint.isBlank() && "GATHER_RESOURCE".equalsIgnoreCase(actionId) && inventory != null && inventory.target() > 0 && success) {
            resource += Math.min(0.12D, inventory.target() * 0.01D);
        }
        return new ActionClusterConsequenceFactors(
            clampFactor(resource),
            clampFactor(destination),
            clampFactor(feedback),
            clampFactor(risk)
        );
    }

    private static double resourceConsequenceSignal(String actionId, boolean success, RuntimeInventoryDeltaSnapshot inventory) {
        if (inventory == null) {
            return 0.0D;
        }
        return switch (actionId == null ? "" : actionId) {
            case "GATHER_RESOURCE", "HARVEST_RIPE_CROPS", "CRAFT_RECIPE", "SMELT_ITEMS", "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER" -> {
                if (success && (inventory.target() > 0 || inventory.gain() > 0)) {
                    yield Math.min(0.75D, (Math.max(0, inventory.target()) * 0.08D) + (Math.max(0, inventory.gain()) * 0.02D));
                }
                if (!success && inventory.loss() > 0) {
                    yield -Math.min(0.70D, inventory.loss() * 0.05D);
                }
                yield success ? -0.12D : 0.0D;
            }
            case "DELIVER_ITEMS_TO_PLAYER", "STORE_ITEMS_IN_CONTAINER", "DROP_ITEMS" -> {
                if (success && (inventory.loss() > 0 || inventory.target() < 0)) {
                    yield Math.min(0.32D, (Math.max(inventory.loss(), -inventory.target())) * 0.03D);
                }
                if (!success && inventory.loss() > 0) {
                    yield -Math.min(0.40D, inventory.loss() * 0.03D);
                }
                yield 0.0D;
            }
            case "PLANT_CROPS", "PREPARE_FARMLAND" -> success ? 0.10D : (inventory.loss() > 0 ? -0.18D : 0.0D);
            default -> {
                if (success && inventory.net() > 0) {
                    yield Math.min(0.25D, inventory.net() * 0.02D);
                }
                if (!success && inventory.loss() > 0) {
                    yield -Math.min(0.25D, inventory.loss() * 0.02D);
                }
                yield 0.0D;
            }
        };
    }

    private static double destinationInventoryDeltaBiasStatic(String actionId, boolean success, String destinationDeltaSummary) {
        DestinationDeltaSnapshot snapshot = DestinationDeltaSnapshot.parse(destinationDeltaSummary);
        if (snapshot == null) {
            return 0.0D;
        }
        return switch (actionId == null ? "" : actionId) {
            case "DELIVER_ITEMS_TO_PLAYER" -> success
                ? Math.min(0.90D, Math.max(0, snapshot.targetDelta()) * 0.08D + Math.max(0, snapshot.net()) * 0.03D)
                : -Math.min(0.45D, Math.max(0, -snapshot.net()) * 0.03D);
            case "STORE_ITEMS_IN_CONTAINER" -> success
                ? Math.min(0.95D, Math.max(0, snapshot.targetDelta()) * 0.08D + Math.max(0, snapshot.net()) * 0.03D)
                : -Math.min(0.55D, Math.max(0, -snapshot.net()) * 0.03D);
            case "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER" -> success
                ? Math.min(0.40D, Math.max(0, -snapshot.targetDelta()) * 0.05D + Math.max(0, -snapshot.net()) * 0.02D)
                : -Math.min(0.35D, Math.max(0, snapshot.net()) * 0.02D);
            default -> 0.0D;
        };
    }

    private static double feedbackConsequenceSignal(String feedbackSummary, boolean success) {
        String normalized = feedbackSummary == null ? "" : feedbackSummary.toLowerCase(java.util.Locale.ROOT);
        if (normalized.isBlank() || "none".equals(normalized)) {
            return 0.0D;
        }
        if (normalized.startsWith("accepted")) {
            return success ? 0.48D : 0.18D;
        }
        if (normalized.startsWith("resisted")) {
            return success ? -0.18D : -0.52D;
        }
        if (normalized.startsWith("mixed")) {
            return success ? 0.08D : -0.08D;
        }
        return success ? 0.05D : -0.05D;
    }

    private static double riskConsequenceSignal(double dangerScore, boolean success) {
        double normalizedDanger = Math.max(0.0D, Math.min(1.0D, dangerScore));
        return success
            ? (0.20D - normalizedDanger * 0.24D)
            : -(0.12D + normalizedDanger * 0.30D);
    }

    private static double clampFactor(double value) {
        return Math.max(-1.0D, Math.min(1.0D, value));
    }

    private double episodeStrategyDelta(CompanionEntity companion, LearningEpisodeOutcome outcome) {
        double dangerPenalty = Math.min(1.0D, companion.getBehaviorSettings().getLastDangerScore() * 0.10D);
        double structureBias = (outcome.successCount() - outcome.failureCount()) * 0.15D;
        double outcomeBias = outcome.success() ? 1.10D : -1.20D;
        double destinationBias = destinationStrategyDelta(outcome.lastActionId(), outcome.lastOutcomeKind(), outcome.success(), outcome.lastDetail());
        return outcomeBias + structureBias + destinationBias - dangerPenalty;
    }

    private double destinationStrategyDelta(String actionId, String outcomeKind, boolean success, String detail) {
        String normalizedOutcome = outcomeKind == null ? "" : outcomeKind.toLowerCase(java.util.Locale.ROOT);
        String normalizedDetail = detail == null ? "" : detail.toLowerCase(java.util.Locale.ROOT);
        return switch (actionId == null ? "" : actionId) {
            case "DELIVER_ITEMS_TO_PLAYER" -> success
                ? (normalizedOutcome.contains("owner_delivery_completed") ? 0.85D : 0.45D)
                : (normalizedOutcome.contains("no_matching") ? -0.55D : -0.35D);
            case "STORE_ITEMS_IN_CONTAINER" -> success
                ? (normalizedOutcome.contains("container_storage_completed") ? 0.90D : 0.45D)
                : (normalizedOutcome.contains("container_not_found") || normalizedOutcome.contains("state_invalid") ? -0.65D : -0.45D);
            case "RETRIEVE_ITEMS_FROM_CONTAINER" -> success
                ? (normalizedOutcome.contains("container_retrieval_completed") ? 0.55D : 0.30D)
                : (normalizedOutcome.contains("container_not_found") ? -0.45D : -0.30D);
            case "TAKE_ITEMS_FROM_PLAYER" -> success
                ? (normalizedOutcome.contains("owner_transfer_received") ? 0.50D : 0.30D)
                : -0.30D;
            case "BUILD_STRUCTURE" -> success
                ? ((normalizedOutcome.contains("structure_verified") || normalizedDetail.contains("verified placements")) ? 0.80D : 0.35D)
                : ((normalizedOutcome.contains("placement_unverified") || normalizedDetail.contains("did not verify")) ? -0.75D : -0.35D);
            case "DIG_TERRAIN" -> success
                ? (normalizedDetail.contains("verified progress") ? 0.75D : 0.30D)
                : ((normalizedDetail.contains("verify") || normalizedOutcome.contains("unverified")) ? -0.65D : -0.30D);
            case "TOGGLE_BLOCK", "RING_BELL", "PLAY_JUKEBOX" -> success
                ? ((normalizedOutcome.contains("verified") || normalizedDetail.contains("toggled nearby")) ? 0.45D : 0.20D)
                : ((normalizedOutcome.contains("unverified") || normalizedDetail.contains("did not verify")) ? -0.45D : -0.20D);
            default -> 0.0D;
        };
    }

    private String destinationLabel(String actionId, String outcomeKind, boolean success, String detail) {
        String normalizedOutcome = outcomeKind == null ? "" : outcomeKind.toLowerCase(java.util.Locale.ROOT);
        String normalizedDetail = detail == null ? "" : detail.toLowerCase(java.util.Locale.ROOT);
        return switch (actionId == null ? "" : actionId) {
            case "DELIVER_ITEMS_TO_PLAYER" -> success ? "owner_secured" : "owner_transfer_blocked";
            case "STORE_ITEMS_IN_CONTAINER" -> success ? "container_secured" : "container_blocked";
            case "RETRIEVE_ITEMS_FROM_CONTAINER" -> success ? "container_recovered" : "container_retrieval_blocked";
            case "TAKE_ITEMS_FROM_PLAYER" -> success ? "owner_supplied" : "owner_supply_blocked";
            case "BUILD_STRUCTURE" -> success && (normalizedOutcome.contains("structure_verified") || normalizedDetail.contains("verified placements"))
                ? "world_change_verified" : success ? "world_change_partial" : "world_change_unverified";
            case "DIG_TERRAIN" -> success && normalizedDetail.contains("verified progress")
                ? "terrain_cleared_verified" : success ? "terrain_cleared_partial" : "terrain_clear_blocked";
            case "TOGGLE_BLOCK", "RING_BELL", "PLAY_JUKEBOX" -> success && (normalizedOutcome.contains("verified") || normalizedDetail.contains("toggled nearby"))
                ? "utility_verified" : success ? "utility_partial" : "utility_blocked";
            default -> success ? "progress" : "blocked";
        };
    }


    private record DestinationDeltaSnapshot(int net, int gain, int loss, int targetDelta) {
        private static DestinationDeltaSnapshot parse(String summary) {
            if (summary == null || summary.isBlank()) {
                return null;
            }
            int marker = summary.indexOf(':');
            String normalized = marker >= 0 ? summary.substring(marker + 1).trim() : summary.trim();
            try {
                return new DestinationDeltaSnapshot(
                    parseMetric(normalized, "net="),
                    parseMetric(normalized, "gain="),
                    parseMetric(normalized, "loss="),
                    parseMetric(normalized, "target=")
                );
            } catch (NumberFormatException ignored) {
                return null;
            }
        }

        private static int parseMetric(String summary, String key) {
            int start = summary.indexOf(key);
            if (start < 0) {
                return 0;
            }
            start += key.length();
            int end = start;
            while (end < summary.length()) {
                char c = summary.charAt(end);
                if (!(Character.isDigit(c) || c == '-')) {
                    break;
                }
                end++;
            }
            return Integer.parseInt(summary.substring(start, end));
        }
    }

    static List<String> rankRelevantSummariesForTest(List<String> summaries, String actionHint, String targetHint, String inventoryHint, double dangerScore, int limit) {
        return rankRelevantSummaries(summaries, new PlanningFocus(actionHint, targetHint, inventoryHint, "field", dangerScore, 1, ""), limit);
    }

    private static List<String> rankRelevantSummaries(List<String> summaries, PlanningFocus focus, int limit) {
        return summaries.stream()
            .filter(summary -> summary != null && !summary.isBlank())
            .map(summary -> new RankedSummary(summary, relevanceScore(summary, focus)))
            .filter(summary -> summary.score() > 0.0D)
            .sorted(java.util.Comparator
                .comparingDouble(RankedSummary::score)
                .reversed()
                .thenComparing(RankedSummary::summary))
            .limit(Math.max(1, limit))
            .map(RankedSummary::summary)
            .toList();
    }

    private PlanningFocus derivePlanningFocus(CompanionEntity companion) {
        String actionHint = primaryActionHint(companion);
        String targetHint = primaryTargetHint(companion);
        String inventoryHint = inferInventoryHint(companion.getBehaviorSettings().getLastInventorySummary(), targetHint);
        String supportHint = supportHintForPerception(companion.getPerceptionSnapshot());
        String actionIdHint = primaryActionIdHint(companion, actionHint);
        return new PlanningFocus(
            actionHint,
            targetHint,
            inventoryHint,
            supportHint,
            companion.getBehaviorSettings().getLastDangerScore(),
            1,
            buildPlannerStepArgSignature(actionIdHint, targetHint)
        );
    }

    private String primaryActionHint(CompanionEntity companion) {
        if (!companion.getBehaviorSettings().getRequestedInventoryAction().isBlank()) {
            return "inventory";
        }
        if (!companion.getBehaviorSettings().getRequestedResource().isBlank()) {
            return "gather";
        }
        if (!companion.getBehaviorSettings().getRequestedExplorationTarget().isBlank()) {
            return "explore";
        }
        if (!companion.getBehaviorSettings().getRequestedFarmingAction().isBlank()) {
            return "farm";
        }
        if (!companion.getBehaviorSettings().getRequestedCombatTarget().isBlank() || companion.getBehaviorSettings().getLastDangerScore() >= 0.6D) {
            return "combat";
        }
        String lastDecision = companion.getBehaviorSettings().getLastAutonomousDecision();
        if (lastDecision.contains("gather")) {
            return "gather";
        }
        if (lastDecision.contains("explore")) {
            return "explore";
        }
        if (lastDecision.contains("farm")) {
            return "farm";
        }
        if (lastDecision.contains("inventory")) {
            return "inventory";
        }
        return inferInventoryHint(companion.getBehaviorSettings().getLastInventorySummary(), "").isBlank() ? "" : "inventory";
    }

    private String primaryTargetHint(CompanionEntity companion) {
        if (!companion.getBehaviorSettings().getRequestedInventoryTarget().isBlank()) {
            return companion.getBehaviorSettings().getRequestedInventoryTarget();
        }
        if (!companion.getBehaviorSettings().getRequestedResource().isBlank()) {
            return companion.getBehaviorSettings().getRequestedResource();
        }
        if (!companion.getBehaviorSettings().getRequestedExplorationTarget().isBlank()) {
            return companion.getBehaviorSettings().getRequestedExplorationTarget();
        }
        if (!companion.getBehaviorSettings().getRequestedFarmingTarget().isBlank()) {
            return companion.getBehaviorSettings().getRequestedFarmingTarget();
        }
        if (!companion.getBehaviorSettings().getRequestedCraftTarget().isBlank()) {
            return companion.getBehaviorSettings().getRequestedCraftTarget();
        }
        if (!companion.getBehaviorSettings().getRequestedCombatTarget().isBlank()) {
            return companion.getBehaviorSettings().getRequestedCombatTarget();
        }
        return companion.getPlayerPreferenceModel().preferredGatherTarget()
            .or(() -> companion.getPlayerPreferenceModel().preferredExplorationTarget())
            .or(() -> companion.getPlayerPreferenceModel().preferredFarmingTarget())
            .orElse("");
    }

    static double relevanceScoreForTest(String summary, String actionHint, String targetHint, String inventoryHint, double dangerScore) {
        return relevanceScore(summary, new PlanningFocus(actionHint, targetHint, inventoryHint, "field", dangerScore, 1, ""));
    }

    private static double relevanceScore(String summary, PlanningFocus focus) {
        String normalized = summary == null ? "" : summary.toLowerCase(java.util.Locale.ROOT);
        double score = 0.0D;
        if (normalized.startsWith("persistent cluster: ")) {
            String action = extractSummaryField(summary, "action").toLowerCase(java.util.Locale.ROOT);
            String target = extractSummaryField(summary, "target").toLowerCase(java.util.Locale.ROOT);
            String inventory = extractSummaryField(summary, "inventory").toLowerCase(java.util.Locale.ROOT);
            String support = extractSummaryField(summary, "support").toLowerCase(java.util.Locale.ROOT);
            String danger = extractSummaryField(summary, "danger").toLowerCase(java.util.Locale.ROOT);
            String result = extractSummaryField(summary, "result").toLowerCase(java.util.Locale.ROOT);
            if (!focus.actionHint().isBlank() && focus.actionHint().equals(action)) {
                score += 4.8D;
            }
            if (!focus.targetHint().isBlank() && (focus.targetHint().equals(target) || "general".equals(target))) {
                score += 4.2D;
            }
            if (!focus.inventoryHint().isBlank() && focus.inventoryHint().equals(inventory)) {
                score += 2.4D;
            }
            if (!focus.supportHint().isBlank() && focus.supportHint().equals(support)) {
                score += 2.0D;
            }
            if (focus.dangerScore() >= 0.6D && "danger".equals(danger)) {
                score += 1.6D;
            } else if (focus.dangerScore() < 0.6D && "stable".equals(danger)) {
                score += 1.2D;
            }
            score += "success".equals(result) ? 0.8D : 0.3D;
        }
        if (!focus.actionHint().isBlank()) {
            score += switch (focus.actionHint()) {
                case "gather" -> containsAny(normalized, "gather", "resource", "harvest") ? 4.0D : 0.0D;
                case "explore" -> containsAny(normalized, "explore", "scouted", "lead", "poi") ? 4.0D : 0.0D;
                case "farm" -> containsAny(normalized, "farm", "crop", "plant", "harvest") ? 4.0D : 0.0D;
                case "inventory" -> containsAny(normalized, "inventory", "deliver", "container", "owner", "store", "retrieve") ? 4.0D : 0.0D;
                case "combat" -> containsAny(normalized, "combat", "hostile", "threat", "danger") ? 4.0D : 0.0D;
                default -> normalized.contains(focus.actionHint()) ? 2.0D : 0.0D;
            };
        }
        if (!focus.targetHint().isBlank() && normalized.contains(focus.targetHint().toLowerCase(java.util.Locale.ROOT))) {
            score += 3.5D;
        }
        if (!focus.inventoryHint().isBlank() && normalized.contains(focus.inventoryHint().toLowerCase(java.util.Locale.ROOT))) {
            score += 2.0D;
        }
        if (!focus.supportHint().isBlank() && normalized.contains(focus.supportHint().toLowerCase(java.util.Locale.ROOT).replace('_', ' '))) {
            score += 1.5D;
        }
        if (focus.dangerScore() >= 0.6D && containsAny(normalized, "danger", "threat", "combat", "hostile")) {
            score += 1.5D;
        }
        if (normalized.startsWith("episode: ") || normalized.startsWith("evaluation: ") || normalized.startsWith("reflection: ")) {
            score += 0.5D;
        }
        return score;
    }

    private static double clusterFeatureScore(String summary, PlanningFocus focus) {
        if (summary == null || !summary.startsWith("Persistent cluster: ")) {
            return 0.0D;
        }
        String action = extractSummaryField(summary, "action").toLowerCase(java.util.Locale.ROOT);
        String target = extractSummaryField(summary, "target").toLowerCase(java.util.Locale.ROOT);
        String inventory = extractSummaryField(summary, "inventory").toLowerCase(java.util.Locale.ROOT);
        String support = extractSummaryField(summary, "support").toLowerCase(java.util.Locale.ROOT);
        String danger = extractSummaryField(summary, "danger").toLowerCase(java.util.Locale.ROOT);
        String result = extractSummaryField(summary, "result").toLowerCase(java.util.Locale.ROOT);
        double score = 0.0D;
        if (!focus.actionHint().isBlank() && focus.actionHint().equals(action)) {
            score += 2.8D;
        }
        if (!focus.targetHint().isBlank() && (focus.targetHint().equals(target) || "general".equals(target))) {
            score += 2.4D;
        }
        if (!focus.inventoryHint().isBlank() && focus.inventoryHint().equals(inventory)) {
            score += 1.6D;
        }
        if (!focus.supportHint().isBlank() && focus.supportHint().equals(support)) {
            score += 1.5D;
        }
        if (focus.dangerScore() >= 0.6D && "danger".equals(danger)) {
            score += 1.3D;
        } else if (focus.dangerScore() < 0.6D && "stable".equals(danger)) {
            score += 1.0D;
        }
        if ("success".equals(result)) {
            score += 0.6D;
        }
        return score;
    }

    private static double clusterFeatureScore(PersistentMotifClusterSummary cluster, PlanningFocus focus) {
        if (cluster == null) {
            return 0.0D;
        }
        ParsedSituationContext parsed = parseSituationContext(cluster.contextBucket());
        double score = 0.0D;
        if (!focus.actionHint().isBlank() && focus.actionHint().equals(cluster.actionHint())) {
            score += 2.8D;
        }
        if (!focus.targetHint().isBlank() && (focus.targetHint().equals(cluster.targetHint()) || "general".equals(cluster.targetHint()))) {
            score += 2.4D;
        }
        if (!focus.inventoryHint().isBlank() && focus.inventoryHint().equals(parsed.inventory())) {
            score += 1.6D;
        }
        if (!focus.supportHint().isBlank() && focus.supportHint().equals(parsed.support())) {
            score += 1.5D;
        }
        if (focus.dangerScore() >= 0.6D && "danger".equals(parsed.danger())) {
            score += 1.3D;
        } else if (focus.dangerScore() < 0.6D && "stable".equals(parsed.danger())) {
            score += 1.0D;
        }
        if (cluster.success()) {
            score += 0.6D;
        }
        return score;
    }

    private static double clusterRationaleScore(String summary, String normalizedEvidence) {
        if (summary == null || !summary.startsWith("Persistent cluster: ") || normalizedEvidence.isBlank()) {
            return 0.0D;
        }
        double score = 0.0D;
        String action = extractSummaryField(summary, "action").toLowerCase(java.util.Locale.ROOT);
        String target = extractSummaryField(summary, "target").toLowerCase(java.util.Locale.ROOT);
        String inventory = extractSummaryField(summary, "inventory").toLowerCase(java.util.Locale.ROOT);
        String support = extractSummaryField(summary, "support").toLowerCase(java.util.Locale.ROOT);
        String danger = extractSummaryField(summary, "danger").toLowerCase(java.util.Locale.ROOT);
        if (!action.isBlank() && normalizedEvidence.contains(action)) {
            score += 0.90D;
        }
        if (!target.isBlank() && !"general".equals(target) && normalizedEvidence.contains(target)) {
            score += 1.00D;
        }
        if (!inventory.isBlank() && normalizedEvidence.contains(inventory)) {
            score += 0.55D;
        }
        if (!support.isBlank() && normalizedEvidence.contains(support.replace('_', ' '))) {
            score += 0.55D;
        }
        if (!danger.isBlank() && normalizedEvidence.contains(danger)) {
            score += 0.40D;
        }
        return score;
    }

    private static double clusterRationaleScore(RetrievalComponent component, String normalizedEvidence) {
        if (component == null || normalizedEvidence.isBlank()) {
            return 0.0D;
        }
        JsonObject metadata = component.metadata();
        if (metadata == null || metadata.size() == 0) {
            return clusterRationaleScore(component.summary(), normalizedEvidence);
        }
        double score = 0.0D;
        String action = metadata.has("action") ? metadata.get("action").getAsString().toLowerCase(java.util.Locale.ROOT) : "";
        String target = metadata.has("target") ? metadata.get("target").getAsString().toLowerCase(java.util.Locale.ROOT) : "";
        String inventory = metadata.has("inventory") ? metadata.get("inventory").getAsString().toLowerCase(java.util.Locale.ROOT) : "";
        String support = metadata.has("support") ? metadata.get("support").getAsString().toLowerCase(java.util.Locale.ROOT) : "";
        String danger = metadata.has("danger") ? metadata.get("danger").getAsString().toLowerCase(java.util.Locale.ROOT) : "";
        if (!action.isBlank() && normalizedEvidence.contains(action)) {
            score += 0.90D;
        }
        if (!target.isBlank() && !"general".equals(target) && normalizedEvidence.contains(target)) {
            score += 1.00D;
        }
        if (!inventory.isBlank() && normalizedEvidence.contains(inventory)) {
            score += 0.55D;
        }
        if (!support.isBlank() && normalizedEvidence.contains(support.replace('_', ' '))) {
            score += 0.55D;
        }
        if (!danger.isBlank() && normalizedEvidence.contains(danger)) {
            score += 0.40D;
        }
        return score;
    }

    static String inferInventoryHintForTest(String inventorySummary, String targetHint) {
        return inferInventoryHint(inventorySummary, targetHint);
    }

    private String primaryActionIdHint(CompanionEntity companion, String actionHint) {
        String requestedInventoryAction = companion.getBehaviorSettings().getRequestedInventoryAction().toLowerCase(java.util.Locale.ROOT);
        if (!requestedInventoryAction.isBlank()) {
            if (containsAny(requestedInventoryAction, "deliver", "give", "handoff")) {
                return "DELIVER_ITEMS_TO_PLAYER";
            }
            if (containsAny(requestedInventoryAction, "take", "receive")) {
                return "TAKE_ITEMS_FROM_PLAYER";
            }
            if (containsAny(requestedInventoryAction, "retrieve", "fetch")) {
                return "RETRIEVE_ITEMS_FROM_CONTAINER";
            }
            if (containsAny(requestedInventoryAction, "store", "stash")) {
                return "STORE_ITEMS_IN_CONTAINER";
            }
            if (containsAny(requestedInventoryAction, "equip")) {
                return "EQUIP_ITEM";
            }
            if (containsAny(requestedInventoryAction, "drop")) {
                return "DROP_ITEMS";
            }
            if (containsAny(requestedInventoryAction, "sort")) {
                return "SORT_INVENTORY";
            }
        }
        String requestedFarmingAction = companion.getBehaviorSettings().getRequestedFarmingAction().toLowerCase(java.util.Locale.ROOT);
        if (!requestedFarmingAction.isBlank()) {
            if (containsAny(requestedFarmingAction, "prepare", "till")) {
                return "PREPARE_FARMLAND";
            }
            if (containsAny(requestedFarmingAction, "plant")) {
                return "PLANT_CROPS";
            }
            if (containsAny(requestedFarmingAction, "harvest")) {
                return "HARVEST_RIPE_CROPS";
            }
        }
        String requestedCraftAction = companion.getBehaviorSettings().getRequestedCraftAction().toLowerCase(java.util.Locale.ROOT);
        if (!requestedCraftAction.isBlank()) {
            return containsAny(requestedCraftAction, "smelt", "cook") ? "SMELT_ITEMS" : "CRAFT_RECIPE";
        }
        String requestedAnimalAction = companion.getBehaviorSettings().getRequestedAnimalAction().toLowerCase(java.util.Locale.ROOT);
        if (!requestedAnimalAction.isBlank()) {
            if (containsAny(requestedAnimalAction, "feed")) {
                return "FEED_ANIMALS";
            }
            if (containsAny(requestedAnimalAction, "breed")) {
                return "BREED_ANIMALS";
            }
            if (containsAny(requestedAnimalAction, "shear")) {
                return "SHEAR_SHEEP";
            }
            if (containsAny(requestedAnimalAction, "milk")) {
                return "MILK_COW";
            }
        }
        return switch (actionHint) {
            case "gather" -> "GATHER_RESOURCE";
            case "inventory" -> "DELIVER_ITEMS_TO_PLAYER";
            case "explore" -> "EXPLORE_AREA";
            case "farm" -> "PLANT_CROPS";
            case "combat" -> "COMBAT_SUPPORT";
            case "build" -> "BUILD_STRUCTURE";
            case "craft" -> "CRAFT_RECIPE";
            case "animal" -> "FEED_ANIMALS";
            default -> "";
        };
    }

    private static String inferInventoryHint(String inventorySummary, String targetHint) {
        String normalizedInventory = inventorySummary == null ? "" : inventorySummary.toLowerCase(java.util.Locale.ROOT);
        String normalizedTarget = targetHint == null ? "" : targetHint.toLowerCase(java.util.Locale.ROOT);
        if (containsAny(normalizedTarget, "diamond", "emerald", "netherite", "pickaxe", "sword", "shield")
            || containsAny(normalizedInventory, "diamond", "emerald", "netherite", "pickaxe", "sword", "shield")) {
            return "rare";
        }
        if (containsAny(normalizedTarget, "wood", "log", "stone", "cobblestone", "dirt", "sand", "gravel", "planks")
            || containsAny(normalizedInventory, "wood", "log", "stone", "cobblestone", "dirt", "sand", "gravel", "planks")) {
            return "bulk";
        }
        return "";
    }

    private static String buildPlannerStepArgSignature(String actionId, String targetHint) {
        JsonObject params = new JsonObject();
        if (targetHint != null && !targetHint.isBlank()) {
            switch (actionId == null ? "" : actionId) {
                case "GATHER_RESOURCE" -> params.addProperty("resource_type", targetHint);
                case "PLANT_CROPS", "HARVEST_RIPE_CROPS", "PREPARE_FARMLAND" -> params.addProperty("crop_type", targetHint);
                case "EXPLORE_AREA", "LEAD_WAY" -> params.addProperty("search_target", targetHint);
                case "DELIVER_ITEMS_TO_PLAYER", "TAKE_ITEMS_FROM_PLAYER", "RETRIEVE_ITEMS_FROM_CONTAINER", "STORE_ITEMS_IN_CONTAINER", "EQUIP_ITEM", "DROP_ITEMS", "SORT_INVENTORY", "CRAFT_RECIPE", "SMELT_ITEMS", "COMBAT_SUPPORT", "BUILD_STRUCTURE", "DIG_TERRAIN", "FEED_ANIMALS", "BREED_ANIMALS", "SHEAR_SHEEP", "MILK_COW" ->
                    params.addProperty("target", targetHint);
                default -> params.addProperty("target", targetHint);
            }
        }
        List<String> entries = new ArrayList<>();
        for (String key : List.of("target", "resource_type", "crop_type", "search_target", "item_target", "container_type", "equipment_slot")) {
            if (params.has(key) && !params.get(key).isJsonNull()) {
                entries.add(key + "=" + params.get(key).getAsString());
            }
        }
        String signature = (actionId == null ? "chat" : actionId.toLowerCase(java.util.Locale.ROOT))
            + (entries.isEmpty() ? "" : ":" + String.join("|", entries));
        return signature.length() > 80 ? signature.substring(0, 80) : signature;
    }

    private static String targetHintForTask(CompanionTask task) {
        return normalizeTargetHint(readPrimaryTargetStatic(task));
    }

    private static int plannerStepIndex(CompanionTask task) {
        if (task == null || !task.params().has("planner_step_index")) {
            return 1;
        }
        try {
            return Math.max(1, task.params().get("planner_step_index").getAsInt());
        } catch (RuntimeException ignored) {
            return 1;
        }
    }

    private static String plannerStepArgSignature(CompanionTask task) {
        if (task == null) {
            return "";
        }
        JsonObject params = task.params();
        if (params.has("planner_step_arg_signature")) {
            try {
                return normalizeStepArgSignature(params.get("planner_step_arg_signature").getAsString());
            } catch (RuntimeException ignored) {
                return "";
            }
        }
        return buildPlannerStepArgSignature(task.actionId(), readPrimaryTargetStatic(task));
    }

    private static String readPrimaryTargetStatic(CompanionTask task) {
        if (task == null) {
            return "";
        }
        JsonObject params = task.params();
        if (params.has("resource_type")) {
            return params.get("resource_type").getAsString();
        }
        if (params.has("crop_type")) {
            return params.get("crop_type").getAsString();
        }
        if (params.has("search_target")) {
            return params.get("search_target").getAsString();
        }
        if (params.has("target")) {
            return params.get("target").getAsString();
        }
        return "";
    }

    private static String normalizeTargetHint(String target) {
        return normalizeBundlePart(target, "").replaceAll("^none$", "");
    }

    private static String normalizeStepArgSignature(String value) {
        return value == null ? "" : value.trim();
    }

    private static List<String> selectedOrFallbackCitations(String selectedCitation, List<String> fallback) {
        if (selectedCitation != null && !selectedCitation.isBlank()) {
            return List.of(selectedCitation);
        }
        return fallback == null ? List.of() : fallback;
    }

    private static String clusterIdFromCitation(String clusterCitation) {
        if (clusterCitation == null || clusterCitation.isBlank()) {
            return "";
        }
        String normalized = normalizeBundlePart(clusterCitation, "");
        String prefix = "retrieval_component_cluster_";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        return normalized;
    }

    private static String motifKeyFromCitation(String motifCitation) {
        if (motifCitation == null || motifCitation.isBlank()) {
            return "";
        }
        String normalized = normalizeBundlePart(motifCitation, "");
        String prefix = "retrieval_component_cluster_evidence_motif_ref_";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        return normalized.startsWith("cluster_evidence_motif_")
            ? normalized.substring("cluster_evidence_motif_".length())
            : normalized;
    }

    private static RoleEvidenceMotifDescriptor parseRoleEvidenceMotifDescriptor(String motifKey) {
        String normalized = normalizeBundlePart(motifKey, "");
        if (normalized.isBlank()) {
            return null;
        }
        String[] parts = normalized.split("\\|", -1);
        if (parts.length != 5) {
            return null;
        }
        return new RoleEvidenceMotifDescriptor(
            normalizeBundlePart(parts[0], "idle"),
            normalizeBundlePart(parts[1], "general"),
            normalizeBundlePart(parts[2], "neutral_field_stable"),
            normalizeBundlePart(parts[3], "generic"),
            normalizeBundlePart(parts[4], "reuse")
        );
    }

    private static String roleHistoryClusterKeyFromCitation(String citation) {
        if (citation == null || citation.isBlank()) {
            return "";
        }
        String normalized = normalizeBundlePart(citation, "");
        String prefix = "retrieval_component_cluster_evidence_role_history_ref_";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        return normalized.startsWith("role_history_cluster_role_") ? normalized : "";
    }

    private static String roleHistoryFamilyKeyFromClusterKey(String clusterKey) {
        String normalized = normalizeBundlePart(clusterKey, "");
        String prefix = "role_history_cluster_role_";
        if (!normalized.startsWith(prefix)) {
            return "";
        }
        String remainder = normalized.substring(prefix.length());
        int actionIndex = remainder.indexOf("_action_");
        int targetIndex = remainder.indexOf("_target_");
        int contextIndex = remainder.indexOf("_context_");
        int kindIndex = remainder.indexOf("_kind_");
        int tendencyIndex = remainder.indexOf("_tendency_");
        if (actionIndex < 0 || targetIndex < 0 || contextIndex < 0 || kindIndex < 0 || tendencyIndex < 0
            || actionIndex >= targetIndex || targetIndex >= contextIndex || contextIndex >= kindIndex || kindIndex >= tendencyIndex) {
            return "";
        }
        String role = remainder.substring(0, actionIndex);
        String action = remainder.substring(actionIndex + "_action_".length(), targetIndex);
        String target = remainder.substring(targetIndex + "_target_".length(), contextIndex);
        String context = remainder.substring(contextIndex + "_context_".length(), kindIndex);
        String tendency = remainder.substring(tendencyIndex + "_tendency_".length());
        return "role_history_family_role_" + normalizeBundlePart(role, "general")
            + "_action_" + normalizeBundlePart(action, "idle")
            + "_target_" + normalizeBundlePart(target, "general")
            + "_context_" + normalizeBundlePart(context, "neutral_field_stable")
            + "_tendency_" + normalizeBundlePart(tendency, "reuse");
    }

    private static String roleHistoryFamilyKeyFromCitation(String citation) {
        if (citation == null || citation.isBlank()) {
            return "";
        }
        String normalized = normalizeBundlePart(citation, "");
        String prefix = "retrieval_component_cluster_evidence_role_history_family_ref_";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        return normalized.startsWith("role_history_family_role_") ? normalized : "";
    }

    private static String roleHistoryFamilyGroupKeyFromFamilyKey(String familyKey) {
        ParsedRoleHistoryFamilyKey parsed = parseRoleHistoryFamilyKey(familyKey);
        if (parsed == null) {
            return "";
        }
        return roleHistoryFamilyGroupKey(parsed.role(), parsed.actionHint(), parsed.contextBucket(), parsed.tendency());
    }

    private static String roleHistoryFamilyGroupCompetitionKeyFromGroupKey(String groupKey) {
        RoleHistoryFamilyGroupSummary summary = RoleHistoryFamilyGroupSummary.from(groupKey, StrategyValueStats.empty());
        if (summary == null) {
            return "";
        }
        return roleHistoryFamilyGroupCompetitionKey(
            summary.role(),
            summary.actionHint(),
            sharedSituationStem(summary.contextBucket()),
            summary.tendency()
        );
    }

    private static String roleHistoryFamilyGroupKeyFromCitation(String citation) {
        if (citation == null || citation.isBlank()) {
            return "";
        }
        String normalized = normalizeBundlePart(citation, "");
        String prefix = "retrieval_component_cluster_evidence_role_history_family_group_ref_";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        return normalized.startsWith("role_history_family_group_role_") ? normalized : "";
    }

    private static String roleHistoryFamilyGroupCompetitionKeyFromCitation(String citation) {
        if (citation == null || citation.isBlank()) {
            return "";
        }
        String normalized = normalizeBundlePart(citation, "");
        String prefix = "retrieval_component_cluster_evidence_role_history_family_group_competition_ref_";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        return normalized.startsWith("role_history_family_group_competition_role_") ? normalized : "";
    }

    private static String roleHistoryFamilyGroupTrendKeyFromCompetitionKey(String competitionKey) {
        RoleHistoryFamilyGroupCompetitionSummary summary = RoleHistoryFamilyGroupCompetitionSummary.from(competitionKey, StrategyValueStats.empty());
        if (summary == null) {
            return "";
        }
        return roleHistoryFamilyGroupTrendKey(summary.role(), summary.actionHint(), summary.tendency());
    }

    private static String roleHistoryFamilyGroupTrendKeyFromCitation(String citation) {
        if (citation == null || citation.isBlank()) {
            return "";
        }
        String normalized = normalizeBundlePart(citation, "");
        String prefix = "retrieval_component_cluster_evidence_role_history_family_group_trend_ref_";
        if (normalized.startsWith(prefix)) {
            return normalized.substring(prefix.length());
        }
        return normalized.startsWith("role_history_family_group_trend_role_") ? normalized : "";
    }

    private static String roleReasoningSummaryKeyFromTrendKey(String trendKey) {
        RoleHistoryFamilyGroupTrendSummary summary = RoleHistoryFamilyGroupTrendSummary.from(trendKey, StrategyValueStats.empty());
        if (summary == null) {
            return "";
        }
        return roleReasoningSummaryKey(summary.role(), summary.tendency());
    }

    private static String roleReasoningSummaryKeyFromCitation(String summaryCitation) {
        String normalized = normalizeBundlePart(summaryCitation, "");
        String retrievalPrefix = "retrieval_component_cluster_role_reasoning_summary_ref_";
        if (normalized.startsWith(retrievalPrefix)) {
            return normalized.substring(retrievalPrefix.length());
        }
        if (normalized.startsWith("role_reasoning_summary_role_")) {
            return normalized;
        }
        return "";
    }

    private static String roleReasoningSummaryFamilyKeyFromCitation(String familyCitation) {
        String normalized = normalizeBundlePart(familyCitation, "");
        String retrievalPrefix = "retrieval_component_cluster_role_reasoning_summary_family_ref_";
        if (normalized.startsWith(retrievalPrefix)) {
            return normalized.substring(retrievalPrefix.length());
        }
        if (normalized.startsWith("role_reasoning_summary_family_role_")) {
            return normalized;
        }
        return "";
    }

    private static String roleReasoningSummaryFamilyGroupKeyFromCitation(String familyGroupCitation) {
        String normalized = normalizeBundlePart(familyGroupCitation, "");
        String retrievalPrefix = "retrieval_component_cluster_role_reasoning_summary_family_group_ref_";
        if (normalized.startsWith(retrievalPrefix)) {
            return normalized.substring(retrievalPrefix.length());
        }
        if (normalized.startsWith("role_reasoning_summary_family_group_role_")) {
            return normalized;
        }
        return "";
    }

    private static String roleReasoningSummaryFamilyTrendKeyFromCitation(String familyTrendCitation) {
        String normalized = normalizeBundlePart(familyTrendCitation, "");
        String retrievalPrefix = "retrieval_component_cluster_role_reasoning_summary_family_trend_ref_";
        if (normalized.startsWith(retrievalPrefix)) {
            return normalized.substring(retrievalPrefix.length());
        }
        if (normalized.startsWith("role_reasoning_summary_family_trend_role_")) {
            return normalized;
        }
        return "";
    }

    private static ParsedRoleHistoryFamilyKey parseRoleHistoryFamilyKey(String familyKey) {
        String normalized = normalizeBundlePart(familyKey, "");
        String prefix = "role_history_family_role_";
        if (!normalized.startsWith(prefix)) {
            return null;
        }
        String remainder = normalized.substring(prefix.length());
        int actionIndex = remainder.indexOf("_action_");
        int targetIndex = remainder.indexOf("_target_");
        int contextIndex = remainder.indexOf("_context_");
        int tendencyIndex = remainder.indexOf("_tendency_");
        if (actionIndex < 0 || targetIndex < 0 || contextIndex < 0 || tendencyIndex < 0
            || actionIndex >= targetIndex || targetIndex >= contextIndex || contextIndex >= tendencyIndex) {
            return null;
        }
        return new ParsedRoleHistoryFamilyKey(
            normalizeBundlePart(remainder.substring(0, actionIndex), "general"),
            normalizeBundlePart(remainder.substring(actionIndex + "_action_".length(), targetIndex), "idle"),
            normalizeBundlePart(remainder.substring(targetIndex + "_target_".length(), contextIndex), "general"),
            normalizeBundlePart(remainder.substring(contextIndex + "_context_".length(), tendencyIndex), "neutral_field_stable"),
            normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse")
        );
    }

    private static ParsedActionClusterBinding parseActionClusterBinding(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String step = extractSummaryField(value, "step");
        String action = extractSummaryField(value, "action");
        String cluster = extractSummaryField(value, "cluster");
        String clusterEvidence = extractSummaryField(value, "cluster_evidence");
        String clusterEvidenceMotif = extractSummaryField(value, "cluster_evidence_motif");
        String clusterRoleHistory = extractSummaryField(value, "cluster_role_history");
        String clusterRoleHistoryFamily = extractSummaryField(value, "cluster_role_history_family");
        String clusterRoleHistoryFamilyGroup = extractSummaryField(value, "cluster_role_history_family_group");
        String clusterRoleHistoryFamilyGroupCompetition = extractSummaryField(value, "cluster_role_history_family_group_competition");
        String clusterRoleHistoryFamilyGroupTrend = extractSummaryField(value, "cluster_role_history_family_group_trend");
        String clusterRoleReasoningSummary = extractSummaryField(value, "cluster_role_reasoning_summary");
        String clusterRoleReasoningSummaryFamily = extractSummaryField(value, "cluster_role_reasoning_summary_family");
        String clusterRoleReasoningSummaryFamilyGroup = extractSummaryField(value, "cluster_role_reasoning_summary_family_group");
        String clusterRoleReasoningSummaryFamilyTrend = extractSummaryField(value, "cluster_role_reasoning_summary_family_trend");
        String targetCluster = extractSummaryField(value, "target_cluster");
        String targetClusterEvidence = extractSummaryField(value, "target_cluster_evidence");
        String targetClusterEvidenceMotif = extractSummaryField(value, "target_cluster_evidence_motif");
        String targetClusterRoleHistory = extractSummaryField(value, "target_cluster_role_history");
        String targetClusterRoleHistoryFamily = extractSummaryField(value, "target_cluster_role_history_family");
        String targetClusterRoleHistoryFamilyGroup = extractSummaryField(value, "target_cluster_role_history_family_group");
        String targetClusterRoleHistoryFamilyGroupCompetition = extractSummaryField(value, "target_cluster_role_history_family_group_competition");
        String targetClusterRoleHistoryFamilyGroupTrend = extractSummaryField(value, "target_cluster_role_history_family_group_trend");
        String targetClusterRoleReasoningSummary = extractSummaryField(value, "target_cluster_role_reasoning_summary");
        String targetClusterRoleReasoningSummaryFamily = extractSummaryField(value, "target_cluster_role_reasoning_summary_family");
        String targetClusterRoleReasoningSummaryFamilyGroup = extractSummaryField(value, "target_cluster_role_reasoning_summary_family_group");
        String targetClusterRoleReasoningSummaryFamilyTrend = extractSummaryField(value, "target_cluster_role_reasoning_summary_family_trend");
        String methodCluster = extractSummaryField(value, "method_cluster");
        String methodClusterEvidence = extractSummaryField(value, "method_cluster_evidence");
        String methodClusterEvidenceMotif = extractSummaryField(value, "method_cluster_evidence_motif");
        String methodClusterRoleHistory = extractSummaryField(value, "method_cluster_role_history");
        String methodClusterRoleHistoryFamily = extractSummaryField(value, "method_cluster_role_history_family");
        String methodClusterRoleHistoryFamilyGroup = extractSummaryField(value, "method_cluster_role_history_family_group");
        String methodClusterRoleHistoryFamilyGroupCompetition = extractSummaryField(value, "method_cluster_role_history_family_group_competition");
        String methodClusterRoleHistoryFamilyGroupTrend = extractSummaryField(value, "method_cluster_role_history_family_group_trend");
        String methodClusterRoleReasoningSummary = extractSummaryField(value, "method_cluster_role_reasoning_summary");
        String methodClusterRoleReasoningSummaryFamily = extractSummaryField(value, "method_cluster_role_reasoning_summary_family");
        String methodClusterRoleReasoningSummaryFamilyGroup = extractSummaryField(value, "method_cluster_role_reasoning_summary_family_group");
        String methodClusterRoleReasoningSummaryFamilyTrend = extractSummaryField(value, "method_cluster_role_reasoning_summary_family_trend");
        String stopCluster = extractSummaryField(value, "stop_cluster");
        String stopClusterEvidence = extractSummaryField(value, "stop_cluster_evidence");
        String stopClusterEvidenceMotif = extractSummaryField(value, "stop_cluster_evidence_motif");
        String stopClusterRoleHistory = extractSummaryField(value, "stop_cluster_role_history");
        String stopClusterRoleHistoryFamily = extractSummaryField(value, "stop_cluster_role_history_family");
        String stopClusterRoleHistoryFamilyGroup = extractSummaryField(value, "stop_cluster_role_history_family_group");
        String stopClusterRoleHistoryFamilyGroupCompetition = extractSummaryField(value, "stop_cluster_role_history_family_group_competition");
        String stopClusterRoleHistoryFamilyGroupTrend = extractSummaryField(value, "stop_cluster_role_history_family_group_trend");
        String stopClusterRoleReasoningSummary = extractSummaryField(value, "stop_cluster_role_reasoning_summary");
        String stopClusterRoleReasoningSummaryFamily = extractSummaryField(value, "stop_cluster_role_reasoning_summary_family");
        String stopClusterRoleReasoningSummaryFamilyGroup = extractSummaryField(value, "stop_cluster_role_reasoning_summary_family_group");
        String stopClusterRoleReasoningSummaryFamilyTrend = extractSummaryField(value, "stop_cluster_role_reasoning_summary_family_trend");
        if (action.isBlank() && cluster.isBlank() && clusterEvidence.isBlank() && clusterEvidenceMotif.isBlank()
            && clusterRoleHistory.isBlank() && clusterRoleHistoryFamily.isBlank() && clusterRoleHistoryFamilyGroup.isBlank() && clusterRoleHistoryFamilyGroupCompetition.isBlank() && clusterRoleHistoryFamilyGroupTrend.isBlank() && clusterRoleReasoningSummary.isBlank() && clusterRoleReasoningSummaryFamily.isBlank() && clusterRoleReasoningSummaryFamilyGroup.isBlank() && clusterRoleReasoningSummaryFamilyTrend.isBlank()
            && targetCluster.isBlank() && targetClusterEvidence.isBlank() && targetClusterEvidenceMotif.isBlank() && targetClusterRoleHistory.isBlank() && targetClusterRoleHistoryFamily.isBlank() && targetClusterRoleHistoryFamilyGroup.isBlank() && targetClusterRoleHistoryFamilyGroupCompetition.isBlank() && targetClusterRoleHistoryFamilyGroupTrend.isBlank() && targetClusterRoleReasoningSummary.isBlank() && targetClusterRoleReasoningSummaryFamily.isBlank() && targetClusterRoleReasoningSummaryFamilyGroup.isBlank() && targetClusterRoleReasoningSummaryFamilyTrend.isBlank()
            && methodCluster.isBlank() && methodClusterEvidence.isBlank() && methodClusterEvidenceMotif.isBlank() && methodClusterRoleHistory.isBlank() && methodClusterRoleHistoryFamily.isBlank() && methodClusterRoleHistoryFamilyGroup.isBlank() && methodClusterRoleHistoryFamilyGroupCompetition.isBlank() && methodClusterRoleHistoryFamilyGroupTrend.isBlank() && methodClusterRoleReasoningSummary.isBlank() && methodClusterRoleReasoningSummaryFamily.isBlank() && methodClusterRoleReasoningSummaryFamilyGroup.isBlank() && methodClusterRoleReasoningSummaryFamilyTrend.isBlank()
            && stopCluster.isBlank() && stopClusterEvidence.isBlank() && stopClusterEvidenceMotif.isBlank() && stopClusterRoleHistory.isBlank() && stopClusterRoleHistoryFamily.isBlank() && stopClusterRoleHistoryFamilyGroup.isBlank() && stopClusterRoleHistoryFamilyGroupCompetition.isBlank() && stopClusterRoleHistoryFamilyGroupTrend.isBlank() && stopClusterRoleReasoningSummary.isBlank() && stopClusterRoleReasoningSummaryFamily.isBlank() && stopClusterRoleReasoningSummaryFamilyGroup.isBlank() && stopClusterRoleReasoningSummaryFamilyTrend.isBlank()) {
            return null;
        }
        int parsedStep;
        try {
            parsedStep = step.isBlank() ? 1 : Integer.parseInt(step);
        } catch (RuntimeException ignored) {
            parsedStep = 1;
        }
        return new ParsedActionClusterBinding(
            Math.max(1, parsedStep),
            action,
            cluster,
            clusterEvidence,
            clusterEvidenceMotif,
            clusterRoleHistory,
            clusterRoleHistoryFamily,
            clusterRoleHistoryFamilyGroup,
            clusterRoleHistoryFamilyGroupCompetition,
            clusterRoleHistoryFamilyGroupTrend,
            clusterRoleReasoningSummary,
            clusterRoleReasoningSummaryFamily,
            clusterRoleReasoningSummaryFamilyGroup,
            clusterRoleReasoningSummaryFamilyTrend,
            targetCluster,
            targetClusterEvidence,
            targetClusterEvidenceMotif,
            targetClusterRoleHistory,
            targetClusterRoleHistoryFamily,
            targetClusterRoleHistoryFamilyGroup,
            targetClusterRoleHistoryFamilyGroupCompetition,
            targetClusterRoleHistoryFamilyGroupTrend,
            targetClusterRoleReasoningSummary,
            targetClusterRoleReasoningSummaryFamily,
            targetClusterRoleReasoningSummaryFamilyGroup,
            targetClusterRoleReasoningSummaryFamilyTrend,
            methodCluster,
            methodClusterEvidence,
            methodClusterEvidenceMotif,
            methodClusterRoleHistory,
            methodClusterRoleHistoryFamily,
            methodClusterRoleHistoryFamilyGroup,
            methodClusterRoleHistoryFamilyGroupCompetition,
            methodClusterRoleHistoryFamilyGroupTrend,
            methodClusterRoleReasoningSummary,
            methodClusterRoleReasoningSummaryFamily,
            methodClusterRoleReasoningSummaryFamilyGroup,
            methodClusterRoleReasoningSummaryFamilyTrend,
            stopCluster,
            stopClusterEvidence,
            stopClusterEvidenceMotif,
            stopClusterRoleHistory,
            stopClusterRoleHistoryFamily,
            stopClusterRoleHistoryFamilyGroup,
            stopClusterRoleHistoryFamilyGroupCompetition,
            stopClusterRoleHistoryFamilyGroupTrend,
            stopClusterRoleReasoningSummary,
            stopClusterRoleReasoningSummaryFamily,
            stopClusterRoleReasoningSummaryFamilyGroup,
            stopClusterRoleReasoningSummaryFamilyTrend
        );
    }

    private static String summaryTypeForStoredComponent(String storedSummary) {
        if (storedSummary == null || !storedSummary.contains(":")) {
            return "memory";
        }
        return storedSummary.substring(0, storedSummary.indexOf(':'));
    }

    private static String summaryValueForStoredComponent(String storedSummary) {
        if (storedSummary == null || !storedSummary.contains(":")) {
            return storedSummary == null ? "" : storedSummary;
        }
        return storedSummary.substring(storedSummary.indexOf(':') + 1);
    }

    private static String storedClusterId(String storedValue) {
        if (storedValue == null || storedValue.isBlank()) {
            return "";
        }
        if (storedValue.startsWith("Persistent cluster: ")) {
            return extractSummaryField(storedValue, "id");
        }
        if (storedValue.startsWith("id=")) {
            int separator = storedValue.indexOf(',');
            return separator > 0 ? storedValue.substring(3, separator).trim() : storedValue.substring(3).trim();
        }
        return "";
    }

    private double persistentClusterCitationBias(
        CompanionEntity companion,
        PersistentMotifClusterSummary cluster,
        PlanningFocus focus
    ) {
        if (companion == null || cluster == null) {
            return 0.0D;
        }
        String clusterId = cluster.clusterId();
        if (clusterId.isBlank()) {
            return 0.0D;
        }
        double baseBias = companion.getMemorySystem().getStrategyValue(persistentClusterCitationScoreKey(clusterId));
        double actionBias = focus.actionHint().isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(persistentClusterCitationActionScoreKey(clusterId, focus.actionHint()));
        double targetBias = focus.actionHint().isBlank() || focus.targetHint().isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(persistentClusterCitationActionTargetScoreKey(clusterId, focus.actionHint(), focus.targetHint()));
        double adaptiveActionBias = focus.actionHint().isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(persistentClusterActionBindingWeightKey(clusterId, focus.actionHint().toUpperCase(java.util.Locale.ROOT)));
        double adaptiveTargetBias = focus.actionHint().isBlank() || focus.targetHint().isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                persistentClusterActionBindingTargetWeightKey(clusterId, focus.actionHint().toUpperCase(java.util.Locale.ROOT), focus.targetHint())
            );
        double resourceBias = factorizedActionClusterWeight(companion, clusterId, focus.actionHint().toUpperCase(java.util.Locale.ROOT), focus.targetHint(), focus.actionHint(), "resource");
        double destinationBias = factorizedActionClusterWeight(companion, clusterId, focus.actionHint().toUpperCase(java.util.Locale.ROOT), focus.targetHint(), focus.actionHint(), "destination");
        double feedbackBias = factorizedActionClusterWeight(companion, clusterId, focus.actionHint().toUpperCase(java.util.Locale.ROOT), focus.targetHint(), focus.actionHint(), "feedback");
        double riskBias = factorizedActionClusterWeight(companion, clusterId, focus.actionHint().toUpperCase(java.util.Locale.ROOT), focus.targetHint(), focus.actionHint(), "risk");
        double riskWeight = focus.dangerScore() >= 0.6D ? 1.30D : 0.75D;
        return (baseBias * 0.90D)
            + (actionBias * 1.20D)
            + (targetBias * 1.35D)
            + (adaptiveActionBias * 1.10D)
            + (adaptiveTargetBias * 1.25D)
            + (resourceBias * 1.05D)
            + (destinationBias * 1.18D)
            + (feedbackBias * 1.12D)
            + (riskBias * riskWeight);
    }

    private double evidenceCitationBias(
        CompanionEntity companion,
        String evidenceCitation,
        String actionId,
        String actionHint,
        String targetHint
    ) {
        if (companion == null || evidenceCitation == null || evidenceCitation.isBlank()) {
            return 0.0D;
        }
        String evidenceKind = evidenceKindForCitation(evidenceCitation);
        double baseBias = companion.getMemorySystem().getStrategyValue(evidenceCitationWeightKey(evidenceCitation));
        double actionBias = actionId == null || actionId.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(evidenceCitationActionWeightKey(evidenceCitation, actionId));
        double targetBias = actionId == null || actionId.isBlank() || targetHint == null || targetHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(evidenceCitationActionTargetWeightKey(evidenceCitation, actionId, targetHint));
        double kindBias = companion.getMemorySystem().getStrategyValue(evidenceKindWeightKey(evidenceKind));
        double kindActionBias = actionHint == null || actionHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(evidenceKindActionWeightKey(evidenceKind, actionHint));
        return (baseBias * 1.00D)
            + (actionBias * 1.12D)
            + (targetBias * 1.20D)
            + (kindBias * 0.90D)
            + (kindActionBias * 0.82D);
    }

    private String persistentClusterFactorEvidenceSummary(CompanionEntity companion, PersistentMotifClusterSummary cluster) {
        if (companion == null || cluster == null) {
            return "";
        }
        String familyActionId = cluster.actionHint().toUpperCase(java.util.Locale.ROOT);
        String targetHint = "general".equals(cluster.targetHint()) ? "" : cluster.targetHint();
        List<String> entries = new ArrayList<>();
        appendFactorEvidence(entries, "resource", factorizedActionClusterWeight(companion, cluster.clusterId(), familyActionId, targetHint, cluster.actionHint(), "resource"));
        appendFactorEvidence(entries, "destination", factorizedActionClusterWeight(companion, cluster.clusterId(), familyActionId, targetHint, cluster.actionHint(), "destination"));
        appendFactorEvidence(entries, "feedback", factorizedActionClusterWeight(companion, cluster.clusterId(), familyActionId, targetHint, cluster.actionHint(), "feedback"));
        appendFactorEvidence(entries, "risk", factorizedActionClusterWeight(companion, cluster.clusterId(), familyActionId, targetHint, cluster.actionHint(), "risk"));
        return entries.stream().limit(3).reduce((left, right) -> left + " | " + right).orElse("");
    }

    private static void appendFactorEvidence(List<String> entries, String factor, double value) {
        if (entries == null || factor == null || factor.isBlank() || Math.abs(value) < 0.08D) {
            return;
        }
        entries.add(factor + "=" + (value > 0.0D ? "reuse" : "avoid") + ":" + String.format(java.util.Locale.ROOT, "%.2f", value));
        entries.sort((left, right) -> {
            double leftValue = parseFactorEvidenceValue(left);
            double rightValue = parseFactorEvidenceValue(right);
            return Double.compare(Math.abs(rightValue), Math.abs(leftValue));
        });
    }

    private static double parseFactorEvidenceValue(String value) {
        if (value == null || value.isBlank()) {
            return 0.0D;
        }
        int colon = value.lastIndexOf(':');
        if (colon < 0 || colon >= value.length() - 1) {
            return 0.0D;
        }
        try {
            return Double.parseDouble(value.substring(colon + 1));
        } catch (NumberFormatException ignored) {
            return 0.0D;
        }
    }

    private String persistentClusterEpisodeBundleSummary(CompanionEntity companion, PersistentMotifClusterSummary cluster) {
        if (companion == null || cluster == null) {
            return "";
        }
        return summarizeMotifEpisodeBundles(
            companion.getMemorySystem().snapshot(),
            planningFocusForPersistentCluster(cluster),
            cluster.success(),
            1
        );
    }

    private String persistentClusterCauseEvidenceSummary(CompanionEntity companion, PersistentMotifClusterSummary cluster) {
        if (companion == null || cluster == null) {
            return "";
        }
        return summarizeMotifCauseEvidence(
            companion.getMemorySystem().snapshot(),
            planningFocusForPersistentCluster(cluster),
            cluster.success(),
            1
        );
    }

    private String persistentClusterEvidenceMotifSummary(CompanionEntity companion, PersistentMotifClusterSummary cluster) {
        if (companion == null || cluster == null) {
            return "";
        }
        java.util.Map<String, EvidenceMotifSummary> motifs = new java.util.LinkedHashMap<>();
        addEvidenceMotif(motifs, companion, cluster, "factor", persistentClusterFactorEvidenceSummary(companion, cluster));
        addEvidenceMotif(motifs, companion, cluster, "bundle", persistentClusterEpisodeBundleSummary(companion, cluster));
        addEvidenceMotif(motifs, companion, cluster, "cause", persistentClusterCauseEvidenceSummary(companion, cluster));
        return motifs.values().stream()
            .sorted(java.util.Comparator
                .comparingDouble(EvidenceMotifSummary::score)
                .reversed()
                .thenComparing(EvidenceMotifSummary::key))
            .limit(1)
            .map(EvidenceMotifSummary::summary)
            .findFirst()
            .orElse("");
    }

    private static String actionIdForPlanningFocus(PlanningFocus focus) {
        if (focus == null) {
            return "";
        }
        return switch (focus.actionHint()) {
            case "gather" -> "GATHER_RESOURCE";
            case "inventory" -> "STORE_ITEMS_IN_CONTAINER";
            case "explore" -> "EXPLORE_AREA";
            case "combat" -> "COMBAT_SUPPORT";
            case "farm" -> "PLANT_CROPS";
            case "build" -> "BUILD_STRUCTURE";
            case "craft" -> "CRAFT_RECIPE";
            case "animal" -> "FEED_ANIMALS";
            default -> "";
        };
    }

    private static PlanningFocus planningFocusForPersistentCluster(PersistentMotifClusterSummary cluster) {
        ParsedSituationContext context = parseSituationContext(cluster.contextBucket());
        return new PlanningFocus(
            cluster.actionHint(),
            "general".equals(cluster.targetHint()) ? "" : cluster.targetHint(),
            context.inventory(),
            context.support(),
            "danger".equals(context.danger()) ? 1.0D : 0.0D,
            1,
            ""
        );
    }

    private static String actionHintForActionId(String actionId) {
        return switch (actionId == null ? "" : actionId) {
            case "GATHER_RESOURCE", "HARVEST_RIPE_CROPS", "PLANT_CROPS", "PREPARE_FARMLAND" -> "gather";
            case "DELIVER_ITEMS_TO_PLAYER", "TAKE_ITEMS_FROM_PLAYER", "STORE_ITEMS_IN_CONTAINER", "RETRIEVE_ITEMS_FROM_CONTAINER", "EQUIP_ITEM", "DROP_ITEMS", "SORT_INVENTORY" -> "inventory";
            case "EXPLORE_AREA", "LEAD_WAY" -> "explore";
            case "COMBAT_SUPPORT" -> "combat";
            case "BUILD_STRUCTURE", "DIG_TERRAIN" -> "build";
            case "CRAFT_RECIPE", "SMELT_ITEMS" -> "craft";
            case "FEED_ANIMALS", "BREED_ANIMALS", "SHEAR_SHEEP", "MILK_COW" -> "animal";
            default -> "";
        };
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    public List<RetrievalComponent> selectCitedComponents(RetrievalBundle bundle, List<String> citations) {
        if (bundle == null || bundle.components().isEmpty() || citations == null || citations.isEmpty()) {
            return List.of();
        }
        java.util.LinkedHashSet<String> wanted = new java.util.LinkedHashSet<>();
        for (String citation : citations) {
            if (citation != null && !citation.isBlank()) {
                wanted.add(citation.trim());
            }
        }
        return bundle.components().stream()
            .filter(component -> wanted.contains(component.key()))
            .toList();
    }

    public List<RetrievalComponent> selectRationaleLinkedComponents(RetrievalBundle bundle, String rationale, String planSummary, List<String> canonicalActions, String family, String subaction) {
        if (bundle == null || bundle.components().isEmpty()) {
            return List.of();
        }
        String evidence = (rationale == null ? "" : rationale) + " "
            + (planSummary == null ? "" : planSummary) + " "
            + String.join(" ", canonicalActions == null ? List.of() : canonicalActions) + " "
            + (family == null ? "" : family) + " "
            + (subaction == null ? "" : subaction);
        String normalizedEvidence = normalizeEvidence(evidence);
        List<RankedComponent> ranked = bundle.components().stream()
            .map(component -> new RankedComponent(component, rationaleMatchScore(component, normalizedEvidence)))
            .filter(component -> component.score() > 0.0D)
            .sorted(java.util.Comparator
                .comparingDouble(RankedComponent::score)
                .reversed()
                .thenComparing(component -> component.component().key()))
            .limit(3)
            .toList();
        if (!ranked.isEmpty()) {
            return ranked.stream().map(RankedComponent::component).toList();
        }
        return bundle.components().stream().limit(1).toList();
    }

    static double rationaleMatchScoreForTest(String type, String summary, String rationale, String planSummary, List<String> canonicalActions, String family, String subaction) {
        RetrievalComponent component = new RetrievalComponent(type, summary, retrievalComponentScoreKey(type, summary), 0.0D);
        String evidence = (rationale == null ? "" : rationale) + " "
            + (planSummary == null ? "" : planSummary) + " "
            + String.join(" ", canonicalActions == null ? List.of() : canonicalActions) + " "
            + (family == null ? "" : family) + " "
            + (subaction == null ? "" : subaction);
        return rationaleMatchScore(component, normalizeEvidence(evidence));
    }

    private static double rationaleMatchScore(RetrievalComponent component, String normalizedEvidence) {
        if (component == null || component.summary().isBlank() || normalizedEvidence.isBlank()) {
            return 0.0D;
        }
        double score = 0.0D;
        if ("cluster".equals(component.type()) && component.summary().startsWith("Persistent cluster: ")) {
            score += clusterRationaleScore(component, normalizedEvidence);
        }
        List<String> tokens = extractEvidenceTokens(component.summary());
        for (String token : tokens) {
            if (normalizedEvidence.contains(token)) {
                score += switch (component.type()) {
                    case "semantic" -> 1.10D;
                    case "cluster" -> 1.05D;
                    case "relevant" -> 1.00D;
                    case "demo" -> 0.95D;
                    case "recent" -> 0.70D;
                    default -> 0.60D;
                };
            }
        }
        if (!firstSummaryToken(List.of(component.summary())).isBlank()
            && normalizedEvidence.contains(firstSummaryToken(List.of(component.summary())).toLowerCase(java.util.Locale.ROOT))) {
            score += 0.60D;
        }
        if (normalizedEvidence.contains(component.type().toLowerCase(java.util.Locale.ROOT))) {
            score += 0.15D;
        }
        return score;
    }

    private List<String> rankTypedSummariesWithLearnedBias(CompanionEntity companion, List<String> summaries, String type, PlanningFocus focus, int limit) {
        return summaries.stream()
            .filter(summary -> summary != null && !summary.isBlank())
            .map(summary -> new RankedSummary(summary, combinedRelevanceScore(
                summary,
                focus,
                "cluster".equals(type) ? clusterFeatureScore(summary, focus) : 0.0D,
                learnedRetrievalBias(
                    companion,
                    summary,
                    type,
                    focus.actionHint(),
                    focus.targetHint(),
                    focus.inventoryHint(),
                    focus.dangerScore(),
                    focus.stepIndex(),
                    focus.stepArgSignature()
                )
            )))
            .filter(summary -> summary.score() > 0.0D)
            .sorted(java.util.Comparator
                .comparingDouble(RankedSummary::score)
                .reversed()
                .thenComparing(RankedSummary::summary))
            .limit(Math.max(1, limit))
            .map(RankedSummary::summary)
            .toList();
    }

    static String retrievalFeedbackKeyForTest(String summary) {
        return retrievalFeedbackKey(summary);
    }

    private static String retrievalFeedbackKey(String summary) {
        String normalized = summary == null ? "" : summary.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        if (normalized.length() > 48) {
            normalized = normalized.substring(0, 48);
        }
        return "retrieval_" + normalized;
    }

    static double combinedRelevanceScoreForTest(String summary, String actionHint, String targetHint, String inventoryHint, double dangerScore, double learnedBias) {
        return combinedRelevanceScore(summary, new PlanningFocus(actionHint, targetHint, inventoryHint, "field", dangerScore, 1, ""), 0.0D, learnedBias);
    }

    private static double combinedRelevanceScore(String summary, PlanningFocus focus, double typeSpecificScore, double learnedBias) {
        double clampedBias = Math.max(-2.0D, Math.min(2.0D, learnedBias * 1.5D));
        return relevanceScore(summary, focus) + typeSpecificScore + clampedBias;
    }

    private double learnedRetrievalBias(
        CompanionEntity companion,
        String summary,
        String type,
        String actionHint,
        String targetHint,
        String inventoryHint,
        double dangerScore,
        int stepIndex,
        String stepArgSignature
    ) {
        double summaryBias = companion.getMemorySystem().getStrategyValue(retrievalFeedbackKey(summary));
        double componentBias = companion.getMemorySystem().getStrategyValue(retrievalComponentScoreKey(type, summary));
        double actionBias = actionHint == null || actionHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(retrievalComponentActionScoreKey(type, summary, actionHint));
        double targetBias = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(retrievalComponentActionTargetScoreKey(type, summary, actionHint, targetHint));
        double stepBias = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank() || stepArgSignature == null || stepArgSignature.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                retrievalComponentActionTargetStepScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature)
            );
        double targetRoleBias = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank() || stepArgSignature == null || stepArgSignature.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                retrievalComponentActionTargetStepRoleScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, "target")
            );
        double methodRoleBias = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank() || stepArgSignature == null || stepArgSignature.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                retrievalComponentActionTargetStepRoleScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, "method")
            );
        double targetRoleVerificationBias = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank() || stepArgSignature == null || stepArgSignature.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                retrievalComponentActionTargetStepRoleVerificationScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, "target")
            );
        double methodRoleVerificationBias = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank() || stepArgSignature == null || stepArgSignature.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                retrievalComponentActionTargetStepRoleVerificationScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, "method")
            );
        String contextBucket = contextBucket(inventoryHint, supportHintForPlanningBias(companion), dangerScore >= 0.6D);
        double targetRoleContextVerificationBias = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank() || stepArgSignature == null || stepArgSignature.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                retrievalComponentActionTargetStepRoleContextVerificationScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, "target", contextBucket)
            );
        double methodRoleContextVerificationBias = actionHint == null || actionHint.isBlank() || targetHint == null || targetHint.isBlank() || stepArgSignature == null || stepArgSignature.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue(
                retrievalComponentActionTargetStepRoleContextVerificationScoreKey(type, summary, actionHint, targetHint, stepIndex, stepArgSignature, "method", contextBucket)
            );
        return summaryBias
            + (componentBias * 0.85D)
            + (actionBias * 1.10D)
            + (targetBias * 1.25D)
            + (stepBias * 1.40D)
            + (targetRoleBias * 1.10D)
            + (methodRoleBias * 1.00D)
            + (targetRoleVerificationBias * 1.20D)
            + (methodRoleVerificationBias * 1.10D)
            + (targetRoleContextVerificationBias * 1.30D)
            + (methodRoleContextVerificationBias * 1.20D);
    }

    static double retrievalTaskInfluenceDeltaForTest(String summary, String actionId, String target, boolean success) {
        return retrievalTaskInfluenceDelta(summary, actionId, target, success);
    }

    private double retrievalTaskInfluenceDelta(String summary, CompanionTask task, boolean success) {
        return retrievalTaskInfluenceDelta(summary, task.actionId(), readPrimaryTarget(task), success);
    }

    private static double retrievalTaskInfluenceDelta(String summary, String actionId, String target, boolean success) {
        double delta = success ? 0.30D : -0.40D;
        String normalizedSummary = summary == null ? "" : summary.toLowerCase(java.util.Locale.ROOT);
        String normalizedTarget = target == null ? "" : target.toLowerCase(java.util.Locale.ROOT);
        if (!normalizedTarget.isBlank() && normalizedSummary.contains(normalizedTarget)) {
            delta += success ? 0.25D : -0.15D;
        }
        if (actionId != null && !actionId.isBlank() && normalizedSummary.contains(actionId.toLowerCase(java.util.Locale.ROOT))) {
            delta += success ? 0.20D : -0.10D;
        }
        return delta;
    }

    static double retrievalEpisodeInfluenceDeltaForTest(String summary, String episodeKey, String target, boolean success, int successCount, int failureCount, String finishedReason) {
        return retrievalEpisodeInfluenceDelta(summary, episodeKey, target, success, successCount, failureCount, finishedReason);
    }

    private void recordRetrievedEpisodeInfluence(CompanionEntity companion, LearningEpisodeOutcome outcome, long gameTime, BlockPos pos) {
        for (String summary : companion.getBehaviorSettings().getPlannerRetrievedMemories()) {
            double delta = retrievalEpisodeInfluenceDelta(summary, outcome.key(), outcome.target(), outcome.success(), outcome.successCount(), outcome.failureCount(), outcome.finishedReason());
            if (delta == 0.0D) {
                continue;
            }
            companion.getMemorySystem().recordStrategyValue(
                retrievalFeedbackKey(summary),
                delta,
                gameTime,
                pos,
                "Retrieved episode influence: key=" + retrievalFeedbackKey(summary)
                    + ", delta=" + String.format(java.util.Locale.ROOT, "%.2f", delta)
                    + ", episode=" + blankToDash(outcome.key())
            );
        }
    }

    private static double retrievalEpisodeInfluenceDelta(String summary, String episodeKey, String target, boolean success, int successCount, int failureCount, String finishedReason) {
        String normalizedSummary = summary == null ? "" : summary.toLowerCase(java.util.Locale.ROOT);
        String normalizedEpisode = episodeKey == null ? "" : episodeKey.toLowerCase(java.util.Locale.ROOT);
        String normalizedTarget = target == null ? "" : target.toLowerCase(java.util.Locale.ROOT);
        double delta = success ? 0.65D : -0.85D;
        delta += Math.min(0.50D, successCount * 0.10D);
        delta -= Math.min(0.50D, failureCount * 0.12D);
        if (!normalizedEpisode.isBlank() && normalizedSummary.contains(normalizedEpisode)) {
            delta += success ? 0.30D : -0.15D;
        }
        if (!normalizedTarget.isBlank() && normalizedSummary.contains(normalizedTarget)) {
            delta += success ? 0.20D : -0.10D;
        }
        if (finishedReason != null && finishedReason.equals("queue-idle")) {
            delta += success ? 0.20D : 0.0D;
        }
        return delta;
    }

    static double retrievalSatisfactionDeltaForTest(String summary, String actionId, String target, boolean positive) {
        return retrievalSatisfactionDelta(summary, actionId, target, positive);
    }

    private double retrievalSatisfactionDelta(String summary, CompanionTask task, boolean positive) {
        return retrievalSatisfactionDelta(summary, task.actionId(), readPrimaryTarget(task), positive);
    }

    private static double retrievalSatisfactionDelta(String summary, String actionId, String target, boolean positive) {
        String normalizedSummary = summary == null ? "" : summary.toLowerCase(java.util.Locale.ROOT);
        String normalizedTarget = target == null ? "" : target.toLowerCase(java.util.Locale.ROOT);
        double delta = positive ? 0.45D : -0.35D;
        if (actionId != null && !actionId.isBlank() && normalizedSummary.contains(actionId.toLowerCase(java.util.Locale.ROOT))) {
            delta += positive ? 0.15D : -0.05D;
        }
        if (!normalizedTarget.isBlank() && normalizedSummary.contains(normalizedTarget)) {
            delta += positive ? 0.20D : -0.05D;
        }
        return delta;
    }

    private void addIfPresent(List<String> context, String value, String prefix) {
        if (value != null && !value.isBlank()) {
            context.add(prefix + value);
        }
    }

    private void appendLimited(List<String> context, List<String> values, int limit) {
        if (values == null || values.isEmpty()) {
            return;
        }
        for (String value : values) {
            if (context.size() >= Math.max(1, limit)) {
                return;
            }
            if (value != null && !value.isBlank()) {
                context.add(value);
            }
        }
    }

    private record RuntimeInventoryDeltaSnapshot(int net, int gain, int loss, int target) {
        private static RuntimeInventoryDeltaSnapshot parse(String summary) {
            if (summary == null || summary.isBlank()) {
                return null;
            }
            try {
                return new RuntimeInventoryDeltaSnapshot(
                    parseSummaryInt(summary, "net"),
                    parseSummaryInt(summary, "gain"),
                    parseSummaryInt(summary, "loss"),
                    parseSummaryInt(summary, "target")
                );
            } catch (RuntimeException ignored) {
                return null;
            }
        }
    }

    private record ActionClusterConsequenceFactors(double resource, double destination, double feedback, double risk) {
        private double combined() {
            return (this.resource * 0.28D)
                + (this.destination * 0.30D)
                + (this.feedback * 0.22D)
                + (this.risk * 0.20D);
        }

        private double valueFor(String factor) {
            return switch (factor == null ? "" : factor) {
                case "resource" -> this.resource;
                case "destination" -> this.destination;
                case "feedback" -> this.feedback;
                case "risk" -> this.risk;
                default -> 0.0D;
            };
        }
    }

    private String readPrimaryTarget(CompanionTask task) {
        if (task.params().has("resource_type")) {
            return task.params().get("resource_type").getAsString();
        }
        if (task.params().has("crop_type")) {
            return task.params().get("crop_type").getAsString();
        }
        if (task.params().has("search_target")) {
            return task.params().get("search_target").getAsString();
        }
        if (task.params().has("target")) {
            return task.params().get("target").getAsString();
        }
        return "";
    }

    private String impactLabel(String actionId, boolean success) {
        if (actionId == null || actionId.isBlank()) {
            return success ? "progress" : "blocked";
        }
        return switch (actionId) {
            case "GATHER_RESOURCE", "HARVEST_RIPE_CROPS", "PLANT_CROPS" -> success ? "resource_gain" : "resource_loss_risk";
            case "DELIVER_ITEMS_TO_PLAYER", "STORE_ITEMS_IN_CONTAINER", "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER" ->
                success ? "inventory_progress" : "inventory_blocked";
            case "EXPLORE_AREA", "LEAD_WAY" -> success ? "route_or_poi_gain" : "route_uncertain";
            case "COMBAT_SUPPORT" -> success ? "threat_reduced" : "threat_persisted";
            case "BUILD_STRUCTURE", "DIG_TERRAIN" -> success ? "world_changed_verified" : "world_change_unverified";
            default -> success ? "progress" : "blocked";
        };
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private record PlanningFocus(String actionHint, String targetHint, String inventoryHint, String supportHint, double dangerScore, int stepIndex, String stepArgSignature) {
        private PlanningFocus {
            actionHint = actionHint == null ? "" : actionHint;
            targetHint = targetHint == null ? "" : targetHint;
            inventoryHint = inventoryHint == null ? "" : inventoryHint;
            supportHint = supportHint == null ? "" : supportHint;
            stepIndex = Math.max(1, stepIndex);
            stepArgSignature = stepArgSignature == null ? "" : stepArgSignature;
        }
    }

    private record RankedSummary(String summary, double score) {
    }

    private record WinnerSummary(String key, String componentLabel, String rationaleLabel, double score, int sampleCount) {
    }

    private record RankedComponent(RetrievalComponent component, double score) {
    }

    private record StoredReliedComponent(String key, String summary) {
    }

    private record RankedStoredReliedComponent(StoredReliedComponent component, double score) {
    }

    private record RankedPersistentCluster(PersistentMotifClusterSummary cluster, double score) {
    }

    private record EvidenceMotifSummary(
        String key,
        String actionHint,
        String targetHint,
        String contextBucket,
        String kind,
        String tendency,
        String detail,
        double score,
        int sampleCount
    ) {
        private static EvidenceMotifSummary from(
            PersistentMotifClusterSummary cluster,
            String kind,
            String tendency,
            String detail,
            double score
        ) {
            return new EvidenceMotifSummary(
                cluster.actionHint() + "|" + cluster.targetHint() + "|" + cluster.contextBucket() + "|" + kind + "|" + tendency,
                cluster.actionHint(),
                cluster.targetHint(),
                cluster.contextBucket(),
                kind,
                tendency,
                detail,
                score,
                Math.max(1, cluster.sampleCount())
            );
        }

        private EvidenceMotifSummary merge(String incomingDetail, double incomingScore, int incomingSamples) {
            boolean preferIncoming = Math.abs(incomingScore) > Math.abs(this.score)
                || (Math.abs(incomingScore) == Math.abs(this.score) && incomingSamples > this.sampleCount);
            return new EvidenceMotifSummary(
                this.key,
                this.actionHint,
                this.targetHint,
                this.contextBucket,
                this.kind,
                this.tendency,
                preferIncoming ? incomingDetail : this.detail,
                this.score + incomingScore,
                this.sampleCount + Math.max(1, incomingSamples)
            );
        }

        private JsonObject metadata() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            JsonObject metadata = new JsonObject();
            metadata.addProperty("motif_key", this.key);
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("target", this.targetHint);
            metadata.addProperty("inventory", parsed.inventory());
            metadata.addProperty("support", parsed.support());
            metadata.addProperty("danger", parsed.danger());
            metadata.addProperty("kind", this.kind);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("detail", this.detail);
            metadata.addProperty("samples", this.sampleCount);
            metadata.addProperty("score", this.score);
            return metadata;
        }

        private String summary() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            return "Evidence motif: action=" + this.actionHint
                + ", target=" + this.targetHint
                + ", inventory=" + parsed.inventory()
                + ", support=" + parsed.support()
                + ", danger=" + parsed.danger()
                + ", kind=" + this.kind
                + ", tendency=" + this.tendency
                + ", detail=" + this.detail
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleEvidenceMotifDescriptor(
        String actionHint,
        String targetHint,
        String contextBucket,
        String kind,
        String tendency
    ) {
    }

    private record RoleEvidenceMotifFamilySummary(
        String key,
        String role,
        String motifKey,
        String actionHint,
        String targetHint,
        String contextBucket,
        String kind,
        String tendency,
        String detail,
        double score,
        int sampleCount
    ) {
        private static RoleEvidenceMotifFamilySummary from(String role, EvidenceMotifSummary motif, double roleBias) {
            return new RoleEvidenceMotifFamilySummary(
                role + "|" + motif.key(),
                role,
                motif.key(),
                motif.actionHint(),
                motif.targetHint(),
                motif.contextBucket(),
                motif.kind(),
                motif.tendency(),
                motif.detail(),
                Math.abs(motif.score()) * 0.30D + Math.abs(roleBias) * 1.20D,
                motif.sampleCount()
            );
        }

        private JsonObject metadata() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            JsonObject metadata = new JsonObject();
            metadata.addProperty("role_family_key", this.key);
            metadata.addProperty("role", this.role);
            metadata.addProperty("motif_key", this.motifKey);
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("target", this.targetHint);
            metadata.addProperty("inventory", parsed.inventory());
            metadata.addProperty("support", parsed.support());
            metadata.addProperty("danger", parsed.danger());
            metadata.addProperty("kind", this.kind);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("detail", this.detail);
            metadata.addProperty("samples", this.sampleCount);
            metadata.addProperty("score", this.score);
            return metadata;
        }

        private String summary() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            return "Role motif family: role=" + this.role
                + ", action=" + this.actionHint
                + ", target=" + this.targetHint
                + ", inventory=" + parsed.inventory()
                + ", support=" + parsed.support()
                + ", danger=" + parsed.danger()
                + ", kind=" + this.kind
                + ", tendency=" + this.tendency
                + ", detail=" + this.detail
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleHistoryClusterSummary(
        String role,
        String motifKey,
        String actionHint,
        String targetHint,
        String contextBucket,
        String kind,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleHistoryClusterSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_history_cluster_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int actionIndex = remainder.indexOf("_action_");
            int targetIndex = remainder.indexOf("_target_");
            int contextIndex = remainder.indexOf("_context_");
            int kindIndex = remainder.indexOf("_kind_");
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (actionIndex < 0 || targetIndex < 0 || contextIndex < 0 || kindIndex < 0 || tendencyIndex < 0
                || actionIndex >= targetIndex || targetIndex >= contextIndex || contextIndex >= kindIndex || kindIndex >= tendencyIndex) {
                return null;
            }
            String role = remainder.substring(0, actionIndex);
            String action = remainder.substring(actionIndex + "_action_".length(), targetIndex);
            String target = remainder.substring(targetIndex + "_target_".length(), contextIndex);
            String context = remainder.substring(contextIndex + "_context_".length(), kindIndex);
            String kind = remainder.substring(kindIndex + "_kind_".length(), tendencyIndex);
            String tendency = remainder.substring(tendencyIndex + "_tendency_".length());
            String motifKey = evidenceMotifKey(action, target, context, kind, tendency);
            return new RoleHistoryClusterSummary(
                normalizeBundlePart(role, "general"),
                motifKey,
                normalizeBundlePart(action, "idle"),
                normalizeBundlePart(target, "general"),
                normalizeBundlePart(context, "neutral_field_stable"),
                normalizeBundlePart(kind, "generic"),
                normalizeBundlePart(tendency, "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionHint, String targetHint, String contextBucket, boolean positive) {
            boolean tendencyMatches = positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
            if (!tendencyMatches) {
                return false;
            }
            boolean actionMatches = actionHint.isBlank() || this.actionHint.equals(actionHint);
            boolean targetMatches = targetHint.isBlank() || this.targetHint.equals(targetHint) || "general".equals(this.targetHint);
            boolean contextMatches = this.contextBucket.equals(contextBucket)
                || sharedSituationStem(this.contextBucket).equals(sharedSituationStem(contextBucket));
            return actionMatches && targetMatches && contextMatches;
        }

        private String clusterId() {
            return this.role + "/" + this.actionHint + "/" + this.targetHint + "@"
                + this.contextBucket + "#" + this.kind + "#" + this.tendency;
        }

        private JsonObject metadata() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.clusterId());
            metadata.addProperty("role_history_key", this.clusterId());
            metadata.addProperty("role", this.role);
            metadata.addProperty("motif_key", this.motifKey);
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("target", this.targetHint);
            metadata.addProperty("inventory", parsed.inventory());
            metadata.addProperty("support", parsed.support());
            metadata.addProperty("danger", parsed.danger());
            metadata.addProperty("kind", this.kind);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            return "Role history cluster: id=" + this.clusterId()
                + ", role=" + this.role
                + ", action=" + this.actionHint
                + ", target=" + this.targetHint
                + ", inventory=" + parsed.inventory()
                + ", support=" + parsed.support()
                + ", danger=" + parsed.danger()
                + ", kind=" + this.kind
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleHistoryFamilySummary(
        String role,
        String familyMotifKey,
        String actionHint,
        String targetHint,
        String contextBucket,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleHistoryFamilySummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_history_family_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int actionIndex = remainder.indexOf("_action_");
            int targetIndex = remainder.indexOf("_target_");
            int contextIndex = remainder.indexOf("_context_");
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (actionIndex < 0 || targetIndex < 0 || contextIndex < 0 || tendencyIndex < 0
                || actionIndex >= targetIndex || targetIndex >= contextIndex || contextIndex >= tendencyIndex) {
                return null;
            }
            String role = remainder.substring(0, actionIndex);
            String action = remainder.substring(actionIndex + "_action_".length(), targetIndex);
            String target = remainder.substring(targetIndex + "_target_".length(), contextIndex);
            String context = remainder.substring(contextIndex + "_context_".length(), tendencyIndex);
            String tendency = remainder.substring(tendencyIndex + "_tendency_".length());
            String familyMotifKey = normalizeBundlePart(action, "idle")
                + "|" + normalizeBundlePart(target, "general")
                + "|" + normalizeBundlePart(context, "neutral_field_stable")
                + "|family|" + normalizeBundlePart(tendency, "reuse");
            return new RoleHistoryFamilySummary(
                normalizeBundlePart(role, "general"),
                familyMotifKey,
                normalizeBundlePart(action, "idle"),
                normalizeBundlePart(target, "general"),
                normalizeBundlePart(context, "neutral_field_stable"),
                normalizeBundlePart(tendency, "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionHint, String targetHint, String contextBucket, boolean positive) {
            boolean tendencyMatches = positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
            if (!tendencyMatches) {
                return false;
            }
            boolean actionMatches = actionHint.isBlank() || this.actionHint.equals(actionHint);
            boolean targetMatches = targetHint.isBlank() || this.targetHint.equals(targetHint) || "general".equals(this.targetHint);
            boolean contextMatches = this.contextBucket.equals(contextBucket)
                || sharedSituationStem(this.contextBucket).equals(sharedSituationStem(contextBucket));
            return actionMatches && targetMatches && contextMatches;
        }

        private String familyId() {
            return this.role + "/" + this.actionHint + "/" + this.targetHint + "@"
                + this.contextBucket + "#family#" + this.tendency;
        }

        private JsonObject metadata() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.familyId());
            metadata.addProperty("role_history_family_key", this.familyId());
            metadata.addProperty("role", this.role);
            metadata.addProperty("motif_key", this.familyMotifKey);
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("target", this.targetHint);
            metadata.addProperty("inventory", parsed.inventory());
            metadata.addProperty("support", parsed.support());
            metadata.addProperty("danger", parsed.danger());
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            return "Role history family: id=" + this.familyId()
                + ", role=" + this.role
                + ", action=" + this.actionHint
                + ", target=" + this.targetHint
                + ", inventory=" + parsed.inventory()
                + ", support=" + parsed.support()
                + ", danger=" + parsed.danger()
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleHistoryFamilyGroupSummary(
        String role,
        String actionHint,
        String contextBucket,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleHistoryFamilyGroupSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_history_family_group_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int actionIndex = remainder.indexOf("_action_");
            int contextIndex = remainder.indexOf("_context_");
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (actionIndex < 0 || contextIndex < 0 || tendencyIndex < 0
                || actionIndex >= contextIndex || contextIndex >= tendencyIndex) {
                return null;
            }
            return new RoleHistoryFamilyGroupSummary(
                normalizeBundlePart(remainder.substring(0, actionIndex), "general"),
                normalizeBundlePart(remainder.substring(actionIndex + "_action_".length(), contextIndex), "idle"),
                normalizeBundlePart(remainder.substring(contextIndex + "_context_".length(), tendencyIndex), "neutral_field_stable"),
                normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionHint, String contextBucket, boolean positive) {
            boolean tendencyMatches = positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
            if (!tendencyMatches) {
                return false;
            }
            boolean actionMatches = actionHint.isBlank() || this.actionHint.equals(actionHint);
            boolean contextMatches = this.contextBucket.equals(contextBucket)
                || sharedSituationStem(this.contextBucket).equals(sharedSituationStem(contextBucket));
            return actionMatches && contextMatches;
        }

        private String groupKey() {
            return roleHistoryFamilyGroupKey(this.role, this.actionHint, this.contextBucket, this.tendency);
        }

        private String groupId() {
            return this.role + "/" + this.actionHint + "@" + this.contextBucket + "#family-group#" + this.tendency;
        }

        private JsonObject metadata() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.groupId());
            metadata.addProperty("role_history_family_group_key", this.groupKey());
            metadata.addProperty("role", this.role);
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("inventory", parsed.inventory());
            metadata.addProperty("support", parsed.support());
            metadata.addProperty("danger", parsed.danger());
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            ParsedSituationContext parsed = parseSituationContext(this.contextBucket);
            return "Role history family group: id=" + this.groupId()
                + ", role=" + this.role
                + ", action=" + this.actionHint
                + ", inventory=" + parsed.inventory()
                + ", support=" + parsed.support()
                + ", danger=" + parsed.danger()
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleHistoryFamilyGroupCompetitionSummary(
        String role,
        String actionHint,
        String contextStem,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleHistoryFamilyGroupCompetitionSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_history_family_group_competition_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int actionIndex = remainder.indexOf("_action_");
            int contextStemIndex = remainder.indexOf("_context_stem_");
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (actionIndex < 0 || contextStemIndex < 0 || tendencyIndex < 0
                || actionIndex >= contextStemIndex || contextStemIndex >= tendencyIndex) {
                return null;
            }
            return new RoleHistoryFamilyGroupCompetitionSummary(
                normalizeBundlePart(remainder.substring(0, actionIndex), "general"),
                normalizeBundlePart(remainder.substring(actionIndex + "_action_".length(), contextStemIndex), "idle"),
                normalizeBundlePart(remainder.substring(contextStemIndex + "_context_stem_".length(), tendencyIndex), "neutral_field"),
                normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionHint, String contextStem, boolean positive) {
            boolean tendencyMatches = positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
            if (!tendencyMatches) {
                return false;
            }
            boolean actionMatches = actionHint.isBlank() || this.actionHint.equals(actionHint);
            boolean contextMatches = this.contextStem.equals(contextStem)
                || this.contextStem.equals(sharedSituationStem(contextStem))
                || sharedSituationStem(this.contextStem).equals(contextStem);
            return actionMatches && contextMatches;
        }

        private String competitionKey() {
            return roleHistoryFamilyGroupCompetitionKey(this.role, this.actionHint, this.contextStem, this.tendency);
        }

        private String competitionId() {
            return this.role + "/" + this.actionHint + "@" + this.contextStem + "#family-group-competition#" + this.tendency;
        }

        private JsonObject metadata() {
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.competitionId());
            metadata.addProperty("role_history_family_group_competition_key", this.competitionKey());
            metadata.addProperty("role", this.role);
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("context_stem", this.contextStem);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            return "Role history family group competition: id=" + this.competitionId()
                + ", role=" + this.role
                + ", action=" + this.actionHint
                + ", context_stem=" + this.contextStem
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleHistoryFamilyGroupTrendSummary(
        String role,
        String actionHint,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleHistoryFamilyGroupTrendSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_history_family_group_trend_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int actionIndex = remainder.indexOf("_action_");
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (actionIndex < 0 || tendencyIndex < 0 || actionIndex >= tendencyIndex) {
                return null;
            }
            return new RoleHistoryFamilyGroupTrendSummary(
                normalizeBundlePart(remainder.substring(0, actionIndex), "general"),
                normalizeBundlePart(remainder.substring(actionIndex + "_action_".length(), tendencyIndex), "idle"),
                normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionHint, boolean positive) {
            boolean tendencyMatches = positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
            if (!tendencyMatches) {
                return false;
            }
            return actionHint.isBlank() || this.actionHint.equals(actionHint);
        }

        private String trendKey() {
            return roleHistoryFamilyGroupTrendKey(this.role, this.actionHint, this.tendency);
        }

        private String trendId() {
            return this.role + "/" + this.actionHint + "#family-group-trend#" + this.tendency;
        }

        private JsonObject metadata() {
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.trendId());
            metadata.addProperty("role_history_family_group_trend_key", this.trendKey());
            metadata.addProperty("role", this.role);
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            return "Role history family group trend: id=" + this.trendId()
                + ", role=" + this.role
                + ", action=" + this.actionHint
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleReasoningSummary(
        String role,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleReasoningSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_reasoning_summary_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (tendencyIndex < 0) {
                return null;
            }
            return new RoleReasoningSummary(
                normalizeBundlePart(remainder.substring(0, tendencyIndex), "general"),
                normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(boolean positive) {
            return positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
        }

        private String summaryKey() {
            return roleReasoningSummaryKey(this.role, this.tendency);
        }

        private String summaryId() {
            return this.role + "#reasoning-summary#" + this.tendency;
        }

        private JsonObject metadata() {
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.summaryId());
            metadata.addProperty("role_reasoning_summary_key", this.summaryKey());
            metadata.addProperty("role", this.role);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            return "Role reasoning summary: id=" + this.summaryId()
                + ", role=" + this.role
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleReasoningSummaryFamily(
        String role,
        String actionHint,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleReasoningSummaryFamily from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_reasoning_summary_family_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int actionIndex = remainder.indexOf("_action_");
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (actionIndex < 0 || tendencyIndex < 0 || actionIndex >= tendencyIndex) {
                return null;
            }
            return new RoleReasoningSummaryFamily(
                normalizeBundlePart(remainder.substring(0, actionIndex), "general"),
                normalizeBundlePart(remainder.substring(actionIndex + "_action_".length(), tendencyIndex), "idle"),
                normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionHint, boolean positive) {
            boolean tendencyMatches = positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
            if (!tendencyMatches) {
                return false;
            }
            return actionHint.isBlank() || this.actionHint.equals(actionHint);
        }

        private String familyKey() {
            return roleReasoningSummaryFamilyKey(this.role, this.actionHint, this.tendency);
        }

        private String familyId() {
            return this.role + "/" + this.actionHint + "#reasoning-summary-family#" + this.tendency;
        }

        private JsonObject metadata() {
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.familyId());
            metadata.addProperty("role_reasoning_summary_family_key", this.familyKey());
            metadata.addProperty("role", this.role);
            metadata.addProperty("action", this.actionHint);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            return "Role reasoning summary family: id=" + this.familyId()
                + ", role=" + this.role
                + ", action=" + this.actionHint
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleReasoningSummaryFamilyGroupSummary(
        String role,
        String actionGroup,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleReasoningSummaryFamilyGroupSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_reasoning_summary_family_group_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int actionGroupIndex = remainder.indexOf("_action_group_");
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (actionGroupIndex < 0 || tendencyIndex < 0 || actionGroupIndex >= tendencyIndex) {
                return null;
            }
            return new RoleReasoningSummaryFamilyGroupSummary(
                normalizeBundlePart(remainder.substring(0, actionGroupIndex), "general"),
                normalizeBundlePart(remainder.substring(actionGroupIndex + "_action_group_".length(), tendencyIndex), "idle"),
                normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionGroup, boolean positive) {
            boolean tendencyMatches = positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
            if (!tendencyMatches) {
                return false;
            }
            return actionGroup.isBlank() || this.actionGroup.equals(actionGroup);
        }

        private String groupKey() {
            return roleReasoningSummaryFamilyGroupKey(this.role, this.actionGroup, this.tendency);
        }

        private String groupId() {
            return this.role + "/" + this.actionGroup + "#reasoning-summary-family-group#" + this.tendency;
        }

        private JsonObject metadata() {
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.groupId());
            metadata.addProperty("role_reasoning_summary_family_group_key", this.groupKey());
            metadata.addProperty("role", this.role);
            metadata.addProperty("action_group", this.actionGroup);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            return "Role reasoning summary family group: id=" + this.groupId()
                + ", role=" + this.role
                + ", action_group=" + this.actionGroup
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleReasoningSummaryFamilyGroupCompetitionSummary(
        String role,
        String actionStem,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleReasoningSummaryFamilyGroupCompetitionSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_reasoning_summary_family_group_competition_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int actionStemIndex = remainder.indexOf("_action_stem_");
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (actionStemIndex < 0 || tendencyIndex < 0 || actionStemIndex >= tendencyIndex) {
                return null;
            }
            return new RoleReasoningSummaryFamilyGroupCompetitionSummary(
                normalizeBundlePart(remainder.substring(0, actionStemIndex), "general"),
                normalizeBundlePart(remainder.substring(actionStemIndex + "_action_stem_".length(), tendencyIndex), "idle"),
                normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(String actionStem, boolean positive) {
            boolean tendencyMatches = positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
            if (!tendencyMatches) {
                return false;
            }
            return actionStem.isBlank() || this.actionStem.equals(actionStem);
        }

        private String competitionKey() {
            return roleReasoningSummaryFamilyGroupCompetitionKey(this.role, this.actionStem, this.tendency);
        }

        private String competitionId() {
            return this.role + "/" + this.actionStem + "#reasoning-summary-family-group-competition#" + this.tendency;
        }

        private JsonObject metadata() {
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.competitionId());
            metadata.addProperty("role_reasoning_summary_family_group_competition_key", this.competitionKey());
            metadata.addProperty("role", this.role);
            metadata.addProperty("action_stem", this.actionStem);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            return "Role reasoning summary family group competition: id=" + this.competitionId()
                + ", role=" + this.role
                + ", action_stem=" + this.actionStem
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RoleReasoningSummaryFamilyTrendSummary(
        String role,
        String tendency,
        double score,
        int sampleCount
    ) {
        private static RoleReasoningSummaryFamilyTrendSummary from(String key, StrategyValueStats stats) {
            String normalized = normalizeBundlePart(key, "");
            String prefix = "role_reasoning_summary_family_trend_role_";
            if (!normalized.startsWith(prefix)) {
                return null;
            }
            String remainder = normalized.substring(prefix.length());
            int tendencyIndex = remainder.indexOf("_tendency_");
            if (tendencyIndex < 0) {
                return null;
            }
            return new RoleReasoningSummaryFamilyTrendSummary(
                normalizeBundlePart(remainder.substring(0, tendencyIndex), "general"),
                normalizeBundlePart(remainder.substring(tendencyIndex + "_tendency_".length()), "reuse"),
                stats.averageScore(),
                stats.sampleCount()
            );
        }

        private boolean matches(boolean positive) {
            return positive ? "reuse".equals(this.tendency) : "avoid".equals(this.tendency);
        }

        private String trendKey() {
            return roleReasoningSummaryFamilyTrendKey(this.role, this.tendency);
        }

        private String trendId() {
            return this.role + "#reasoning-summary-family-trend#" + this.tendency;
        }

        private JsonObject metadata() {
            JsonObject metadata = new JsonObject();
            metadata.addProperty("id", this.trendId());
            metadata.addProperty("role_reasoning_summary_family_trend_key", this.trendKey());
            metadata.addProperty("role", this.role);
            metadata.addProperty("tendency", this.tendency);
            metadata.addProperty("score", this.score);
            metadata.addProperty("samples", this.sampleCount);
            return metadata;
        }

        private String summary() {
            return "Role reasoning summary family trend: id=" + this.trendId()
                + ", role=" + this.role
                + ", tendency=" + this.tendency
                + ", score=" + String.format(java.util.Locale.ROOT, "%.2f", this.score)
                + ", samples=" + this.sampleCount;
        }
    }

    private record RankedRoleHistoryFamily(
        RoleHistoryFamilySummary family,
        double score
    ) {
    }

    private record ParsedRoleHistoryFamilyKey(
        String role,
        String actionHint,
        String targetHint,
        String contextBucket,
        String tendency
    ) {
    }

    private record ParsedActionClusterBinding(
        int step,
        String action,
        String clusterCitation,
        String clusterEvidenceCitation,
        String clusterEvidenceMotifCitation,
        String clusterRoleHistoryCitation,
        String clusterRoleHistoryFamilyCitation,
        String clusterRoleHistoryFamilyGroupCitation,
        String clusterRoleHistoryFamilyGroupCompetitionCitation,
        String clusterRoleHistoryFamilyGroupTrendCitation,
        String clusterRoleReasoningSummaryCitation,
        String clusterRoleReasoningSummaryFamilyCitation,
        String clusterRoleReasoningSummaryFamilyGroupCitation,
        String clusterRoleReasoningSummaryFamilyTrendCitation,
        String targetClusterCitation,
        String targetClusterEvidenceCitation,
        String targetClusterEvidenceMotifCitation,
        String targetClusterRoleHistoryCitation,
        String targetClusterRoleHistoryFamilyCitation,
        String targetClusterRoleHistoryFamilyGroupCitation,
        String targetClusterRoleHistoryFamilyGroupCompetitionCitation,
        String targetClusterRoleHistoryFamilyGroupTrendCitation,
        String targetClusterRoleReasoningSummaryCitation,
        String targetClusterRoleReasoningSummaryFamilyCitation,
        String targetClusterRoleReasoningSummaryFamilyGroupCitation,
        String targetClusterRoleReasoningSummaryFamilyTrendCitation,
        String methodClusterCitation,
        String methodClusterEvidenceCitation,
        String methodClusterEvidenceMotifCitation,
        String methodClusterRoleHistoryCitation,
        String methodClusterRoleHistoryFamilyCitation,
        String methodClusterRoleHistoryFamilyGroupCitation,
        String methodClusterRoleHistoryFamilyGroupCompetitionCitation,
        String methodClusterRoleHistoryFamilyGroupTrendCitation,
        String methodClusterRoleReasoningSummaryCitation,
        String methodClusterRoleReasoningSummaryFamilyCitation,
        String methodClusterRoleReasoningSummaryFamilyGroupCitation,
        String methodClusterRoleReasoningSummaryFamilyTrendCitation,
        String stopClusterCitation,
        String stopClusterEvidenceCitation,
        String stopClusterEvidenceMotifCitation,
        String stopClusterRoleHistoryCitation,
        String stopClusterRoleHistoryFamilyCitation,
        String stopClusterRoleHistoryFamilyGroupCitation,
        String stopClusterRoleHistoryFamilyGroupCompetitionCitation,
        String stopClusterRoleHistoryFamilyGroupTrendCitation,
        String stopClusterRoleReasoningSummaryCitation,
        String stopClusterRoleReasoningSummaryFamilyCitation,
        String stopClusterRoleReasoningSummaryFamilyGroupCitation,
        String stopClusterRoleReasoningSummaryFamilyTrendCitation
    ) {
    }

    public record RetrievalComponent(String type, String summary, String key, double priorScore, JsonObject metadata) {
        public RetrievalComponent {
            type = type == null ? "memory" : type;
            summary = summary == null ? "" : summary;
            key = key == null ? "" : key;
            metadata = metadata == null ? new JsonObject() : metadata.deepCopy();
        }

        public RetrievalComponent(String type, String summary, String key, double priorScore) {
            this(type, summary, key, priorScore, new JsonObject());
        }
    }

    public record RetrievalBundle(String key, String summary, double priorScore, List<RetrievalComponent> components, String componentPriorSummary) {
        public RetrievalBundle {
            components = components == null ? List.of() : List.copyOf(components);
            componentPriorSummary = componentPriorSummary == null || componentPriorSummary.isBlank() ? "-" : componentPriorSummary;
        }
    }
}

