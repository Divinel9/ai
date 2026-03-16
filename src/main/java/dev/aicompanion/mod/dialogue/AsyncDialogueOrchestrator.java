package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class AsyncDialogueOrchestrator {
    private static final ExecutorService LLM_EXECUTOR = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ai-companion-llm");
        thread.setDaemon(true);
        return thread;
    });

    private static final String ACK_IN_FLIGHT = "아직 처리 중이야. 조금만 기다려줘.";
    private static final String ACK_STANDBY = "알겠어. 잠깐 대기할게.";
    private static final String ACK_APPLY = "알겠어. 바로 반영할게.";
    private static final String ACK_CHECK = "알겠어. 바로 볼게.";
    private static final String ACK_FOLLOW = "알겠어. 바로 갈게.";
    private static final String ACK_WAIT = "알겠어. 여기서 기다릴게.";
    private static final String ACK_COMBAT = "알겠어. 바로 처리할게.";
    private static final String ACK_GATHER = "알겠어. 바로 모아볼게.";
    private static final String ACK_BUILD = "알겠어. 바로 시작할게.";
    private static final String ACK_DIG = "알겠어. 바로 파볼게.";
    private static final String ACK_RECOVER = "알겠어. 바로 안전한 쪽으로 빠질게.";
    private static final String ACK_INVENTORY = "알겠어. 바로 정리해볼게.";
    private static final String ACK_STATUS = "알겠어. 바로 확인할게.";

    private final OpenAiDialogueModelClient modelClient;
    private final DialogueInterpreter heuristicAndRuleFallback;
    private final DialogueIntentExecutor intentExecutor;
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final ConcurrentMap<UUID, CompletableFuture<Optional<DialogueIntent>>> inFlightByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Long> latestAcceptedEpochByPlayer = new ConcurrentHashMap<>();
    private final AtomicLong requestEpoch = new AtomicLong();

    public AsyncDialogueOrchestrator() {
        this.modelClient = new OpenAiDialogueModelClient();
        this.heuristicAndRuleFallback = new NaturalLanguageInterpreter(
            new NoOpDialogueModelClient(),
            this.normalizer,
            new KoreanIntentHeuristics(),
            new RuleBasedDialogueInterpreter()
        );
        this.intentExecutor = new DialogueIntentExecutor(new DialogueStateUpdater(), new DynamicResponseGenerationAdapter());
    }

    public boolean tryHandle(CompanionEntity companion, ServerPlayerEntity player, String message, String source) {
        UUID playerId = player.getUuid();
        Optional<DialogueIntent> previewIntent = Optional.empty();
        CompletableFuture<Optional<DialogueIntent>> inFlight = this.inFlightByPlayer.get(playerId);
        if (shouldRejectWhileInFlight(inFlight)) {
            previewIntent = previewIntent(companion, player, message);
            if (shouldBypassInFlightRejection(previewIntent)) {
                this.inFlightByPlayer.remove(playerId, inFlight);
                acceptEpoch(playerId);
                LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-inflight-urgent-preview");
                LlmRuntimeDiagnostics.INSTANCE.recordInterpreterUsed("heuristic-preview");
                maybeSendImmediateAcknowledgement(companion, player, previewIntent, System.currentTimeMillis(), source);
                this.intentExecutor.execute(companion, player, message, previewIntent.orElseThrow());
                return true;
            }
            LlmRuntimeDiagnostics.INSTANCE.recordInFlightRejected();
            LlmRuntimeDiagnostics.INSTANCE.recordImmediateAcknowledgement(System.currentTimeMillis());
            sendQuickAcknowledgement(companion, player, ACK_IN_FLIGHT, true);
            return true;
        }

        Optional<OpenAiDialogueModelClient.PreparedRequest> prepared = this.modelClient.prepare(new DialogueContext(companion, player, message));
        if (prepared.isEmpty()) {
            return false;
        }

        if (previewIntent.isEmpty()) {
            previewIntent = previewIntent(companion, player, message);
        }
        long dispatchStartedAt = System.currentTimeMillis();
        CompletableFuture<Optional<DialogueIntent>> future = this.modelClient.interpretAsync(prepared.get(), LLM_EXECUTOR);
        CompletableFuture<Optional<DialogueIntent>> existing = this.inFlightByPlayer.putIfAbsent(playerId, future);
        if (shouldRejectWhileInFlight(existing)) {
            future.cancel(true);
            this.inFlightByPlayer.remove(playerId, future);
            if (shouldBypassInFlightRejection(previewIntent)) {
                this.inFlightByPlayer.remove(playerId, existing);
                acceptEpoch(playerId);
                LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-race-urgent-preview");
                LlmRuntimeDiagnostics.INSTANCE.recordInterpreterUsed("heuristic-preview");
                maybeSendImmediateAcknowledgement(companion, player, previewIntent, dispatchStartedAt, source);
                this.intentExecutor.execute(companion, player, message, previewIntent.orElseThrow());
                return true;
            }
            LlmRuntimeDiagnostics.INSTANCE.recordInFlightRejected();
            LlmRuntimeDiagnostics.INSTANCE.recordImmediateAcknowledgement(dispatchStartedAt);
            sendQuickAcknowledgement(companion, player, ACK_IN_FLIGHT, true);
            return true;
        }

        long acceptedEpoch = acceptEpoch(playerId);
        Optional<DialogueIntent> acceptedPreviewIntent = previewIntent;
        LlmRuntimeDiagnostics.INSTANCE.recordAsyncDispatch(dispatchStartedAt);
        maybeSendImmediateAcknowledgement(companion, player, acceptedPreviewIntent, dispatchStartedAt, source);
        future.whenComplete((intent, throwable) -> {
            this.inFlightByPlayer.remove(playerId, future);
            player.getServer().execute(() -> complete(companion, player, playerId, acceptedEpoch, message, acceptedPreviewIntent, intent == null ? Optional.empty() : intent, throwable, dispatchStartedAt));
        });
        return true;
    }

    private long acceptEpoch(UUID playerId) {
        long acceptedEpoch = this.requestEpoch.incrementAndGet();
        this.latestAcceptedEpochByPlayer.put(playerId, acceptedEpoch);
        return acceptedEpoch;
    }

    static boolean shouldRejectWhileInFlight(CompletableFuture<?> existing) {
        return existing != null && !existing.isDone();
    }

    static boolean shouldBypassInFlightRejection(Optional<DialogueIntent> previewIntent) {
        return previewIntent.filter(AsyncDialogueOrchestrator::isUrgentRecoveryIntent).isPresent();
    }

    static boolean isUrgentRecoveryIntent(DialogueIntent intent) {
        if (intent == null || intent.clarificationRequired() || intent.unsupportedReason().isPresent()) {
            return false;
        }
        if (!isActionableIntent(intent) || intent.confidence() < 0.78D) {
            return false;
        }
        return intent.intentFamily().filter("fluids_fire_hazards"::equals).isPresent()
            || intent.canonicalActions().contains("RECOVER_TO_SAFETY")
            || intent.plan().stream().anyMatch(step -> "RECOVER_TO_SAFETY".equals(step.action()));
    }

    static boolean isSupersededAcceptedEpoch(long acceptedEpoch, long latestAcceptedEpoch) {
        return acceptedEpoch < latestAcceptedEpoch;
    }

    private Optional<DialogueIntent> previewIntent(CompanionEntity companion, ServerPlayerEntity player, String message) {
        try {
            return Optional.of(this.heuristicAndRuleFallback.interpret(new DialogueContext(companion, player, message)));
        } catch (RuntimeException exception) {
            AiCompanionMod.LOGGER.debug("Failed to build immediate dialogue preview", exception);
            return Optional.empty();
        }
    }

    private void maybeSendImmediateAcknowledgement(
        CompanionEntity companion,
        ServerPlayerEntity player,
        Optional<DialogueIntent> previewIntent,
        long dispatchStartedAt,
        String source
    ) {
        String acknowledgement = previewIntent
            .filter(intent -> shouldSendImmediateAcknowledgement(intent, source))
            .map(AsyncDialogueOrchestrator::immediateAcknowledgement)
            .orElse("");
        if (acknowledgement.isBlank()) {
            return;
        }

        LlmRuntimeDiagnostics.INSTANCE.recordImmediateAcknowledgement(dispatchStartedAt);
        sendQuickAcknowledgement(companion, player, acknowledgement, true);
    }

    private void sendQuickAcknowledgement(CompanionEntity companion, ServerPlayerEntity player, String acknowledgement, boolean lowLatencyPreferred) {
        if (acknowledgement == null || acknowledgement.isBlank()) {
            return;
        }
        boolean subtitleRepliesEnabled = companion.getBehaviorSettings().isSubtitleRepliesEnabled();
        boolean voiceRepliesEnabled = companion.getBehaviorSettings().isVoiceRepliesEnabled();
        if (shouldSendSubtitleImmediateAcknowledgement(subtitleRepliesEnabled, acknowledgement)) {
            player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + acknowledgement), false);
            return;
        }
        if (shouldSendVoiceImmediateAcknowledgement(voiceRepliesEnabled, subtitleRepliesEnabled, acknowledgement)) {
            AiCompanionMod.VOICE_SYSTEM.queueReply(companion, player, acknowledgement, lowLatencyPreferred);
        }
    }

    static boolean shouldSendImmediateAcknowledgement(DialogueIntent intent, String source) {
        if (!shouldSendImmediateAcknowledgement(intent)) {
            return false;
        }
        return shouldAllowImmediateAcknowledgementForSource(source);
    }

    static boolean shouldAllowImmediateAcknowledgementForSource(String source) {
        return source != null && source.equalsIgnoreCase("voice");
    }

    static boolean shouldSendSubtitleImmediateAcknowledgement(boolean subtitleRepliesEnabled, String acknowledgement) {
        return subtitleRepliesEnabled
            && acknowledgement != null
            && !acknowledgement.isBlank();
    }

    static boolean shouldSendVoiceImmediateAcknowledgement(boolean voiceRepliesEnabled, boolean subtitleRepliesEnabled, String acknowledgement) {
        return voiceRepliesEnabled
            && !subtitleRepliesEnabled
            && acknowledgement != null
            && !acknowledgement.isBlank();
    }

    private void complete(
        CompanionEntity companion,
        ServerPlayerEntity player,
        UUID playerId,
        long acceptedEpoch,
        String message,
        Optional<DialogueIntent> previewIntent,
        Optional<DialogueIntent> intent,
        Throwable throwable,
        long dispatchStartedAt
    ) {
        long latestAcceptedEpoch = this.latestAcceptedEpochByPlayer.getOrDefault(playerId, acceptedEpoch);
        if (isSupersededAcceptedEpoch(acceptedEpoch, latestAcceptedEpoch)) {
            AiCompanionMod.LOGGER.info(
                "Ignoring stale async dialogue result after a newer accepted survival action. player={}, acceptedEpoch={}, latestAcceptedEpoch={}",
                player.getName().getString(),
                acceptedEpoch,
                latestAcceptedEpoch
            );
            return;
        }
        if (player.isRemoved() || companion.isRemoved() || !companion.isAlive()) {
            return;
        }
        if (CompanionLocator.findOwnedCompanion(player) != companion) {
            return;
        }
        LlmRuntimeDiagnostics.INSTANCE.recordAsyncCompletion(dispatchStartedAt);

        if (throwable != null) {
            AiCompanionMod.LOGGER.warn("Async dialogue completion failed, falling back", throwable);
        }

        DialogueIntent resolved;
        if (intent.isPresent()) {
            DialogueIntent openAiIntent = intent.get();
            AiCompanionMod.LOGGER.info(
                "OpenAI parsed intent: type={}, confidence={}, replyPresent={}, plan={}, rationale={}, modelLatencyMs={}, endToEndLatencyMs= {}",
                openAiIntent.type(),
                openAiIntent.confidence(),
                openAiIntent.generatedReply().isPresent(),
                openAiIntent.planSummary(),
                openAiIntent.rationale(),
                LlmRuntimeDiagnostics.INSTANCE.lastModelLatencyMillis(),
                LlmRuntimeDiagnostics.INSTANCE.lastEndToEndLatencyMillis()
            );
            if (previewIntent.filter(preview -> shouldPreferPreviewIntent(preview, openAiIntent)).isPresent()) {
                DialogueIntent preview = previewIntent.get();
                AiCompanionMod.LOGGER.info(
                    "OpenAI result was weaker than the actionable heuristic preview; preserving preview. previewPlan={}, openAiPlan={}, message={}",
                    preview.planSummary(),
                    openAiIntent.planSummary(),
                    message
                );
                LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-weaker-than-heuristic-preview");
                LlmRuntimeDiagnostics.INSTANCE.recordInterpreterUsed("heuristic-preview");
                resolved = preview;
            } else if (shouldFallbackFromOpenAiResult(openAiIntent, message)) {
                AiCompanionMod.LOGGER.info("OpenAI result was too weak for actionable input; falling back to heuristic/rule path. message={}", message);
                LlmRuntimeDiagnostics.INSTANCE.recordFallback("openai-weak-conversation-result");
                resolved = this.heuristicAndRuleFallback.interpret(new DialogueContext(companion, player, message));
            } else {
                LlmRuntimeDiagnostics.INSTANCE.recordInterpreterUsed("openai");
                resolved = openAiIntent;
            }
        } else {
            resolved = this.heuristicAndRuleFallback.interpret(new DialogueContext(companion, player, message));
        }

        this.intentExecutor.execute(companion, player, message, resolved);
    }

    private boolean shouldFallbackFromOpenAiResult(DialogueIntent intent, String originalMessage) {
        if (intent.type() != DialogueIntentType.FREEFORM_CONVERSATION) {
            return false;
        }
        if (intent.generatedReply().isPresent()) {
            return false;
        }
        boolean onlyChatPlan = intent.plan().isEmpty()
            || intent.plan().stream().allMatch(step -> "CHAT".equals(step.action()));
        if (!onlyChatPlan) {
            return false;
        }
        String normalized = this.normalizer.normalize(originalMessage);
        boolean compactActionLike = normalized.length() <= 16;
        return compactActionLike && intent.confidence() < 0.45D;
    }


    static boolean shouldPreferPreviewIntent(DialogueIntent previewIntent, DialogueIntent resolvedIntent) {
        if (previewIntent == null || resolvedIntent == null) {
            return false;
        }
        if (previewIntent.clarificationRequired() || previewIntent.unsupportedReason().isPresent()) {
            return false;
        }
        if (!isActionableIntent(previewIntent) || isReadOnlyReport(previewIntent)) {
            return false;
        }
        if (resolvedIntent.clarificationRequired() || resolvedIntent.unsupportedReason().isPresent()) {
            return true;
        }
        if (!isActionableIntent(resolvedIntent) || isReadOnlyReport(resolvedIntent)) {
            return true;
        }

        String previewAction = primaryAction(previewIntent);
        String resolvedAction = primaryAction(resolvedIntent);
        if (previewAction.isBlank()) {
            return false;
        }
        if (isStrongWorldAction(previewAction) && isGenericMovementAction(resolvedAction) && !previewAction.equals(resolvedAction)) {
            return true;
        }
        if (hasMeaningfulTargeting(previewIntent) && !hasMeaningfulTargeting(resolvedIntent) && !previewAction.equals(resolvedAction)) {
            return true;
        }
        return previewIntent.intentFamily().filter("protection_combat"::equals).isPresent()
            && !resolvedIntent.intentFamily().filter("protection_combat"::equals).isPresent();
    }

    private static String primaryAction(DialogueIntent intent) {
        return intent.canonicalActions().stream()
            .filter(action -> action != null && !action.isBlank() && !"CHAT".equals(action))
            .findFirst()
            .or(() -> intent.plan().stream().map(DialoguePlanStep::action).filter(action -> action != null && !action.isBlank() && !"CHAT".equals(action)).findFirst())
            .or(() -> intent.directive().map(Enum::name))
            .orElse("");
    }

    private static boolean isStrongWorldAction(String action) {
        return !action.isBlank()
            && !"CHAT".equals(action)
            && !"FOLLOW_PLAYER".equals(action)
            && !"WAIT".equals(action)
            && !action.startsWith("REPORT_")
            && !action.startsWith("PAUSE_")
            && !action.startsWith("RESUME_")
            && !"ENTER_STANDBY_MODE".equals(action)
            && !"SET_VOICE_POLICY".equals(action)
            && !"SET_SUBTITLE_POLICY".equals(action);
    }

    private static boolean isGenericMovementAction(String action) {
        return action.isBlank() || "FOLLOW_PLAYER".equals(action) || "WAIT".equals(action) || "CHAT".equals(action);
    }

    private static boolean hasMeaningfulTargeting(DialogueIntent intent) {
        if (intent.gatherTarget().isPresent() || intent.buildTarget().isPresent() || intent.terrainTarget().isPresent()) {
            return true;
        }
        return intent.slots().has("entity_target")
            || intent.slots().has("entity_filter")
            || intent.slots().has("item_target")
            || intent.slots().has("block_target")
            || intent.slots().has("crop_target")
            || intent.slots().has("recipe_target")
            || intent.slots().has("container_target")
            || intent.slots().has("distance_blocks")
            || intent.slots().has("radius_blocks")
            || intent.slots().has("anchor_scope");
    }

    static boolean shouldSendImmediateAcknowledgement(DialogueIntent intent) {
        if (intent == null || intent.clarificationRequired() || intent.unsupportedReason().isPresent()) {
            return false;
        }
        if (isReadOnlyReport(intent)) {
            return false;
        }
        if (intent.confidence() < 0.72D) {
            return false;
        }
        return isActionableIntent(intent);
    }

    static String immediateAcknowledgement(DialogueIntent intent) {
        if (!shouldSendImmediateAcknowledgement(intent)) {
            return "";
        }
        String family = intent.intentFamily().orElse("");
        if ("system_voice_task_control".equals(family)) {
            return switch (intent.subaction().orElse("")) {
                case "despawn_or_standby" -> ACK_STANDBY;
                case "cancel_task", "pause_resume", "voice_policy" -> ACK_APPLY;
                default -> ACK_CHECK;
            };
        }
        if ("movement_follow".equals(family)) {
            return ACK_FOLLOW;
        }
        if ("movement_wait".equals(family)) {
            return ACK_WAIT;
        }
        if ("protection_combat".equals(family) || intent.canonicalActions().contains("COMBAT_SUPPORT")) {
            return ACK_COMBAT;
        }
        if ("fluids_fire_hazards".equals(family) || intent.canonicalActions().contains("RECOVER_TO_SAFETY")) {
            return ACK_RECOVER;
        }
        if ("resource_collection".equals(family) || intent.canonicalActions().contains("GATHER_RESOURCE")) {
            return ACK_GATHER;
        }
        if ("construction_build".equals(family) || intent.canonicalActions().contains("BUILD_STRUCTURE")) {
            return ACK_BUILD;
        }
        if ("terrain_modification".equals(family) || intent.canonicalActions().contains("DIG_TERRAIN")) {
            return ACK_DIG;
        }
        if ("inventory_management".equals(family)) {
            return ACK_INVENTORY;
        }
        return switch (intent.type()) {
            case FOLLOW -> ACK_FOLLOW;
            case WAIT -> ACK_WAIT;
            case COMBAT -> ACK_COMBAT;
            case GATHER -> ACK_GATHER;
            case BUILD -> ACK_BUILD;
            case DIG -> ACK_DIG;
            case INVENTORY -> ACK_INVENTORY;
            case STATUS, OBSERVE_LEARN -> ACK_STATUS;
            case BEHAVIOR_TUNING, TALKATIVENESS_CHANGE, ASK_BEFORE_BUILDING, TEACH_MODE, TALK, FREEFORM_CONVERSATION -> ACK_APPLY;
        };
    }

    private static boolean isActionableIntent(DialogueIntent intent) {
        if (intent.type() != DialogueIntentType.FREEFORM_CONVERSATION) {
            return true;
        }
        if (!intent.canonicalActions().isEmpty() && intent.canonicalActions().stream().anyMatch(action -> !"CHAT".equals(action))) {
            return true;
        }
        if (intent.plan().stream().anyMatch(step -> !"CHAT".equals(step.action()))) {
            return true;
        }
        return intent.intentFamily()
            .filter(family -> !"conversation_social".equals(family) && !"observation_reporting".equals(family))
            .isPresent();
    }

    private static boolean isReadOnlyReport(DialogueIntent intent) {
        if (intent.intentFamily().filter("observation_reporting"::equals).isPresent()
            && intent.subaction().filter(subaction -> subaction.equals("status_report") || subaction.equals("inventory_report")).isPresent()) {
            return true;
        }
        return intent.intentFamily().filter("system_voice_task_control"::equals).isPresent()
            && intent.subaction().filter(subaction -> subaction.equals("show_task_queue") || subaction.equals("diagnostics")).isPresent();
    }
}
