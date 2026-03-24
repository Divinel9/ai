package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.ownership.OwnershipService;
import dev.aicompanion.mod.relationship.NicknameGenerator;
import dev.aicompanion.mod.relationship.RelationshipDialogue;
import java.util.List;
import java.util.Random;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public final class CompanionInteractionRuntime {
    private static final KoreanTextNormalizer NORMALIZER = new KoreanTextNormalizer();
    private static final AsyncDialogueOrchestrator ASYNC_DIALOGUE = new AsyncDialogueOrchestrator();
    private static final DialogueIntentExecutor DIRECT_DIALOGUE_EXECUTOR = new DialogueIntentExecutor(
        new DialogueStateUpdater(),
        new DynamicResponseGenerationAdapter()
    );
    private static final GreetingGenerator GREETING_GENERATOR = new GreetingGenerator();
    private static final FarewellContextDetector FAREWELL_CONTEXT_DETECTOR = new FarewellContextDetector();
    private static final RelationshipDialogue RELATIONSHIP_DIALOGUE = new RelationshipDialogue();
    private static final HumorInjector SOCIAL_HUMOR_INJECTOR = new HumorInjector();
    private static final SocialStyleDialogueIntegrator STYLE_INTEGRATOR = new SocialStyleDialogueIntegrator();
    private static final ConcurrentMap<InteractionKey, Long> LAST_INTERACTION_TICK_BY_PAIR = new ConcurrentHashMap<>();
    private static final ConcurrentMap<InteractionKey, Long> LAST_GREETING_TICK_BY_PAIR = new ConcurrentHashMap<>();
    private static final ConcurrentMap<InteractionKey, Double> SOCIAL_DIALOGUE_FREQUENCY_BY_PAIR = new ConcurrentHashMap<>();
    private static final int MAX_SOCIAL_MESSAGE_LENGTH = 24;
    private static final long LONG_SILENCE_TICKS = 12000L;
    private static final double FREQUENCY_DECAY = 0.95D;
    private static final double FREQUENCY_BOOST = 1.1D;
    private static final double MIN_SOCIAL_DIALOGUE_FREQUENCY = 0.4D;
    private static final double MAX_SOCIAL_DIALOGUE_FREQUENCY = 1.6D;
    private static final double MOVING_AWAY_DOT_THRESHOLD = 0.01D;
    private static final KoreanIntentHeuristics INTENT_HEURISTICS = new KoreanIntentHeuristics();
    private static final DialogueStateUpdater STATE_UPDATER = new DialogueStateUpdater();
    private static final ConversationStateMachine CONVERSATION_STATE_MACHINE = new ConversationStateMachine();
    private static final ConversationInterruptHandler CONVERSATION_INTERRUPT_HANDLER = new ConversationInterruptHandler();
    private static final ConversationRepairHandler CONVERSATION_REPAIR_HANDLER = new ConversationRepairHandler();
    private static final AmbiguityResolver AMBIGUITY_RESOLVER = new AmbiguityResolver();
    private static final PlayerMoodDetector PLAYER_MOOD_DETECTOR = new PlayerMoodDetector();
    private static final DialogueSentimentTracker SENTIMENT_TRACKER = new DialogueSentimentTracker();
    private static final ConversationFlowController FLOW_CONTROLLER = new ConversationFlowController();
    private static final DialogueVarietyManager VARIETY_MANAGER = new DialogueVarietyManager();

    private CompanionInteractionRuntime() {
    }

    public static boolean handleChatMessage(ServerPlayerEntity sender, String text) {
        CompanionEntity companion = CompanionLocator.findOwnedCompanion(sender);
        if (companion == null) {
            if (looksLikeCompanionAddress(text)) {
                notifyNoCompanion(sender);
            }
            return false;
        }
        return handlePlayerUtterance(companion, sender, text, "chat");
    }

    public static boolean handleVoiceTranscript(ServerPlayerEntity sender, String transcript) {
        CompanionEntity companion = CompanionLocator.findOwnedCompanion(sender);
        if (companion == null) {
            notifyNoCompanion(sender);
            return false;
        }
        // 음성 전사 후처리: 마침표/물음표/느낌표 제거 (STT가 자동 추가하는 구두점)
        String cleaned = transcript == null ? "" : transcript.replaceAll("[.?!。？！]+$", "").trim();
        return handlePlayerUtterance(companion, sender, cleaned, "voice");
    }

    public static boolean handlePlayerUtterance(CompanionEntity companion, ServerPlayerEntity sender, String text, String source) {
        String normalizedText = text == null ? "" : text.trim();
        if (normalizedText.isBlank()) {
            return false;
        }

        // Input validation: length, sanitization, injection detection, rate limiting
        InputValidator.Result validation = InputValidator.validate(sender.getUuid(), normalizedText);
        if (!validation.isAccepted()) {
            AiCompanionMod.LOGGER.warn("Input rejected for player {}: {}", sender.getName().getString(), validation.rejectionReason());
            String rejectionKey = switch (validation.rejectionReason()) {
                case "message_too_long" -> "ai-companion.interaction.message_too_long";
                case "rate_limited" -> "ai-companion.interaction.rate_limited";
                case "prompt_injection_detected" -> "ai-companion.interaction.invalid_input";
                default -> "ai-companion.interaction.invalid_input";
            };
            sender.sendMessage(Text.translatable(rejectionKey), false);
            return false;
        }
        normalizedText = validation.sanitizedText();

        if (!OwnershipService.INSTANCE.canPlayerInteract(companion, sender)) {
            sender.sendMessage(Text.translatable("ai-companion.interaction.not_your_companion"), false);
            return false;
        }

        AiCompanionMod.LOGGER.info("Companion {} input routed: player={}, message={}", source, sender.getName().getString(), normalizedText);

        // Ambiguity resolution: resolve "그거/저기/아까" before intent parsing
        try {
            if (AMBIGUITY_RESOLVER.isAmbiguous(normalizedText)) {
                java.util.Optional<String> resolved = AMBIGUITY_RESOLVER.resolveFromContext(normalizedText);
                if (resolved.isPresent()) {
                    AiCompanionMod.LOGGER.debug("Ambiguity resolved: {} -> {}", normalizedText, resolved.get());
                    normalizedText = resolved.get();
                }
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("AmbiguityResolver error: {}", e.getMessage());
        }

        // Track player mood from input pattern
        try {
            PLAYER_MOOD_DETECTOR.detectMood(normalizedText, companion.getWorld().getTime());
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("PlayerMoodDetector error: {}", e.getMessage());
        }

        // Track dialogue sentiment
        try {
            SENTIMENT_TRACKER.recordSentiment(normalizedText, companion.getWorld().getTime());
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("DialogueSentimentTracker error: {}", e.getMessage());
        }

        // Manage conversation flow state
        try {
            FLOW_CONTROLLER.processInput(normalizedText, companion.getWorld().getTime());
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("ConversationFlowController error: {}", e.getMessage());
        }

        // Conversation state tracking: transition on player speech
        try {
            CONVERSATION_STATE_MACHINE.transition(ConversationStateMachine.ConversationEvent.PLAYER_SPEAK);
            // Check for conversation repair (correction/restatement)
            String repairCode = CONVERSATION_REPAIR_HANDLER.detectRepair(normalizedText);
            if (!repairCode.isBlank()) {
                AiCompanionMod.LOGGER.debug("Conversation repair detected: {}", repairCode);
                CONVERSATION_INTERRUPT_HANDLER.handleInterrupt(
                    normalizedText,
                    CONVERSATION_STATE_MACHINE.currentState(),
                    companion.getWorld().getTime()
                );
            }
        } catch (RuntimeException e) {
            AiCompanionMod.LOGGER.debug("Conversation state error: {}", e.getMessage());
        }
        companion.getCompanionBrain().interruptForPlayerCommand(companion, "new_player_command");
        if (tryHandleSocialExchange(companion, sender, normalizedText)) {
            recordInteraction(companion, sender, companion.getWorld().getTime());
            return true;
        }
        recordInteraction(companion, sender, companion.getWorld().getTime());
        companion.getCompanionBrain().getAutoCurriculum().onPlayerFeedback(companion, normalizedText);
        if ("voice".equals(source)) {
            companion.getCompanionBrain().getDialogueSkillEvolutionManager().observeVoiceTranscript(
                new dev.aicompanion.mod.voice.SpeechInput(normalizedText, "ko-KR", 1.0D),
                DialogueIntent.freeform(normalizedText, 0.8D, "voice")
            );
        }
        // 규칙 기반 먼저 시도 (즉시 응답)
        String normalized = NORMALIZER.normalize(normalizedText);
        java.util.Optional<DialogueIntent> heuristicIntent = INTENT_HEURISTICS.infer(normalized, normalizedText);
        if (heuristicIntent.isPresent() && heuristicIntent.get().canonicalActions().stream().anyMatch(a -> !"CHAT".equals(a))) {
            DialogueIntent intent = heuristicIntent.get();
            AiCompanionMod.LOGGER.info("Dialogue path=heuristic intent={} plan={}", intent.type().name(), intent.planSummary());
            // 명령 인텐트 → 상태 업데이트만 실행 (executor의 응답 생성은 사용 안 함)
            STATE_UPDATER.apply(companion, intent);
            // 인텐트 기반 명확한 확인 응답 직접 보내기 (1회만)
            // Update ambiguity context with resolved intent for future reference
            try {
                String subject = intent.planSummary();
                AMBIGUITY_RESOLVER.addContext(subject, intent.type().name(), companion.getWorld().getTime());
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("AmbiguityResolver context update error: {}", e.getMessage());
            }
            String ackKey = resolveAckKeyForIntent(intent);
            String ack = ResponseTemplateLoader.get(ackKey, "알겠어.");
            // Ensure response variety: block duplicate responses
            try {
                ack = VARIETY_MANAGER.ensureVariety(ack, java.util.List.of());
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.debug("DialogueVarietyManager error: {}", e.getMessage());
            }
            sendCompanionReply(companion, sender, ack);
            AiCompanionMod.LOGGER.info("Companion ack: player={}, key={}, reply={}", sender.getName().getString(), ackKey, ack);
            // 디버그: 현재 상태 로그
            AiCompanionMod.LOGGER.info("Post-command state: directive={}, combatTarget={}, aggression={}",
                companion.getBehaviorSettings().getCurrentDirective().name(),
                companion.getBehaviorSettings().getRequestedCombatTarget(),
                companion.getBehaviorSettings().getAggression().name());
        } else {
            // 규칙 기반 실패 → 퍼지 키워드 매칭 시도 (LLM 전)
            java.util.Optional<DialogueIntent> fuzzyIntent = AsyncDialogueOrchestrator.fuzzyKeywordMatch(normalizedText);
            if (fuzzyIntent.isPresent() && fuzzyIntent.get().canonicalActions().stream().anyMatch(a -> !"CHAT".equals(a))) {
                DialogueIntent intent = fuzzyIntent.get();
                AiCompanionMod.LOGGER.info("Dialogue path=fuzzy intent={} plan={}", intent.type().name(), intent.planSummary());
                STATE_UPDATER.apply(companion, intent);
                String ack = intent.generatedReply().orElse(ResponseTemplateLoader.get("ack.apply", "알겠어."));
                sendCompanionReply(companion, sender, ack);
                AiCompanionMod.LOGGER.info("Post-command state: directive={}", companion.getBehaviorSettings().getCurrentDirective().name());
            } else if (!ASYNC_DIALOGUE.tryHandle(companion, sender, normalizedText, source)) {
                String chatReply = resolveConversationFallback(normalizedText);
                try {
                    chatReply = VARIETY_MANAGER.ensureVariety(chatReply, java.util.List.of());
                } catch (RuntimeException e) {
                    AiCompanionMod.LOGGER.debug("DialogueVarietyManager fallback error: {}", e.getMessage());
                }
                sendCompanionReply(companion, sender, chatReply);
            }
        }
        return true;
    }

    static boolean looksLikeGreeting(String message) {
        String normalized = NORMALIZER.normalize(message).toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return false;
        }
        if (normalized.length() > MAX_SOCIAL_MESSAGE_LENGTH || RegistryLexicon.matchesFarewell(normalized)) {
            return false;
        }
        return matchesAnyTemplateMarker(normalized, "greeting_general", "greeting_morning", "greeting_return", "dawn_greeting");
    }

    public static boolean looksLikeCompanionAddress(String message) {
        String normalized = NORMALIZER.normalize(message).toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return false;
        }
        return looksLikeGreeting(normalized)
            || RegistryLexicon.matchesCompanionAddress(normalized)
            || RegistryLexicon.matchesFollow(normalized)
            || RegistryLexicon.matchesWait(normalized)
            || RegistryLexicon.matchesAttack(normalized)
            || RegistryLexicon.matchesStatusReport(normalized)
            || RegistryLexicon.matchesInventoryReport(normalized)
            || RegistryLexicon.matchesGather(normalized)
            || RegistryLexicon.matchesProtectPlayer(normalized)
            || RegistryLexicon.matchesCurrentTask(normalized)
            || RegistryLexicon.matchesScanArea(normalized);
    }

    public static void notifyNoCompanion(ServerPlayerEntity sender) {
        sender.sendMessage(
            Text.translatable("ai-companion.interaction.no_companion"),
            false
        );
    }

    private static boolean tryHandleSocialExchange(CompanionEntity companion, ServerPlayerEntity sender, String text) {
        if (companion == null || sender == null) {
            return false;
        }
        String normalized = NORMALIZER.normalize(text).toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return false;
        }
        InteractionKey key = new InteractionKey(sender.getUuid(), companion.getUuid());
        long currentTick = companion.getWorld().getTime();
        long absentTicks = ticksSinceLastInteraction(key, currentTick);
        adjustSocialFrequencyForSilence(key, absentTicks);
        boolean greeting = looksLikeGreeting(normalized) && !wasRecentlyGreeted(key, currentTick);
        boolean farewell = RegistryLexicon.matchesFarewell(normalized)
            && FAREWELL_CONTEXT_DETECTOR.detectFarewell(
                normalized,
                sender.distanceTo(companion),
                isPlayerMovingAway(companion, sender)
            );
        if (!greeting && !farewell) {
            return false;
        }

        String reply = greeting
            ? buildGreetingReply(companion, sender, currentTick, absentTicks)
            : buildFarewellReply(companion, sender);
        if (reply.isBlank()) {
            return false;
        }
        DialogueIntent intent = buildSocialIntent(text, greeting ? "greeting" : "farewell", reply);
        DIRECT_DIALOGUE_EXECUTOR.execute(companion, sender, text, intent);
        if (greeting) {
            LAST_GREETING_TICK_BY_PAIR.put(key, currentTick);
        }
        // Track conversation state transitions for greetings/farewells
        try {
            if (farewell) {
                CONVERSATION_STATE_MACHINE.transition(ConversationStateMachine.ConversationEvent.FAREWELL_DETECT);
            }
        } catch (RuntimeException ignored) { /* non-critical */ }
        return true;
    }

    private static String buildGreetingReply(CompanionEntity companion, ServerPlayerEntity sender, long currentTick, long absentTicks) {
        STYLE_INTEGRATOR.applyStyle(
            companion.getBehaviorSettings().getSocialStyle(),
            null,
            SOCIAL_HUMOR_INJECTOR,
            null,
            null
        );
        MemoryDialogueAdapter memoryAdapter = new MemoryDialogueAdapter(companion);
        List<dev.aicompanion.mod.memory.MemoryEvent> playerMemories = memoryAdapter.queryPlayerRelated(sender.getName().getString());
        if (playerMemories.isEmpty()) {
            playerMemories = memoryAdapter.queryPlayerRelated("");
        }
        boolean canMentionSharedMemory = companion.getRelationshipState().canSharePastMemories()
            && !playerMemories.isEmpty()
            && memoryAdapter.canMentionMemory(currentTick);
        if (canMentionSharedMemory) {
            memoryAdapter.selectBestMemory(playerMemories).ifPresent(memoryAdapter::generateMemoryReference);
        }
        String nickname = NicknameGenerator.shouldUseNickname(companion.getRelationshipState())
            ? NicknameGenerator.generateNickname(sender.getName().getString())
            : "";
        String greeting = GREETING_GENERATOR.generateGreeting(
            currentTick,
            isRecentCombat(companion),
            absentTicks,
            companion.getEmotionController().getCurrent(),
            companion.getEmotionController().getIntensity(),
            companion.getBehaviorSettings().getSocialStyle(),
            companion.getRelationshipState().trust(),
            canMentionSharedMemory,
            nickname
        );
        if (absentTicks >= LONG_SILENCE_TICKS && SOCIAL_DIALOGUE_FREQUENCY_BY_PAIR.getOrDefault(new InteractionKey(sender.getUuid(), companion.getUuid()), 1.0D) < 0.8D) {
            greeting = GREETING_GENERATOR.generateReunionGreeting(
                absentTicks,
                companion.getRelationshipState().trust(),
                companion.getEmotionController().getCurrent(),
                companion.getBehaviorSettings().getSocialStyle(),
                canMentionSharedMemory,
                nickname
            );
        }
        String enriched = SOCIAL_HUMOR_INJECTOR.inject(
            greeting,
            companion.getEmotionController().getCurrent(),
            companion.getBehaviorSettings().getSocialStyle(),
            companion.getRelationshipState().trust(),
            absentTicks >= GreetingContextClassifier.LONG_ABSENCE_THRESHOLD_TICKS ? "greet:return" : "greet:casual",
            currentTick,
            extractHumorTopics(playerMemories)
        );
        // 거리 반응은 매번 붙이지 않음 (반복 느낌 방지)
        String anniversary = RELATIONSHIP_DIALOGUE.emitAnniversary(
            companion.getRelationshipState().totalInteractions(),
            companion.getRelationshipState().trust()
        ).orElse("");
        return joinSocialParts(enriched, "", anniversary);
    }

    private static String buildFarewellReply(CompanionEntity companion, ServerPlayerEntity sender) {
        STYLE_INTEGRATOR.applyStyle(
            companion.getBehaviorSettings().getSocialStyle(),
            null,
            SOCIAL_HUMOR_INJECTOR,
            null,
            null
        );
        String nickname = NicknameGenerator.shouldUseNickname(companion.getRelationshipState())
            ? NicknameGenerator.generateNickname(sender.getName().getString())
            : "";
        String farewell = FAREWELL_CONTEXT_DETECTOR.buildFarewellReply(
            isNight(companion.getWorld().getTime()),
            isDangerous(companion),
            companion.getRelationshipState().trust(),
            companion.getEmotionController().getCurrent(),
            companion.getBehaviorSettings().getSocialStyle(),
            nickname
        );
        String relationshipFarewell = ResponseTemplateLoader.get(companion.getRelationshipState().farewellTemplateKey(), "");
        String mergedFarewell = joinSocialParts(relationshipFarewell, farewell);
        String enriched = SOCIAL_HUMOR_INJECTOR.inject(
            mergedFarewell,
            companion.getEmotionController().getCurrent(),
            companion.getBehaviorSettings().getSocialStyle(),
            companion.getRelationshipState().trust(),
            "greet:farewell",
            companion.getWorld().getTime()
        );
        return joinSocialParts(enriched, "");
    }

    private static DialogueIntent buildSocialIntent(String originalMessage, String subaction, String reply) {
        return DialogueIntent.freeform(originalMessage, 0.92D, "runtime-social-shortcut")
            .withGeneratedReply(reply)
            .withPlan(List.of(new DialoguePlanStep(
                1,
                "CHAT",
                new JsonObject(),
                "The companion responds socially without claiming world action success."
            )))
            .withOmniMetadata("conversation_social", subaction, new JsonObject(), false, null, List.of("CHAT"));
    }

    private static long ticksSinceLastInteraction(InteractionKey key, long currentTick) {
        Long previous = LAST_INTERACTION_TICK_BY_PAIR.get(key);
        if (previous == null || previous == Long.MIN_VALUE) {
            return 0L;
        }
        return Math.max(0L, currentTick - previous);
    }

    private static void recordInteraction(CompanionEntity companion, ServerPlayerEntity sender, long currentTick) {
        if (companion == null || sender == null) {
            return;
        }
        InteractionKey key = new InteractionKey(sender.getUuid(), companion.getUuid());
        LAST_INTERACTION_TICK_BY_PAIR.put(key, currentTick);
        SOCIAL_DIALOGUE_FREQUENCY_BY_PAIR.merge(
            key,
            FREQUENCY_BOOST,
            (previous, boost) -> clampSocialDialogueFrequency(previous * boost)
        );
        companion.getRelationshipState().recordSharedExperience("chat");
    }

    private static void adjustSocialFrequencyForSilence(InteractionKey key, long absentTicks) {
        if (key == null || absentTicks < LONG_SILENCE_TICKS) {
            return;
        }
        SOCIAL_DIALOGUE_FREQUENCY_BY_PAIR.merge(
            key,
            FREQUENCY_DECAY,
            (previous, decay) -> clampSocialDialogueFrequency(previous * decay)
        );
    }

    private static double clampSocialDialogueFrequency(double value) {
        return Math.max(MIN_SOCIAL_DIALOGUE_FREQUENCY, Math.min(MAX_SOCIAL_DIALOGUE_FREQUENCY, value));
    }

    private static boolean wasRecentlyGreeted(InteractionKey key, long currentTick) {
        Long lastGreetingTick = LAST_GREETING_TICK_BY_PAIR.get(key);
        return lastGreetingTick != null && GreetingContextClassifier.wasRecentlyGreeted(lastGreetingTick, currentTick);
    }

    private static boolean isRecentCombat(CompanionEntity companion) {
        return companion != null
            && companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("combat:");
    }

    private static boolean isDangerous(CompanionEntity companion) {
        return companion != null
            && (companion.isInCombat()
                || isRecentCombat(companion)
                || companion.getEmotionController().getCurrent() == dev.aicompanion.mod.ai.emotion.EmotionState.ALERT
                || companion.getEmotionController().getCurrent() == dev.aicompanion.mod.ai.emotion.EmotionState.AFRAID);
    }

    private static boolean isNight(long worldTimeTicks) {
        long daytime = Math.floorMod(worldTimeTicks, 24000L);
        return daytime >= 12000L && daytime <= 23000L;
    }

    private static boolean matchesAnyTemplateMarker(String normalizedMessage, String... templateKeys) {
        for (String templateKey : templateKeys) {
            for (String variant : ResponseTemplateLoader.getAll(templateKey)) {
                String normalizedVariant = normalizeSocialMarker(variant);
                if (normalizedVariant.isBlank()) {
                    continue;
                }
                if (normalizedMessage.equals(normalizedVariant)) {
                    return true;
                }
                if (normalizedMessage.length() <= MAX_SOCIAL_MESSAGE_LENGTH
                    && (normalizedMessage.startsWith(normalizedVariant) || normalizedVariant.startsWith(normalizedMessage))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String normalizeSocialMarker(String text) {
        return NORMALIZER.normalize(text).toLowerCase(Locale.ROOT);
    }

    private static boolean isPlayerMovingAway(CompanionEntity companion, ServerPlayerEntity sender) {
        if (companion == null || sender == null) {
            return false;
        }
        Vec3d velocity = sender.getVelocity();
        Vec3d toPlayer = new Vec3d(
            sender.getX() - companion.getX(),
            sender.getY() - companion.getY(),
            sender.getZ() - companion.getZ()
        );
        return velocity.dotProduct(toPlayer) > MOVING_AWAY_DOT_THRESHOLD;
    }

    private static boolean isPlayerBackTurned(CompanionEntity companion, ServerPlayerEntity sender) {
        if (companion == null || sender == null) {
            return false;
        }
        Vec3d toCompanion = companion.getPos().subtract(sender.getPos()).normalize();
        return sender.getRotationVector().dotProduct(toCompanion) < -0.2D;
    }

    private static String joinSocialParts(String... parts) {
        java.util.List<String> filtered = new java.util.ArrayList<>();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                filtered.add(part.trim());
            }
        }
        return String.join(" ", filtered);
    }

    private static List<String> extractHumorTopics(List<dev.aicompanion.mod.memory.MemoryEvent> memories) {
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }
        return memories.stream()
            .limit(3)
            .map(dev.aicompanion.mod.memory.MemoryEvent::summary)
            .map(CompanionInteractionRuntime::extractHumorTopic)
            .filter(topic -> topic != null && !topic.isBlank())
            .toList();
    }

    private static String extractHumorTopic(String summary) {
        String normalized = summary == null ? "" : summary;
        String entity = RegistryLexicon.resolveEntity(normalized);
        if (!entity.isBlank()) {
            return entity;
        }
        String block = RegistryLexicon.resolveBlock(normalized);
        if (!block.isBlank()) {
            return block;
        }
        String item = RegistryLexicon.resolveItem(normalized);
        if (!item.isBlank()) {
            return item;
        }
        return "";
    }

    private static void sendCompanionReply(CompanionEntity companion, ServerPlayerEntity player, String reply) {
        if (reply == null || reply.isBlank()) {
            return;
        }
        companion.getBehaviorSettings().setLastDialogueReply(reply);
        player.sendMessage(net.minecraft.text.Text.literal("<" + companion.getDisplayName().getString() + "> " + reply), false);
        if (companion.getBehaviorSettings().isVoiceRepliesEnabled()) {
            AiCompanionMod.VOICE_SYSTEM.queueReply(companion, player, reply, true);
        }
    }

    private static String resolveAckKeyForIntent(DialogueIntent intent) {
        if (intent == null) {
            return "ack.new_command";
        }
        String family = intent.intentFamily().orElse("");
        String subaction = intent.subaction().orElse("");
        DialogueIntentType type = intent.type();

        if (type == DialogueIntentType.COMBAT || "protection_combat".equals(family)) {
            return "ack.combat";
        }
        if (type == DialogueIntentType.FOLLOW) {
            if ("hold_position".equals(subaction)) return "ack.wait";
            if ("keep_distance".equals(subaction)) return "ack.wait";
            if ("guard_area".equals(subaction)) return "ack.combat";
            return "ack.follow";
        }
        if (type == DialogueIntentType.WAIT) return "ack.wait";
        if (type == DialogueIntentType.DIG) return "ack.dig";
        if (type == DialogueIntentType.BUILD) return "ack.build";
        if ("animals_husbandry".equals(family)) return "ack.combat";
        if ("mining_digging".equals(family)) return "mining.start";
        if ("gathering_resources".equals(family)) return "ack.gather";
        if ("crafting_processing".equals(family)) return "ack.build";
        if ("exploration_navigation".equals(family)) return "ack.follow";
        if ("observation_reporting".equals(family)) return "ack.status";
        if ("inventory_storage".equals(family)) return "ack.inventory";
        if ("farming_crops".equals(family)) return "ack.gather";
        if ("follow_positioning".equals(family)) {
            if ("sit".equals(subaction) || "stand".equals(subaction)) return "ack.follow";
            if ("hold_position".equals(subaction)) return "ack.wait";
            return "ack.follow";
        }
        return "ack.new_command";
    }

    private static final String[] INSULT_KEYWORDS = {"병신", "바보", "멍청", "시발", "씨발", "개새끼"};
    private static final String[] INSULT_RESPONSES = {"그런 말은 좀 그래...", "나한테 왜 그래...", "속상하다...", "그러지 마..."};
    private static final String[] REFUSE_KEYWORDS = {"자살", "죽어"};
    private static final String[] DISMISSAL_KEYWORDS = {"꺼져", "나가", "사라져", "없어져"};
    private static final String[] SPEAK_KEYWORDS = {"말해봐", "말 해봐", "뭐라도 말해"};
    private static final String[] GENERIC_RESPONSES = {"응?", "왜?", "뭐?", "뭔데?", "응, 듣고 있어."};
    private static final Random CONVERSATION_RANDOM = new Random();

    private static String resolveConversationFallback(String message) {
        if (message == null) return "뭐라고?";
        String lower = message.toLowerCase(Locale.ROOT);
        for (String kw : INSULT_KEYWORDS) {
            if (lower.contains(kw)) return INSULT_RESPONSES[CONVERSATION_RANDOM.nextInt(INSULT_RESPONSES.length)];
        }
        for (String kw : REFUSE_KEYWORDS) {
            if (lower.contains(kw)) return "그건 못 해.";
        }
        for (String kw : DISMISSAL_KEYWORDS) {
            if (lower.contains(kw)) return "알겠어... 좀 거리 둘게.";
        }
        for (String kw : SPEAK_KEYWORDS) {
            if (lower.contains(kw)) return "뭐라고 할까?";
        }
        return GENERIC_RESPONSES[CONVERSATION_RANDOM.nextInt(GENERIC_RESPONSES.length)];
    }

    private static String resolveAckKeyForDirective(CompanionDirective directive) {
        if (directive == null) {
            return "ack.new_command";
        }
        return switch (directive) {
            case COMBAT_SUPPORT -> "combat.hunting";
            case GATHER_RESOURCE -> "mining.start";
            case BUILD_STRUCTURE -> "build.start";
            case DIG_TERRAIN -> "dig.start";
            case FOLLOW_PLAYER, LEAD_WAY, PATROL_AREA -> "follow.start";
            case WAIT, GUARD_AREA -> "wait.start";
            default -> "ack.new_command";
        };
    }

    private record InteractionKey(UUID playerId, UUID companionId) {
    }
}
