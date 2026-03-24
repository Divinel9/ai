package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.confidence.MasteryStatusEmitter;
import dev.aicompanion.mod.util.StatusCodeBuilder;
import dev.aicompanion.mod.ai.confidence.MasteryTracker;
import dev.aicompanion.mod.ai.emotion.EmotionStatusEmitter;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.CompanionMemoryStore;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.PlayerFeedbackLearning;
import dev.aicompanion.mod.memory.PlayerFeedbackSignal;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class DialogueIntentExecutor {
    private static final int MAX_VOICE_REPLY_LENGTH = 96;

    private final DialogueStateUpdater stateUpdater;
    private final ResponseGenerationAdapter responseGenerator;
    private final CompanionMemoryStore memoryStore = new CompanionMemoryStore();
    private final SentimentParser sentimentParser = new SentimentParser();
    private final EmotionStatusEmitter emotionStatusEmitter = new EmotionStatusEmitter();
    private final MasteryStatusEmitter masteryStatusEmitter = new MasteryStatusEmitter();

    public DialogueIntentExecutor(DialogueStateUpdater stateUpdater, ResponseGenerationAdapter responseGenerator) {
        this.stateUpdater = stateUpdater;
        this.responseGenerator = responseGenerator;
    }

    public void execute(CompanionEntity companion, ServerPlayerEntity player, String message, DialogueIntent intent) {
        LlmRuntimeDiagnostics.INSTANCE.recordParsedIntent(intent);
        if (companion.getCompanionBrain() != null) {
            companion.getCompanionBrain().getSelfVerifier().observePlayerMessage(companion, player, message);
        }

        companion.getHabitAnalyzer().recordCommand();
        companion.getRelationshipStatsTracker().recordConversation();
        companion.getBehaviorSettings().markRecentPlayerCommand(companion.getWorld().getTime(), 0L);
        companion.getPlayerPreferenceModel().observeIntent(intent);
        companion.getMemorySystem().record(
            MemoryEventType.COMMAND,
            message
                + " | intent=" + intent.type().name()
                + " | family=" + intent.intentFamily().orElse("-")
                + " | subaction=" + intent.subaction().orElse("-")
                + " | plan=" + intent.planSummary(),
            intent.type() == DialogueIntentType.FREEFORM_CONVERSATION ? 3 : 6,
            companion.getWorld().getTime(),
            player.getBlockPos()
        );

        AiCompanionMod.LOGGER.info(
            "Executor dispatch: player={}, interpreter={}, intent={}, family={}, subaction={}, clarification={}, unsupported={}, plan={}",
            player.getName().getString(),
            LlmRuntimeDiagnostics.INSTANCE.lastInterpreterUsed(),
            intent.type().name(),
            intent.intentFamily().orElse("-"),
            intent.subaction().orElse("-"),
            intent.clarificationRequired(),
            intent.unsupportedReason().orElse("-"),
            intent.planSummary()
        );

        recordDialogueLearningSignals(companion, player, intent);
        applySentimentSignals(companion, player, message);
        boolean changed = this.stateUpdater.apply(companion, intent);
        AiCompanionMod.LOGGER.info(
            "Executor result: player={}, changed={}, directive={}, gatherTarget={}, buildTarget={}, talkativeness={}, autonomy={}, aggression={}",
            player.getName().getString(),
            changed,
            companion.getBehaviorSettings().getCurrentDirective().name(),
            blankToDash(companion.getBehaviorSettings().getRequestedResource()),
            blankToDash(companion.getBehaviorSettings().getRequestedBuild()),
            companion.getBehaviorSettings().getTalkativeness().name(),
            companion.getBehaviorSettings().getAutonomy().name(),
            companion.getBehaviorSettings().getAggression().name()
        );
        if (changed) {
            companion.getRelationshipState().onCommandAccepted();
            companion.recordPersonalityExperience("command", companion.getWorld().getTime());
            String masteryAction = intent.subaction().orElse(intent.type().name().toLowerCase(java.util.Locale.ROOT));
            MasteryTracker.MasteryLevel beforeLevel = companion.getMasteryTracker().getLevel(masteryAction);
            companion.getMasteryTracker().recordAction(masteryAction);
            MasteryTracker.MasteryLevel afterLevel = companion.getMasteryTracker().getLevel(masteryAction);
            if (intent.teachMode().orElse(false)) {
                companion.getRelationshipState().onTeachModeEnabled();
            }
            companion.getMemorySystem().record(
                MemoryEventType.RELATIONSHIP_CHANGE,
                "Player request updated the companion behavior state",
                2,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            if (afterLevel != beforeLevel) {
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    this.masteryStatusEmitter.emitMasteryLevelUp(masteryAction, afterLevel),
                    1,
                    companion.getWorld().getTime(),
                    companion.getBlockPos()
                );
            }
        }

        String reply = this.responseGenerator.generateReply(companion, player, intent);
        reply = companion.getCompanionBrain().getDialogueSkillEvolutionManager().optimizeReply(
            companion,
            player,
            message,
            intent,
            reply,
            companion.getWorld().getTime()
        );
        if (!reply.isBlank() && !StatusCodeBuilder.isStatusCode(reply)) {
            companion.getBehaviorSettings().setLastDialogueReply(reply);
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Recent companion reply: " + reply,
                1,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            if (companion.getBehaviorSettings().isVoiceRepliesEnabled() && shouldQueueVoiceReply(intent, reply)) {
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    this.emotionStatusEmitter.emitSpeakTrigger(companion.getEmotionController().getCurrent()),
                    1,
                    companion.getWorld().getTime(),
                    companion.getBlockPos()
                );
                AiCompanionMod.VOICE_SYSTEM.queueReply(
                    companion,
                    player,
                    reply,
                    shouldPreferLowLatencyVoice(intent, reply),
                    EmotionToneMapper.toVoiceEmotionTone(resolveEmotionTone(companion)),
                    companion.getEmotionController().getCurrent()
                );
            }
            companion.getCompanionBrain().getDialogueSkillEvolutionManager().observeDialogueTurn(
                companion,
                player,
                message,
                intent,
                reply,
                companion.getWorld().getTime()
            );
            if (companion.getBehaviorSettings().isSubtitleRepliesEnabled()
                    && !dev.aicompanion.mod.util.StatusCodeBuilder.isStatusCode(reply)) {
                AiCompanionMod.LOGGER.info("[SPEECH-DELIVERY] Sending LLM speech to player: '{}'", reply);
                player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + reply), false);
            }
        }
        if (companion.getCompanionBrain() != null) {
            companion.getCompanionBrain().getSelfVerifier().recordDialogueOutcome(
                companion,
                companion.getCompanionBrain().getDialogueSkillLibrary(),
                player,
                message,
                reply,
                intent
            );
            companion.getCompanionBrain().getCodeGenerator().triggerForIntent(
                companion,
                companion.getCompanionBrain().getDialogueSkillLibrary(),
                intent,
                message
            );
        }
    }

    private void recordDialogueLearningSignals(CompanionEntity companion, ServerPlayerEntity player, DialogueIntent intent) {
        long gameTime = companion.getWorld().getTime();
        if (intent.clarificationRequired()) {
            companion.getMemorySystem().record(
                MemoryEventType.PLAYER_ACTION,
                "Dialogue friction: clarification required for " + intent.intentFamily().orElse("general"),
                3,
                gameTime,
                player.getBlockPos()
            );
        }
        intent.unsupportedReason().ifPresent(reason ->
            companion.getMemorySystem().record(
                MemoryEventType.PLAYER_ACTION,
                "Dialogue friction: unsupported request for " + intent.intentFamily().orElse("general") + " reason=" + reason,
                3,
                gameTime,
                player.getBlockPos()
            )
        );
        if (intent.clarificationRequired() || intent.unsupportedReason().isPresent() || isReadOnlyReportIntent(intent) || !isStrategyChangeIntent(intent)) {
            return;
        }
        String requestedKey = PlayerFeedbackLearning.feedbackKeyFor(intent);
        companion.getTaskQueue().peek().ifPresentOrElse(activeTask -> {
            String activeKey = PlayerFeedbackLearning.feedbackKeyFor(activeTask);
            if (activeKey.isBlank() || requestedKey.isBlank()) {
                return;
            }
            if (activeKey.equals(requestedKey)) {
                this.memoryStore.recordPlayerFeedback(companion, activeTask, PlayerFeedbackSignal.AFFIRMED, gameTime, player.getBlockPos());
                companion.getPlayerPreferenceModel().recordTaskOutcome(activeTask, true);
                companion.getRelationshipState().onTaskResumed();
                companion.getMemorySystem().record(
                    MemoryEventType.EVALUATION,
                    "Player reaffirmed strategy: target=" + activeKey,
                    2,
                    gameTime,
                    player.getBlockPos()
                );
                return;
            }
            this.memoryStore.recordPlayerFeedback(companion, activeTask, PlayerFeedbackSignal.REINSTRUCTED, gameTime, player.getBlockPos());
            companion.getPlayerPreferenceModel().recordTaskOutcome(activeTask, false);
            companion.getRelationshipState().onTaskInterrupted();
            companion.getMemorySystem().record(
                MemoryEventType.EVALUATION,
                "Player redirected strategy: from=" + activeKey + ", to=" + requestedKey,
                4,
                gameTime,
                player.getBlockPos()
            );
        }, () -> {
            if (requestedKey.isBlank()) {
                return;
            }
            companion.getPostTaskSatisfactionTracker().findRecentSuccessfulTask(requestedKey, gameTime, 2400L).ifPresent(completedTask -> {
                this.memoryStore.recordPlayerFeedback(companion, completedTask, PlayerFeedbackSignal.AFFIRMED, gameTime, player.getBlockPos());
                companion.getPlayerPreferenceModel().recordTaskOutcome(completedTask, true);
                companion.getRelationshipState().onTaskResumed();
                companion.getMemorySystem().record(
                    MemoryEventType.EVALUATION,
                    "Player reused completed strategy: target=" + requestedKey,
                    2,
                    gameTime,
                    player.getBlockPos()
                );
            });
        });
    }

    private void applySentimentSignals(CompanionEntity companion, ServerPlayerEntity player, String message) {
        if (companion == null || player == null || message == null || message.isBlank()) {
            return;
        }
        long gameTime = companion.getWorld().getTime();
        String normalized = message.trim();
        EmotionState sentimentEmotion = resolveSentimentEmotion(normalized, companion.getRelationshipState().trust());
        if (sentimentEmotion != EmotionState.CALM) {
            companion.getEmotionController().forceEmotion(sentimentEmotion, sentimentEmotion.getDurationTicks());
        }
        if (PraiseDetector.isPraise(normalized) || this.sentimentParser.parsePraise(normalized) > 0.0D) {
            companion.getRelationshipState().onPlayerPraise();
            companion.getConfidenceTracker().recordSuccess();
            companion.getCompanionBrain().getAutoCurriculum().onPlayerFeedback(companion, normalized);
            companion.getMemorySystem().record(
                MemoryEventType.RELATIONSHIP_CHANGE,
                "dialogue:sentiment:praise",
                2,
                gameTime,
                player.getBlockPos()
            );
        }
        if (CriticismDetector.isCriticism(normalized) || this.sentimentParser.parseCriticism(normalized) > 0.0D) {
            companion.getRelationshipState().onPlayerCriticism();
            companion.getConfidenceTracker().recordFailure();
            companion.getCompanionBrain().getAutoCurriculum().onPlayerFeedback(companion, normalized);
            companion.getMemorySystem().record(
                MemoryEventType.RELATIONSHIP_CHANGE,
                "dialogue:sentiment:criticism",
                3,
                gameTime,
                player.getBlockPos()
            );
        }
        if (this.sentimentParser.parseGratitude(normalized) > 0) {
            companion.getRelationshipState().addCooperation(this.sentimentParser.parseGratitude(normalized));
            companion.getMemorySystem().record(
                MemoryEventType.RELATIONSHIP_CHANGE,
                "dialogue:sentiment:gratitude",
                2,
                gameTime,
                player.getBlockPos()
            );
        }
        if (this.sentimentParser.parseApology(normalized)) {
            companion.getRelationshipState().onTaskResumed();
            companion.getMemorySystem().record(
                MemoryEventType.RELATIONSHIP_CHANGE,
                "dialogue:sentiment:apology",
                1,
                gameTime,
                player.getBlockPos()
            );
        }
    }

    static EmotionState resolveSentimentEmotionForTest(String message) {
        return resolveSentimentEmotion(message, 0);
    }

    static String speakTriggerStatusForTest(EmotionState state) {
        return new EmotionStatusEmitter().emitSpeakTrigger(state);
    }

    static String masteryLevelUpStatusForTest(String actionType, MasteryTracker.MasteryLevel newLevel) {
        return new MasteryStatusEmitter().emitMasteryLevelUp(actionType, newLevel);
    }

    private static EmotionState resolveSentimentEmotion(String message, int trustLevel) {
        if (message == null || message.isBlank()) {
            return EmotionState.CALM;
        }
        String normalized = message.trim();
        if (PraiseDetector.isPraise(normalized)) {
            return PraiseDetector.onPraiseDetected(EmotionState.CALM);
        }
        if (CriticismDetector.isCriticism(normalized)) {
            return CriticismDetector.onCriticismDetected(EmotionState.CALM, trustLevel);
        }
        return EmotionState.CALM;
    }

    private static boolean isStrategyChangeIntent(DialogueIntent intent) {
        if (intent == null) {
            return false;
        }
        if (!intent.canonicalActions().isEmpty() && intent.canonicalActions().stream().anyMatch(action -> !"CHAT".equals(action))) {
            return true;
        }
        if (intent.plan().stream().anyMatch(step -> !"CHAT".equals(step.action()))) {
            return true;
        }
        return intent.directive().isPresent()
            || intent.intentFamily().filter(family -> !"conversation_social".equals(family) && !"observation_reporting".equals(family)).isPresent();
    }

    static boolean shouldQueueVoiceReply(DialogueIntent intent, String reply) {
        if (reply == null || reply.isBlank()) {
            return false;
        }
        if (reply.length() > MAX_VOICE_REPLY_LENGTH && isReadOnlyReportIntent(intent)) {
            return false;
        }
        if (isReadOnlyReportIntent(intent)) {
            return false;
        }
        return true;
    }

    static boolean shouldPreferLowLatencyVoice(DialogueIntent intent, String reply) {
        if (!shouldQueueVoiceReply(intent, reply)) {
            return false;
        }
        if (reply == null || reply.length() > MAX_VOICE_REPLY_LENGTH) {
            return false;
        }
        if (intent == null) {
            return false;
        }
        if (isConversationalOnlyIntent(intent)) {
            return false;
        }
        return true;
    }

    private static boolean isConversationalOnlyIntent(DialogueIntent intent) {
        if (intent == null) {
            return true;
        }
        if (!intent.canonicalActions().isEmpty() && intent.canonicalActions().stream().anyMatch(action -> !"CHAT".equals(action))) {
            return false;
        }
        if (intent.intentFamily().filter(family -> !"conversation_social".equals(family)).isPresent()) {
            return false;
        }
        return intent.type() == DialogueIntentType.FREEFORM_CONVERSATION || intent.type() == DialogueIntentType.TALK;
    }

    private static boolean isReadOnlyReportIntent(DialogueIntent intent) {
        if (intent == null) {
            return false;
        }
        if (intent.intentFamily().filter("observation_reporting"::equals).isPresent()) {
            return true;
        }
        return intent.intentFamily().filter("system_voice_task_control"::equals).isPresent()
            && intent.subaction().filter(subaction -> subaction.equals("show_task_queue") || subaction.equals("diagnostics")).isPresent();
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String resolveEmotionTone(CompanionEntity companion) {
        EmotionState state = companion == null ? EmotionState.CALM : companion.getEmotionController().getCurrent();
        return EmotionToneMapper.getTone(state);
    }

    static dev.aicompanion.mod.voice.TtsPriorityContext voicePriorityContext(DialogueIntent intent, String reply) {
        if (intent == null) {
            return dev.aicompanion.mod.voice.TtsPriorityContext.NORMAL;
        }
        String family = intent.intentFamily().orElse("");
        if ("protection_combat".equals(family) || intent.type() == DialogueIntentType.COMBAT) {
            return dev.aicompanion.mod.voice.TtsPriorityContext.COMBAT;
        }
        if ("fluids_fire_hazards".equals(family)) {
            return dev.aicompanion.mod.voice.TtsPriorityContext.ALERT;
        }
        if ("conversation_social".equals(family)) {
            return dev.aicompanion.mod.voice.TtsPriorityContext.CASUAL;
        }
        return dev.aicompanion.mod.voice.TtsPriorityContext.NORMAL;
    }

    static boolean shouldApplyPraiseForTest(String message) {
        return PraiseDetector.isPraise(message) || new SentimentParser().parsePraise(message) > 0.0D;
    }

    static boolean shouldApplyCriticismForTest(String message) {
        return CriticismDetector.isCriticism(message) || new SentimentParser().parseCriticism(message) > 0.0D;
    }
}
