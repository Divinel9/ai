package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.relationship.NicknameGenerator;
import dev.aicompanion.mod.dialogue.skill.PlayerTeachingDetector;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.util.StatusCodeBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class IntentDrivenDialogueSystem implements DialogueSystem {
    private final DialogueManager dialogueManager;
    private final DialogueSystemIntegrator dialogueSystemIntegrator = new DialogueSystemIntegrator();
    private final TeachingAcknowledger teachingAcknowledger = new TeachingAcknowledger();
    private final PlayerTeachingDetector playerTeachingDetector = new PlayerTeachingDetector();
    private final TeachingApplicator teachingApplicator = new TeachingApplicator();
    private final PreciseAnswerGenerator preciseAnswerGenerator = new PreciseAnswerGenerator();
    private final PlayerConversationHistory conversationHistory = new PlayerConversationHistory();
    private final ContextResolver contextResolver = new ContextResolver();
    private long lastLocationMemoryCheckTick = Long.MIN_VALUE;
    private static final long LOCATION_MEMORY_CHECK_INTERVAL = 6000L;

    public IntentDrivenDialogueSystem(DialogueInterpreter interpreter, DialogueStateUpdater stateUpdater, ResponseGenerationAdapter responseGenerator) {
        this.dialogueManager = new DialogueManager(interpreter, new DialogueIntentExecutor(stateUpdater, responseGenerator));
    }

    @Override
    public void handlePlayerChat(CompanionEntity companion, ServerPlayerEntity player, String message) {
        if (companion == null || player == null) {
            return;
        }
        this.teachingAcknowledger.bind(companion);
        this.teachingApplicator.bind(companion);
        if (this.playerTeachingDetector.detectProhibition(message)) {
            String reply = this.playerTeachingDetector.handleProhibition(companion, message);
            publishDirectReply(companion, player, reply);
            this.conversationHistory.recordExchange(player.getUuid(), message, reply, companion.getWorld().getTime());
            return;
        }
        if (this.playerTeachingDetector.detectTeaching(message)) {
            String reply = this.playerTeachingDetector.handleTeaching(companion, player, message);
            publishDirectReply(companion, player, reply);
            this.conversationHistory.recordExchange(player.getUuid(), message, reply, companion.getWorld().getTime());
            companion.getCompanionBrain().getDialogueSkillEvolutionManager().observeDialogueTurn(
                companion,
                player,
                message,
                DialogueIntent.freeform(message, 0.9D, "teaching"),
                reply,
                companion.getWorld().getTime()
            );
            return;
        }
        if (QuestionDetector.isQuestion(message)) {
            String reply = resolveTeachingQuestion(companion, message);
            if (!reply.isBlank()) {
                publishDirectReply(companion, player, reply);
                this.conversationHistory.recordExchange(player.getUuid(), message, reply, companion.getWorld().getTime());
                return;
            }
        }
        DialogueContext context = buildDialogueContext(companion, player, message);
        this.dialogueManager.handle(context);
        companion.getCompanionBrain().getDialogueSkillEvolutionManager().observeDialogueTurn(
            companion,
            player,
            message,
            DialogueIntent.freeform(message, 0.8D, "dialogue"),
            companion.getBehaviorSettings().getLastDialogueReply(),
            companion.getWorld().getTime()
        );
        this.conversationHistory.recordExchange(
            player.getUuid(),
            message,
            companion.getBehaviorSettings().getLastDialogueReply(),
            companion.getWorld().getTime()
        );
    }

    @Override
    public boolean canHandle(String message) {
        return DialogueSystem.super.canHandle(message);
    }

    private DialogueContext buildDialogueContext(CompanionEntity companion, ServerPlayerEntity player, String message) {
        MemoryDialogueAdapter memoryAdapter = new MemoryDialogueAdapter(companion);
        List<String> memoryCodes = new ArrayList<>();
        long currentTick = companion.getWorld().getTime();
        if (memoryAdapter.canMentionMemory(currentTick)) {
            memoryAdapter.selectBestMemory(memoryAdapter.queryRelevantMemories(message, MemoryDialogueAdapter.DEFAULT_MAX_RESULTS))
                .map(memoryAdapter::generateMemoryReference)
                .ifPresent(memoryCodes::add);
        }
        autoQueryLocationMemory(companion).ifPresent(memoryCodes::add);
        memoryAdapter.applyTeachingInDialogue(message).ifPresent(memoryCodes::add);
        String playerName = player.getName().getString();
        if (NicknameGenerator.shouldUseNickname(companion.getRelationshipState())) {
            memoryCodes.add("dialogue:relationship:nickname");
        }
        memoryCodes.addAll(memoryAdapter.queryPlayerRelated(playerName).stream()
            .limit(1)
            .map(memoryAdapter::generateMemoryReference)
            .toList());
        List<String> runtimeContext = this.contextResolver.recentDialogueRuntimeContext(companion, memoryCodes, 10);
        if (!runtimeContext.isEmpty()) {
            companion.getBehaviorSettings().setLastDialogueContextSummary(String.join(" | ", runtimeContext));
        }
        return new DialogueContext(companion, player, message)
            .withMemories(memoryCodes)
            .withRuntimeContext(runtimeContext)
            .withEmotion(companion.getEmotionController().getCurrent(), companion.getEmotionController().getIntensity())
            .withSocialStyle(companion.getBehaviorSettings().getSocialStyle())
            .withRelationship(
                companion.getRelationshipState().trust(),
                NicknameGenerator.shouldUseNickname(companion.getRelationshipState()) ? NicknameGenerator.generateNickname(playerName) : ""
            );
    }

    private String resolveTeachingQuestion(CompanionEntity companion, String message) {
        String normalized = message == null ? "" : message.trim();
        return this.preciseAnswerGenerator.answerFromTeaching(normalized, companion.getMemorySystem())
            .or(() -> QuantitativeAnswerBuilder.answerQuantityFromTeaching(normalized, companion.getMemorySystem()))
            .or(() -> {
                List<String> history = this.teachingApplicator.getTeachingHistory();
                if (history.isEmpty()) {
                    return this.teachingApplicator.generateQuestion(normalized);
                }
                return Optional.of(this.teachingApplicator.generateTeachingSummary(TeachingApplicator.DEFAULT_SUMMARY_TOPICS));
            })
            .orElse("");
    }

    private java.util.Optional<String> autoQueryLocationMemory(CompanionEntity companion) {
        if (companion == null) {
            return java.util.Optional.empty();
        }
        long currentTick = companion.getWorld().getTime();
        if (this.lastLocationMemoryCheckTick != Long.MIN_VALUE
            && currentTick - this.lastLocationMemoryCheckTick < LOCATION_MEMORY_CHECK_INTERVAL) {
            return java.util.Optional.empty();
        }
        this.lastLocationMemoryCheckTick = currentTick;
        return new MemoryDialogueAdapter(companion).recallNearbyPoi(companion.getBlockPos());
    }

    private void publishDirectReply(CompanionEntity companion, ServerPlayerEntity player, String reply) {
        if (reply == null || reply.isBlank()) {
            return;
        }
        if (StatusCodeBuilder.isStatusCode(reply)) {
            AiCompanionMod.LOGGER.debug("Suppressed status code from player chat: {}", reply);
            return;
        }
        companion.getBehaviorSettings().setLastDialogueReply(reply);
        if (companion.getBehaviorSettings().isVoiceRepliesEnabled()) {
            AiCompanionMod.VOICE_SYSTEM.queueReply(
                companion,
                player,
                reply,
                false,
                EmotionToneMapper.toVoiceEmotionTone(companion.getEmotionController().getCurrent().name().toLowerCase(Locale.ROOT)),
                companion.getEmotionController().getCurrent()
            );
        }
        if (companion.getBehaviorSettings().isSubtitleRepliesEnabled()
                && !dev.aicompanion.mod.util.StatusCodeBuilder.isStatusCode(reply)) {
            player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + reply), false);
        }
    }
}
