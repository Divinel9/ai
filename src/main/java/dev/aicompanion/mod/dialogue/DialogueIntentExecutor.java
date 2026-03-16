package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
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

    public DialogueIntentExecutor(DialogueStateUpdater stateUpdater, ResponseGenerationAdapter responseGenerator) {
        this.stateUpdater = stateUpdater;
        this.responseGenerator = responseGenerator;
    }

    public void execute(CompanionEntity companion, ServerPlayerEntity player, String message, DialogueIntent intent) {
        LlmRuntimeDiagnostics.INSTANCE.recordParsedIntent(intent);

        companion.getHabitAnalyzer().recordCommand();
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
        }

        String reply = this.responseGenerator.generateReply(companion, player, intent);
        if (!reply.isBlank()) {
            companion.getBehaviorSettings().setLastDialogueReply(reply);
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Recent companion reply: " + reply,
                1,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            if (companion.getBehaviorSettings().isVoiceRepliesEnabled() && shouldQueueVoiceReply(intent, reply)) {
                AiCompanionMod.VOICE_SYSTEM.queueReply(companion, player, reply, shouldPreferLowLatencyVoice(intent, reply));
            }
            if (companion.getBehaviorSettings().isSubtitleRepliesEnabled()) {
                player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + reply), false);
            }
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
}
