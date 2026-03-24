package dev.aicompanion.mod.planner;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.action.ActionRegistry;
import dev.aicompanion.mod.ai.AutonomousActivityController;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.dialogue.DialogueContext;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.dialogue.LlmRuntimeDiagnostics;
import dev.aicompanion.mod.dialogue.OpenAiDialogueModelClient;
import dev.aicompanion.mod.dialogue.PreparedDialogueRequest;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.memory.CompanionMemoryStore;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskStatus;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public final class PlannerLoop {
    private static final ExecutorService PLANNER_EXECUTOR = Executors.newFixedThreadPool(1, runnable -> {
        Thread thread = new Thread(runnable, "ai-companion-planner");
        thread.setDaemon(true);
        return thread;
    });
    private static final long BALANCED_INTERVAL = 180L;
    private static final long INDEPENDENT_INTERVAL = 100L;
    private static final long SILENT_SATISFACTION_TICKS = 600L;

    private final dev.aicompanion.mod.dialogue.DialogueModelClient modelClient = dev.aicompanion.mod.dialogue.LlmClientFactory.create();
    private final ActionRegistry actionRegistry;
    private final AutonomousActivityController fallbackController;
    private final CompanionMemoryStore memoryStore = new CompanionMemoryStore();
    private final dev.aicompanion.mod.memory.LearningFromFailure learningFromFailure = new dev.aicompanion.mod.memory.LearningFromFailure();
    private final dev.aicompanion.mod.memory.LearningFromSuccess learningFromSuccess = new dev.aicompanion.mod.memory.LearningFromSuccess();
    private final ConcurrentMap<UUID, CompletableFuture<Optional<DialogueIntent>>> inFlight = new ConcurrentHashMap<>();
    private long lastAttemptTick = Long.MIN_VALUE;

    public PlannerLoop(ActionRegistry actionRegistry, AutonomousActivityController fallbackController) {
        this.actionRegistry = actionRegistry;
        this.fallbackController = fallbackController;
    }

    public void tick(CompanionEntity companion) {
        reconcileTaskCompletion(companion);
        reconcileSilentSatisfaction(companion);
        if (this.actionRegistry.syncFromQueue(companion)) {
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        AutonomyLevel autonomy = companion.getBehaviorSettings().getAutonomy();
        long now = companion.getWorld().getTime();
        if (!shouldAllowPlannerAttempt(
            owner != null,
            companion.isInFirstContactSequence(),
            companion.getTarget() != null,
            autonomy,
            companion.getTaskQueue().size(),
            companion.getBehaviorSettings().hasRecentPlayerCommandHold(now),
            now,
            this.lastAttemptTick
        )) {
            return;
        }

        if (tryLaunchLlmPlanner(companion, owner, now)) {
            this.lastAttemptTick = now;
            return;
        }

        this.fallbackController.tick(companion);
        this.actionRegistry.syncFromQueue(companion);
        this.lastAttemptTick = now;
    }

    public void reflectOnTaskResult(CompanionEntity companion, CompanionTask task, boolean success, String detail) {
        long gameTime = companion.getWorld().getTime();
        String outcomeKind = companion.getBehaviorSettings().getLastRuntimeResult()
            .filter(result -> result.matches(task.id(), task.actionId()))
            .map(dev.aicompanion.mod.behavior.RuntimeTaskResult::outcomeKind)
            .orElse("");
        this.memoryStore.recordEvaluation(
            companion,
            task,
            success,
            outcomeKind,
            detail,
            companion.getBehaviorSettings().getActiveRuntimeInventoryBaselineSummary(),
            companion.getBehaviorSettings().getLastInventorySummary(),
            companion.getBehaviorSettings().getLastRuntimeDestinationDeltaSummary(),
            gameTime,
            companion.getBlockPos()
        );
        this.memoryStore.recordReflection(companion, task, success, detail, gameTime, companion.getBlockPos());
        companion.getPlayerPreferenceModel().recordTaskOutcome(task, success);
        companion.getPostTaskSatisfactionTracker().recordCompletedTask(task, success, gameTime);
        companion.getLearningEpisodeTracker()
            .recordTaskOutcome(task, success, outcomeKind, detail, gameTime, companion.getTaskQueue().peek())
            .ifPresent(outcome -> this.memoryStore.recordEpisodeOutcome(companion, outcome, gameTime, companion.getBlockPos()));
        if (companion.getBehaviorSettings().isLearningMode() || companion.getBehaviorSettings().isTeachMode()) {
            this.memoryStore.recordDemonstration(companion, task, success, gameTime);
        }

        // Learning subsystems: record success/failure patterns
        try {
            if (success) {
                this.learningFromSuccess.recordSuccess(
                    task.actionId(),
                    outcomeKind.isBlank() ? "general" : outcomeKind,
                    companion.getBlockPos().getY(),
                    detail,
                    gameTime
                );
            } else {
                this.learningFromFailure.recordFailure(
                    "",
                    task.actionId(),
                    detail,
                    gameTime
                );
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("Learning subsystem error: {}", e.getMessage());
        }
    }

    private void reconcileSilentSatisfaction(CompanionEntity companion) {
        long gameTime = companion.getWorld().getTime();
        if (companion.getTaskQueue().peek().isPresent()) {
            return;
        }
        companion.getPostTaskSatisfactionTracker()
            .findSilentApprovalCandidate(companion.getBehaviorSettings().getLastPlayerCommandTick(), gameTime, SILENT_SATISFACTION_TICKS)
            .ifPresent(task -> {
                this.memoryStore.recordPlayerFeedback(companion, task, dev.aicompanion.mod.memory.PlayerFeedbackSignal.AFFIRMED, gameTime, companion.getBlockPos());
                this.memoryStore.recordRetrievedSatisfactionInfluence(companion, task, true, gameTime, companion.getBlockPos());
                companion.getPlayerPreferenceModel().recordTaskOutcome(task, true);
                companion.getRelationshipState().onTaskResumed();
                companion.getPostTaskSatisfactionTracker().markSilentApprovalRecorded(task, gameTime);
                companion.getMemorySystem().record(
                    MemoryEventType.EVALUATION,
                    "Silent approval after completion: target=" + dev.aicompanion.mod.memory.PlayerFeedbackLearning.feedbackKeyFor(task),
                    2,
                    gameTime,
                    companion.getBlockPos()
                );
            });
    }

    private boolean tryLaunchLlmPlanner(CompanionEntity companion, ServerPlayerEntity owner, long gameTime) {
        PlannerPromptPayload payload = buildPlannerPrompt(companion);
        Optional<PreparedDialogueRequest> prepared = this.modelClient.prepare(new DialogueContext(
            companion,
            owner,
            payload.prompt()
        ).withMemories(payload.relevantMemories()));
        if (prepared.isEmpty()) {
            return false;
        }

        UUID companionId = companion.getUuid();
        CompletableFuture<Optional<DialogueIntent>> future = this.modelClient.interpretAsync(prepared.get(), PLANNER_EXECUTOR);
        CompletableFuture<Optional<DialogueIntent>> existing = this.inFlight.putIfAbsent(companionId, future);
        if (existing != null) {
            return true;
        }

        future.whenComplete((intent, throwable) -> {
            this.inFlight.remove(companionId, future);
            if (companion.getWorld() instanceof ServerWorld serverWorld) {
                serverWorld.getServer().execute(() -> complete(companion, payload.relevantMemories(), payload.bundle(), intent == null ? Optional.empty() : intent, throwable, gameTime));
            }
        });
        return true;
    }

    private void complete(
        CompanionEntity companion,
        java.util.List<String> relevantMemories,
        CompanionMemoryStore.RetrievalBundle bundle,
        Optional<DialogueIntent> intent,
        Throwable throwable,
        long gameTime
    ) {
        if (companion.isRemoved() || !companion.isAlive()) {
            return;
        }
        if (throwable != null) {
            companion.getBehaviorSettings().clearPlannerRetrievedMemories();
            companion.getBehaviorSettings().clearCompletedPlannerRetrievedMemories();
            AiCompanionMod.LOGGER.warn("Planner loop OpenAI path failed, falling back", throwable);
            LlmRuntimeDiagnostics.INSTANCE.recordFallback("planner-openai-failed");
            this.fallbackController.tick(companion);
            this.actionRegistry.syncFromQueue(companion);
            return;
        }

        if (intent.isPresent() && isActionable(intent.get()) && this.actionRegistry.replaceQueueFromIntent(companion, intent.get(), "planner-llm")) {
            java.util.List<CompanionMemoryStore.RetrievalComponent> reliedComponents = this.memoryStore.selectCitedComponents(bundle, intent.get().memoryCitations());
            if (reliedComponents.isEmpty()) {
                reliedComponents = this.memoryStore.selectRationaleLinkedComponents(
                    bundle,
                    intent.get().rationale(),
                    intent.get().planSummary(),
                    intent.get().canonicalActions(),
                    intent.get().intentFamily().orElse(""),
                    intent.get().subaction().orElse("")
                );
            }
            companion.getBehaviorSettings().setPlannerRetrievedMemories(relevantMemories);
            companion.getBehaviorSettings().setPlannerReliedMemoryComponentKeys(reliedComponents.stream().map(CompanionMemoryStore.RetrievalComponent::key).toList());
            companion.getBehaviorSettings().setPlannerReliedMemoryComponentSummaries(
                reliedComponents.stream()
                    .map(PlannerLoop::describeRetrievalComponent)
                    .toList()
            );
            companion.getBehaviorSettings().setPlannerActionClusterBindings(
                intent.get().actionClusterBindings().stream()
                    .map(PlannerLoop::describeActionClusterBinding)
                    .toList()
            );
            companion.getBehaviorSettings().setPlannerRetrievedBundleKey(bundle.key());
            companion.getBehaviorSettings().setPlannerRetrievedBundleSummary(bundle.summary());
            companion.getBehaviorSettings().setLastAutonomousDecision("llm-plan");
            companion.getBehaviorSettings().setLastAutonomousDecisionReason(intent.get().rationale());
            companion.getBehaviorSettings().setLastAutonomousCandidateSummary(intent.get().planSummary());
            recordClusterCitationTelemetry(companion, reliedComponents, gameTime);
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Planner selected: llm-plan | " + intent.get().planSummary(),
                2,
                gameTime,
                companion.getBlockPos()
            );
            return;
        }

        companion.getBehaviorSettings().clearPlannerRetrievedMemories();
        companion.getBehaviorSettings().clearCompletedPlannerRetrievedMemories();
        LlmRuntimeDiagnostics.INSTANCE.recordFallback("planner-openai-unactionable");
        this.fallbackController.tick(companion);
        this.actionRegistry.syncFromQueue(companion);
    }

    private boolean isActionable(DialogueIntent intent) {
        if (intent.clarificationRequired() || intent.unsupportedReason().isPresent()) {
            return false;
        }
        return intent.plan().stream().anyMatch(step -> this.actionRegistry.supports(step.action()))
            || intent.canonicalActions().stream().anyMatch(this.actionRegistry::supports);
    }

    private PlannerPromptPayload buildPlannerPrompt(CompanionEntity companion) {
        java.util.List<String> semanticMemories = this.memoryStore.retrieveSemanticPlanningContext(companion, 4);
        java.util.List<String> relevantMemories = this.memoryStore.retrieveRelevantPlanningContext(companion, 4);
        java.util.List<String> recentMemories = this.memoryStore.retrieveRecentPlanningContext(companion, 6);
        java.util.List<String> learnedDemonstrations = companion.getDemonstrationStore().summarizeTopPatterns(3);
        CompanionMemoryStore.RetrievalBundle bundle = this.memoryStore.buildRetrievalBundle(
            companion,
            semanticMemories,
            relevantMemories,
            recentMemories,
            learnedDemonstrations
        );
        String semanticMemory = String.join(" | ", semanticMemories);
        String structuredClusterMemory = this.memoryStore.summarizeStructuredPersistentClusterContext(companion, 3);
        String relevantMemory = String.join(" | ", relevantMemories);
        String memory = String.join(" | ", recentMemories);
        String learned = String.join(" | ", learnedDemonstrations);
        return new PlannerPromptPayload(
            formatPlannerPromptForTest(
                bundle.summary(),
                bundle.componentPriorSummary(),
                this.memoryStore.summarizeStepScopedCitationPriors(companion, 3),
                this.memoryStore.summarizeStepRoleCitationPriors(companion, "target", 2),
                this.memoryStore.summarizeStepRoleCitationPriors(companion, "method", 2),
                this.memoryStore.summarizeStepRoleRationalePriors(companion, "target", 2),
                this.memoryStore.summarizeStepRoleRationalePriors(companion, "method", 2),
                this.memoryStore.summarizeStepRoleRationaleVerificationPriors(companion, "target", 2),
                this.memoryStore.summarizeStepRoleRationaleVerificationPriors(companion, "method", 2),
                this.memoryStore.summarizeStepRoleWinningComponents(companion, "target", 2),
                this.memoryStore.summarizeStepRoleWinningComponents(companion, "method", 2),
                this.memoryStore.summarizeStepRoleLosingComponents(companion, "target", 2),
                this.memoryStore.summarizeStepRoleLosingComponents(companion, "method", 2),
                formatMemoryCitationCatalog(bundle),
                formatClusterCitationCatalog(bundle),
                structuredClusterMemory,
                semanticMemory,
                relevantMemory,
                memory,
                learned
            ),
            relevantMemories,
            bundle
        );
    }

    static String formatPlannerPromptForTest(
        String bundleMemory,
        String componentPriors,
        String stepScopedPriors,
        String targetRolePriors,
        String methodRolePriors,
        String targetRoleRationales,
        String methodRoleRationales,
        String targetRoleVerifiedRationales,
        String methodRoleVerifiedRationales,
        String targetRoleWinningMemories,
        String methodRoleWinningMemories,
        String targetRoleAvoidMemories,
        String methodRoleAvoidMemories,
        String citationCatalog,
        String clusterCitationCatalog,
        String structuredClusterMemory,
        String semanticMemory,
        String relevantMemory,
        String memory,
        String learned
    ) {
        return """
            Autonomous planner pass.
            Decide the next real in-world action for the companion without waiting for a player command.
            Prefer runtime-supported actions only. Do not output CHAT unless no safe executable action is justified.
            Use retrieval-bundle memory, rationale-linked memory priors, step-tested citation priors, step-target citation priors, step-method citation priors, step-target rationale priors, step-method rationale priors, explicit memory citation ids, semantic memory, similar past experience, recent telemetry, and learned demonstrations when relevant.
            Retrieval bundle memory: %s
            Rationale-linked memory priors: %s
            Step-tested citation priors: %s
            Step-target citation priors: %s
            Step-method citation priors: %s
            Step-target rationale priors: %s
            Step-method rationale priors: %s
            Step-target verified rationale priors: %s
            Step-method verified rationale priors: %s
            Step-target winner memories: %s
            Step-method winner memories: %s
            Step-target avoid memories: %s
            Step-method avoid memories: %s
            Memory citation catalog: %s
            If you rely on listed memories, return their exact ids in memory_citations.
            Persistent cluster citation catalog: %s
            If a persistent cluster matters, cite its exact retrieval_component id in memory_citations too.
            Structured persistent clusters: %s
            Semantic memory: %s
            Relevant past experience: %s
            Recent memory: %s
            Learned demonstrations: %s
            """.formatted(
                blankToDashForPrompt(bundleMemory),
                blankToDashForPrompt(componentPriors),
                blankToDashForPrompt(stepScopedPriors),
                blankToDashForPrompt(targetRolePriors),
                blankToDashForPrompt(methodRolePriors),
                blankToDashForPrompt(targetRoleRationales),
                blankToDashForPrompt(methodRoleRationales),
                blankToDashForPrompt(targetRoleVerifiedRationales),
                blankToDashForPrompt(methodRoleVerifiedRationales),
                blankToDashForPrompt(targetRoleWinningMemories),
                blankToDashForPrompt(methodRoleWinningMemories),
                blankToDashForPrompt(targetRoleAvoidMemories),
                blankToDashForPrompt(methodRoleAvoidMemories),
                blankToDashForPrompt(citationCatalog),
                blankToDashForPrompt(clusterCitationCatalog),
                blankToDashForPrompt(structuredClusterMemory),
                blankToDashForPrompt(semanticMemory),
                blankToDashForPrompt(relevantMemory),
                blankToDashForPrompt(memory),
                blankToDashForPrompt(learned)
            );
    }

    static String formatPlannerPromptForTest(
        String bundleMemory,
        String componentPriors,
        String citationCatalog,
        String semanticMemory,
        String relevantMemory,
        String memory,
        String learned
    ) {
        return formatPlannerPromptForTest(
            bundleMemory,
            componentPriors,
            "-",
            "-",
            "-",
            "-",
            "-",
            "-",
            "-",
            "-",
            "-",
            "-",
            "-",
            citationCatalog,
            "-",
            "-",
            semanticMemory,
            relevantMemory,
            memory,
            learned
        );
    }


    private static String formatMemoryCitationCatalog(CompanionMemoryStore.RetrievalBundle bundle) {
        if (bundle == null || bundle.components().isEmpty()) {
            return "-";
        }
        return bundle.components().stream()
            .limit(8)
            .map(component -> component.key() + " => " + describeRetrievalComponent(component))
            .reduce((left, right) -> left + " | " + right)
            .orElse("-");
    }

    private static String formatClusterCitationCatalog(CompanionMemoryStore.RetrievalBundle bundle) {
        if (bundle == null || bundle.components().isEmpty()) {
            return "-";
        }
        return bundle.components().stream()
            .filter(component -> "cluster".equals(component.type()))
            .limit(6)
            .map(component -> component.key() + " => " + describeClusterComponent(component))
            .reduce((left, right) -> left + " | " + right)
            .orElse("-");
    }

    private static String describeRetrievalComponent(CompanionMemoryStore.RetrievalComponent component) {
        if (component == null) {
            return "-";
        }
        if ("cluster".equals(component.type())) {
            return describeClusterComponent(component);
        }
        return component.type() + ":" + component.summary();
    }

    private static String describeClusterComponent(CompanionMemoryStore.RetrievalComponent component) {
        if (component == null) {
            return "cluster:-";
        }
        com.google.gson.JsonObject metadata = component.metadata();
        if (metadata == null || metadata.size() == 0) {
            return "cluster:" + component.summary();
        }
        return "cluster:id=" + readClusterMetadata(metadata, "id")
            + ", action=" + readClusterMetadata(metadata, "action")
            + ", target=" + readClusterMetadata(metadata, "target")
            + ", support=" + readClusterMetadata(metadata, "support")
            + ", danger=" + readClusterMetadata(metadata, "danger")
            + ", result=" + readClusterMetadata(metadata, "result");
    }

    private static String readClusterMetadata(com.google.gson.JsonObject metadata, String key) {
        if (metadata == null || key == null || key.isBlank() || !metadata.has(key) || metadata.get(key).isJsonNull()) {
            return "-";
        }
        String value = metadata.get(key).getAsString();
        return value == null || value.isBlank() ? "-" : value;
    }

    private static void recordClusterCitationTelemetry(
        CompanionEntity companion,
        java.util.List<CompanionMemoryStore.RetrievalComponent> reliedComponents,
        long gameTime
    ) {
        if (companion == null || reliedComponents == null || reliedComponents.isEmpty()) {
            return;
        }
        String reliedClusters = reliedComponents.stream()
            .filter(component -> "cluster".equals(component.type()))
            .map(component -> component.key() + "=>" + describeClusterComponent(component))
            .distinct()
            .reduce((left, right) -> left + " | " + right)
            .orElse("");
        if (!reliedClusters.isBlank()) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Planner relied on persistent clusters: " + reliedClusters,
                2,
                gameTime,
                companion.getBlockPos()
            );
        }
    }

    private static String describeActionClusterBinding(dev.aicompanion.mod.dialogue.ActionClusterBinding binding) {
        if (binding == null) {
            return "";
        }
        return "step=" + binding.step()
            + ", action=" + blankToDashForPrompt(binding.action())
            + ", cluster=" + blankToDashForPrompt(binding.clusterCitation())
            + ", cluster_evidence=" + blankToDashForPrompt(binding.clusterEvidenceCitation())
            + ", cluster_evidence_motif=" + blankToDashForPrompt(binding.clusterEvidenceMotifCitation())
            + ", cluster_role_history=" + blankToDashForPrompt(binding.clusterRoleHistoryCitation())
            + ", cluster_role_history_family=" + blankToDashForPrompt(binding.clusterRoleHistoryFamilyCitation())
            + ", cluster_role_history_family_group=" + blankToDashForPrompt(binding.clusterRoleHistoryFamilyGroupCitation())
            + ", cluster_role_history_family_group_competition=" + blankToDashForPrompt(binding.clusterRoleHistoryFamilyGroupCompetitionCitation())
            + ", cluster_role_history_family_group_trend=" + blankToDashForPrompt(binding.clusterRoleHistoryFamilyGroupTrendCitation())
            + ", cluster_role_reasoning_summary=" + blankToDashForPrompt(binding.clusterRoleReasoningSummaryCitation())
            + ", cluster_role_reasoning_summary_family=" + blankToDashForPrompt(binding.clusterRoleReasoningSummaryFamilyCitation())
            + ", cluster_role_reasoning_summary_family_group=" + blankToDashForPrompt(binding.clusterRoleReasoningSummaryFamilyGroupCitation())
            + ", cluster_role_reasoning_summary_family_trend=" + blankToDashForPrompt(binding.clusterRoleReasoningSummaryFamilyTrendCitation())
            + ", target_cluster=" + blankToDashForPrompt(binding.targetClusterCitation())
            + ", target_cluster_evidence=" + blankToDashForPrompt(binding.targetClusterEvidenceCitation())
            + ", target_cluster_evidence_motif=" + blankToDashForPrompt(binding.targetClusterEvidenceMotifCitation())
            + ", target_cluster_role_history=" + blankToDashForPrompt(binding.targetClusterRoleHistoryCitation())
            + ", target_cluster_role_history_family=" + blankToDashForPrompt(binding.targetClusterRoleHistoryFamilyCitation())
            + ", target_cluster_role_history_family_group=" + blankToDashForPrompt(binding.targetClusterRoleHistoryFamilyGroupCitation())
            + ", target_cluster_role_history_family_group_competition=" + blankToDashForPrompt(binding.targetClusterRoleHistoryFamilyGroupCompetitionCitation())
            + ", target_cluster_role_history_family_group_trend=" + blankToDashForPrompt(binding.targetClusterRoleHistoryFamilyGroupTrendCitation())
            + ", target_cluster_role_reasoning_summary=" + blankToDashForPrompt(binding.targetClusterRoleReasoningSummaryCitation())
            + ", target_cluster_role_reasoning_summary_family=" + blankToDashForPrompt(binding.targetClusterRoleReasoningSummaryFamilyCitation())
            + ", target_cluster_role_reasoning_summary_family_group=" + blankToDashForPrompt(binding.targetClusterRoleReasoningSummaryFamilyGroupCitation())
            + ", target_cluster_role_reasoning_summary_family_trend=" + blankToDashForPrompt(binding.targetClusterRoleReasoningSummaryFamilyTrendCitation())
            + ", method_cluster=" + blankToDashForPrompt(binding.methodClusterCitation())
            + ", method_cluster_evidence=" + blankToDashForPrompt(binding.methodClusterEvidenceCitation())
            + ", method_cluster_evidence_motif=" + blankToDashForPrompt(binding.methodClusterEvidenceMotifCitation())
            + ", method_cluster_role_history=" + blankToDashForPrompt(binding.methodClusterRoleHistoryCitation())
            + ", method_cluster_role_history_family=" + blankToDashForPrompt(binding.methodClusterRoleHistoryFamilyCitation())
            + ", method_cluster_role_history_family_group=" + blankToDashForPrompt(binding.methodClusterRoleHistoryFamilyGroupCitation())
            + ", method_cluster_role_history_family_group_competition=" + blankToDashForPrompt(binding.methodClusterRoleHistoryFamilyGroupCompetitionCitation())
            + ", method_cluster_role_history_family_group_trend=" + blankToDashForPrompt(binding.methodClusterRoleHistoryFamilyGroupTrendCitation())
            + ", method_cluster_role_reasoning_summary=" + blankToDashForPrompt(binding.methodClusterRoleReasoningSummaryCitation())
            + ", method_cluster_role_reasoning_summary_family=" + blankToDashForPrompt(binding.methodClusterRoleReasoningSummaryFamilyCitation())
            + ", method_cluster_role_reasoning_summary_family_group=" + blankToDashForPrompt(binding.methodClusterRoleReasoningSummaryFamilyGroupCitation())
            + ", method_cluster_role_reasoning_summary_family_trend=" + blankToDashForPrompt(binding.methodClusterRoleReasoningSummaryFamilyTrendCitation())
            + ", stop_cluster=" + blankToDashForPrompt(binding.stopClusterCitation())
            + ", stop_cluster_evidence=" + blankToDashForPrompt(binding.stopClusterEvidenceCitation())
            + ", stop_cluster_evidence_motif=" + blankToDashForPrompt(binding.stopClusterEvidenceMotifCitation())
            + ", stop_cluster_role_history=" + blankToDashForPrompt(binding.stopClusterRoleHistoryCitation())
            + ", stop_cluster_role_history_family=" + blankToDashForPrompt(binding.stopClusterRoleHistoryFamilyCitation())
            + ", stop_cluster_role_history_family_group=" + blankToDashForPrompt(binding.stopClusterRoleHistoryFamilyGroupCitation())
            + ", stop_cluster_role_history_family_group_competition=" + blankToDashForPrompt(binding.stopClusterRoleHistoryFamilyGroupCompetitionCitation())
            + ", stop_cluster_role_history_family_group_trend=" + blankToDashForPrompt(binding.stopClusterRoleHistoryFamilyGroupTrendCitation())
            + ", stop_cluster_role_reasoning_summary=" + blankToDashForPrompt(binding.stopClusterRoleReasoningSummaryCitation())
            + ", stop_cluster_role_reasoning_summary_family=" + blankToDashForPrompt(binding.stopClusterRoleReasoningSummaryFamilyCitation())
            + ", stop_cluster_role_reasoning_summary_family_group=" + blankToDashForPrompt(binding.stopClusterRoleReasoningSummaryFamilyGroupCitation())
            + ", stop_cluster_role_reasoning_summary_family_trend=" + blankToDashForPrompt(binding.stopClusterRoleReasoningSummaryFamilyTrendCitation());
    }

    private void reconcileTaskCompletion(CompanionEntity companion) {
        companion.getTaskQueue().peek().ifPresent(task -> {
            if (task.status() == TaskStatus.PENDING) {
                companion.getTaskQueue().markHeadActive(companion.getWorld().getTime());
                return;
            }
            if (task.status() != TaskStatus.ACTIVE) {
                return;
            }
            String failureReason = runtimeFailureReason(companion.getBehaviorSettings(), task);
            if (!failureReason.isBlank()) {
                companion.getTaskQueue().failHead(companion.getWorld().getTime(), failureReason);
                reflectOnTaskResult(companion, task, false, failureReason);
                companion.getBehaviorSettings().clearLastRuntimeResult();
                return;
            }
            if (isSatisfied(companion.getBehaviorSettings(), task)) {
                String detail = runtimeSuccessDetail(companion.getBehaviorSettings(), task).isBlank()
                    ? "runtime-cleared"
                    : runtimeSuccessDetail(companion.getBehaviorSettings(), task);
                companion.getTaskQueue().completeHead(companion.getWorld().getTime(), detail);
                reflectOnTaskResult(companion, task, true, detail);
                companion.getBehaviorSettings().clearLastRuntimeResult();
            }
        });
    }

    private boolean isSatisfied(CompanionBehaviorSettings settings, CompanionTask task) {
        Optional<RuntimeTaskResult> runtimeResult = runtimeResult(settings, task);
        if (runtimeResult.isPresent()) {
            return runtimeResult.get().success();
        }
        return isSatisfiedForAction(settings, task.actionId());
    }

    static boolean isSatisfiedForActionForTest(CompanionBehaviorSettings settings, String actionId) {
        return isSatisfiedForAction(settings, actionId);
    }

    static String runtimeFailureReasonForTest(CompanionBehaviorSettings settings, String actionId) {
        return runtimeFailureReason(settings, actionId);
    }

    static boolean hasStructuredRuntimeSuccessForTest(CompanionBehaviorSettings settings, String taskId, String actionId) {
        return settings.getLastRuntimeResult()
            .filter(result -> result.matches(taskId, actionId))
            .map(RuntimeTaskResult::success)
            .orElse(false);
    }

    static boolean hasStructuredRuntimeFailureForTest(CompanionBehaviorSettings settings, String taskId, String actionId) {
        return settings.getLastRuntimeResult()
            .filter(result -> result.matches(taskId, actionId))
            .map(result -> !result.success())
            .orElse(false);
    }

    private static boolean isSatisfiedForAction(CompanionBehaviorSettings settings, String actionId) {
        return switch (actionId) {
            case "FOLLOW_PLAYER" -> settings.getCurrentDirective() == dev.aicompanion.mod.behavior.CompanionDirective.FOLLOW_PLAYER;
            case "GUARD_AREA" -> settings.getCurrentDirective() == dev.aicompanion.mod.behavior.CompanionDirective.GUARD_AREA;
            case "PATROL_AREA" -> settings.getCurrentDirective() == dev.aicompanion.mod.behavior.CompanionDirective.PATROL_AREA;
            case "WAIT" -> settings.getCurrentDirective() == dev.aicompanion.mod.behavior.CompanionDirective.WAIT;
            case "OBSERVE_WORLD" -> settings.getCurrentDirective() == dev.aicompanion.mod.behavior.CompanionDirective.OBSERVE_WORLD;
            case "EXPLORE_AREA", "LEAD_WAY" -> settings.getRequestedExplorationTarget().isBlank()
                && settings.getCurrentDirective() != dev.aicompanion.mod.behavior.CompanionDirective.EXPLORE_AREA;
            case "COMBAT_SUPPORT" -> settings.getRequestedCombatTarget().isBlank()
                || settings.getCurrentDirective() != dev.aicompanion.mod.behavior.CompanionDirective.COMBAT_SUPPORT
                    && settings.getLastWorkCycleSummary().startsWith("combat:");
            case "RECOVER_TO_SAFETY" -> settings.getRequestedRecoveryMode().isBlank()
                || settings.getCurrentDirective() != dev.aicompanion.mod.behavior.CompanionDirective.SURVIVAL_RECOVER
                    && settings.getLastWorkCycleSummary().startsWith("survival_recover:");
            case "GATHER_RESOURCE" -> settings.getRequestedResource().isBlank()
                || settings.getCurrentDirective() != dev.aicompanion.mod.behavior.CompanionDirective.GATHER_RESOURCE;
            case "DELIVER_ITEMS_TO_PLAYER",
                "TAKE_ITEMS_FROM_PLAYER",
                "STORE_ITEMS_IN_CONTAINER",
                "RETRIEVE_ITEMS_FROM_CONTAINER",
                "EQUIP_ITEM",
                "DROP_ITEMS",
                "SORT_INVENTORY" -> settings.getRequestedInventoryAction().isBlank()
                    && settings.getCurrentDirective() != dev.aicompanion.mod.behavior.CompanionDirective.INVENTORY_ASSIST;
            case "CRAFT_RECIPE", "SMELT_ITEMS" -> settings.getRequestedCraftAction().isBlank();
            case "PREPARE_FARMLAND", "PLANT_CROPS", "HARVEST_RIPE_CROPS" -> settings.getRequestedFarmingAction().isBlank();
            case "FEED_ANIMALS", "BREED_ANIMALS", "SHEAR_SHEEP", "MILK_COW" -> settings.getRequestedAnimalAction().isBlank();
            case "OPEN_VILLAGER_TRADE" -> settings.getRequestedTradeAction().isBlank();
            case "TOGGLE_BLOCK", "RING_BELL", "PLAY_JUKEBOX" -> settings.getRequestedUtilityAction().isBlank();
            case "BUILD_STRUCTURE" -> settings.getRequestedBuild().isBlank()
                || settings.getCurrentDirective() != dev.aicompanion.mod.behavior.CompanionDirective.BUILD_STRUCTURE;
            case "DIG_TERRAIN" -> settings.getRequestedTerrainTask().isBlank()
                || settings.getCurrentDirective() != dev.aicompanion.mod.behavior.CompanionDirective.DIG_TERRAIN;
            default -> false;
        };
    }

    private static String runtimeSuccessDetail(CompanionBehaviorSettings settings, CompanionTask task) {
        return runtimeResult(settings, task)
            .filter(RuntimeTaskResult::success)
            .map(RuntimeTaskResult::detail)
            .orElse("");
    }

    private static String runtimeFailureReason(CompanionBehaviorSettings settings, CompanionTask task) {
        return runtimeResult(settings, task)
            .filter(result -> !result.success())
            .map(RuntimeTaskResult::detail)
            .orElseGet(() -> runtimeFailureReason(settings, task.actionId()));
    }

    private static Optional<RuntimeTaskResult> runtimeResult(CompanionBehaviorSettings settings, CompanionTask task) {
        return settings.getLastRuntimeResult().filter(result -> result.matches(task.id(), task.actionId()));
    }

    private static String runtimeFailureReason(CompanionBehaviorSettings settings, String actionId) {
        String summary = settings.getLastWorkCycleSummary();
        if (summary == null || summary.isBlank()) {
            return "";
        }
        boolean failed = switch (actionId) {
            case "EXPLORE_AREA", "LEAD_WAY" -> summary.startsWith("explore:failed:") || summary.startsWith("lead:failed:");
            case "COMBAT_SUPPORT" -> summary.startsWith("combat:abort");
            case "GATHER_RESOURCE" -> summary.startsWith("gather:failed");
            case "BUILD_STRUCTURE" -> summary.startsWith("build:failed");
            case "DIG_TERRAIN" -> summary.startsWith("dig:failed");
            case "DELIVER_ITEMS_TO_PLAYER", "STORE_ITEMS_IN_CONTAINER", "RETRIEVE_ITEMS_FROM_CONTAINER", "TAKE_ITEMS_FROM_PLAYER", "EQUIP_ITEM", "DROP_ITEMS", "SORT_INVENTORY" -> summary.startsWith("inventory:failed");
            case "CRAFT_RECIPE", "SMELT_ITEMS" -> summary.startsWith("craft:failed");
            case "PREPARE_FARMLAND", "PLANT_CROPS", "HARVEST_RIPE_CROPS" -> summary.startsWith("farm:failed");
            case "FEED_ANIMALS", "BREED_ANIMALS", "SHEAR_SHEEP", "MILK_COW" -> summary.startsWith("animal:failed");
            case "OPEN_VILLAGER_TRADE" -> summary.startsWith("trade:failed");
            case "TOGGLE_BLOCK", "RING_BELL", "PLAY_JUKEBOX" -> summary.startsWith("utility:failed");
            default -> false;
        };
        return failed ? summary : "";
    }

    static boolean shouldAllowPlannerAttemptForTest(
        boolean hasOwner,
        boolean firstContact,
        boolean hasActiveTarget,
        AutonomyLevel autonomy,
        int queueSize,
        boolean hasRecentPlayerCommandHold,
        long now,
        long lastAttemptTick
    ) {
        return shouldAllowPlannerAttempt(hasOwner, firstContact, hasActiveTarget, autonomy, queueSize, hasRecentPlayerCommandHold, now, lastAttemptTick);
    }

    private static boolean shouldAllowPlannerAttempt(
        boolean hasOwner,
        boolean firstContact,
        boolean hasActiveTarget,
        AutonomyLevel autonomy,
        int queueSize,
        boolean hasRecentPlayerCommandHold,
        long now,
        long lastAttemptTick
    ) {
        if (!hasOwner || firstContact || hasActiveTarget) {
            return false;
        }
        if (queueSize > 0 || hasRecentPlayerCommandHold) {
            return false;
        }
        long interval = autonomy == AutonomyLevel.INDEPENDENT ? INDEPENDENT_INTERVAL : BALANCED_INTERVAL;
        if (now - lastAttemptTick < interval) {
            return false;
        }
        return true;
    }

    private static String blankToDashForPrompt(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private record PlannerPromptPayload(String prompt, java.util.List<String> relevantMemories, CompanionMemoryStore.RetrievalBundle bundle) {
    }
}

