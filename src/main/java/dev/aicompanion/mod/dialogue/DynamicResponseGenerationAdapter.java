package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.PersonalityStatusEmitter;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.ai.confidence.MasteryStatusEmitter;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.relationship.RelationshipEventLogger;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.voice.VoiceRuntimeDiagnostics;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class DynamicResponseGenerationAdapter implements ResponseGenerationAdapter {
    // TODO: move to external responses.json resource file
    private static final String CANCEL_TASK_REPLY = "지금 맡은 작업은 정리할게.";
    // TODO: move to external responses.json resource file
    private static final String RESUME_TASK_REPLY = "작업을 다시 이어서 진행할게.";
    // TODO: move to external responses.json resource file
    private static final String PAUSE_TASK_REPLY = "지금 하던 일은 잠깐 멈춰둘게.";
    // TODO: move to external responses.json resource file
    private static final String STANDBY_REPLY = "지금은 조용히 대기 상태로 들어갈게. 다시 부르면 바로 움직일게.";
    // TODO: move to external responses.json resource file
    private static final String VOICE_AND_SUBTITLE_REPLY = "음성과 자막으로 같이 반응할게.";
    // TODO: move to external responses.json resource file
    private static final String VOICE_ONLY_REPLY = "이제 음성으로만 반응할게.";
    // TODO: move to external responses.json resource file
    private static final String SUBTITLE_ONLY_REPLY = "이제 자막 위주로 반응할게.";
    // TODO: move to external responses.json resource file
    private static final String TRADE_PREFIX = " 근처 주민 거래는 ";
    // TODO: move to external responses.json resource file
    private static final String TASK_QUEUE_STANDBY_EMPTY = "지금은 스탠바이 상태라서, 새 지시를 기다리고 있어.";
    // TODO: move to external responses.json resource file
    private static final String TASK_QUEUE_PAUSED_EMPTY = "지금 작업은 멈춰 둔 상태고, 따로 잡힌 다음 일은 없어.";
    // TODO: move to external responses.json resource file
    private static final String TASK_QUEUE_EMPTY = "지금 잡힌 작업은 없어.";
    // TODO: move to external responses.json resource file
    private static final String TASK_QUEUE_PAUSED = "지금 작업은 잠시 멈춘 상태야.";
    // TODO: move to external responses.json resource file
    private static final String TASK_QUEUE_RUNNING = "지금은 이 순서대로 움직이고 있어.";
    // TODO: move to external responses.json resource file
    private static final String TASK_QUEUE_STANDBY = "지금은 스탠바이 상태로 대기 중이야.";
    // TODO: move to external responses.json resource file
    private static final String TASK_HEAD_PREFIX = " 첫 번째는 ";
    // TODO: move to external responses.json resource file
    private static final String TASK_HEAD_SUFFIX = "야.";
    // TODO: move to external responses.json resource file
    private static final String TASK_TAIL_PREFIX = " 그다음은 ";
    // TODO: move to external responses.json resource file
    private static final String TASK_TAIL_SUFFIX = " 순서야.";
    // TODO: move to external responses.json resource file
    private static final String DIAGNOSTICS_PREFIX = "현재 진단은 interpreter=";
    private static final String STATUS_ACTIVITY_PREFIX_FALLBACK = "지금은 ";
    private static final String STATUS_ACTIVITY_SUFFIX_FALLBACK = " 쪽으로 움직이고 있어.";
    private static final String STATUS_HEALTH_PREFIX_FALLBACK = "체력은 ";
    private static final String STATUS_HEALTH_SUFFIX_FALLBACK = " 정도야.";
    private static final String INVENTORY_PREFIX_FALLBACK = "지금 챙기고 있는 건 ";
    private static final String INVENTORY_SUFFIX_FALLBACK = " 정도야.";
    private static final String INVENTORY_EMPTY_FALLBACK = "지금은 인벤이 거의 비어 있어.";
    private final RelationshipDialogue relationshipDialogue = new RelationshipDialogue();
    private final CombatDialogue combatDialogue = new CombatDialogue();
    private final SituationalDialogue situationalDialogue = new SituationalDialogue();
    private final GreetingGenerator greetingGenerator = new GreetingGenerator();
    private final MonologueGenerator monologueGenerator = new MonologueGenerator();
    private final SuccessResponseVariator successResponseVariator = new SuccessResponseVariator();
    private final FailureResponseVariator failureResponseVariator = new FailureResponseVariator();
    private final BanterSystem banterSystem = new BanterSystem();
    private final MischiefSystem mischiefSystem = new MischiefSystem();
    private final SocialStyleDialogueIntegrator styleIntegrator = new SocialStyleDialogueIntegrator();
    private final ResponseVariant responseVariant = new ResponseVariant();
    private final EmotionDialogueToneMapper emotionDialogueToneMapper = new EmotionDialogueToneMapper();
    private final ResponseLengthAdapter responseLengthAdapter = new ResponseLengthAdapter();
    private final PlayerCareDialogue playerCareDialogue = new PlayerCareDialogue();
    private final PlayerHealthObserver playerHealthObserver = new PlayerHealthObserver();
    private final PreciseAnswerGenerator preciseAnswerGenerator = new PreciseAnswerGenerator();
    private final AlternativeSuggester alternativeSuggester = new AlternativeSuggester();
    private final PersonalityStatusEmitter personalityStatusEmitter = new PersonalityStatusEmitter();
    private final MasteryStatusEmitter masteryStatusEmitter = new MasteryStatusEmitter();
    private final ConcurrentMap<UUID, Float> lastPlayerHealthRatioByPlayer = new ConcurrentHashMap<>();

    @Override
    public String generateReply(CompanionEntity companion, ServerPlayerEntity player, DialogueIntent intent) {
        String generated = intent.generatedReply()
            .map(String::trim)
            .filter(reply -> !reply.isBlank())
            .orElse("");
        if (!generated.isBlank()) {
            return generated;
        }
        if (intent.intentFamily().filter("system_voice_task_control"::equals).isPresent()) {
            String subaction = intent.subaction().orElse("");
            if ("show_task_queue".equals(subaction)) {
                return formatTaskQueueReply(companion);
            }
            if ("rename_companion".equals(subaction)) {
                String newName = intent.slots().has("new_name") ? intent.slots().get("new_name").getAsString().trim() : "";
                String fallback = "dialogue:rename:" + (newName.isBlank() ? "applied" : newName);
                return ResponseTemplateLoader.get("system.rename", fallback);
            }
            if ("cancel_task".equals(subaction)) {
                return ResponseTemplateLoader.get("cancel_task", CANCEL_TASK_REPLY);
            }
            if ("pause_resume".equals(subaction)) {
                boolean enabled = intent.slots().has("enabled") && intent.slots().get("enabled").getAsBoolean();
                return enabled ? ResponseTemplateLoader.get("resume_task", RESUME_TASK_REPLY) : ResponseTemplateLoader.get("pause_task", PAUSE_TASK_REPLY);
            }
            if ("diagnostics".equals(subaction)) {
                return formatDiagnosticsReply(companion);
            }
            if ("despawn_or_standby".equals(subaction)) {
                return ResponseTemplateLoader.get("standby", STANDBY_REPLY);
            }
            if ("voice_policy".equals(subaction)) {
                boolean voiceEnabled = intent.slots().has("voice_enabled") && intent.slots().get("voice_enabled").getAsBoolean();
                boolean subtitleEnabled = !intent.slots().has("subtitle_enabled") || intent.slots().get("subtitle_enabled").getAsBoolean();
                if (voiceEnabled && subtitleEnabled) {
                    return ResponseTemplateLoader.get("voice_and_subtitle", VOICE_AND_SUBTITLE_REPLY);
                }
                if (voiceEnabled) {
                    return ResponseTemplateLoader.get("voice_only", VOICE_ONLY_REPLY);
                }
                return ResponseTemplateLoader.get("subtitle_only", SUBTITLE_ONLY_REPLY);
            }
        }
        if (intent.intentFamily().filter("observation_reporting"::equals).isPresent()) {
            String subaction = intent.subaction().orElse("");
            if ("status_report".equals(subaction)) {
                return buildImmediateStatusReply(companion);
            }
            if ("inventory_report".equals(subaction)) {
                return buildImmediateInventoryReply(companion);
            }
        }
        String situational = composeSituationalReply(companion, player, intent);
        if (situational != null && !situational.isBlank()) {
            try {
                boolean inCombat = companion != null && companion.getTarget() != null;
                if (inCombat) {
                    return this.responseLengthAdapter.adaptLength(
                        situational,
                        companion.getBehaviorSettings().getSocialStyle()
                    );
                }
            } catch (RuntimeException ignored) { /* fall through */ }
            return situational;
        }
        // 어떤 경우든 빈 응답 반환 금지 — 최소한 확인 응답
        return ResponseTemplateLoader.get("ack.new_command", "알겠어.");
    }

    private String buildImmediateStatusReply(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        String activity = currentActivityLabel(companion);
        String prefix = ResponseTemplateLoader.getWithEmotion(
            "status.current_activity.prefix",
            STATUS_ACTIVITY_PREFIX_FALLBACK,
            companion.getEmotionController().getCurrent()
        );
        String suffix = ResponseTemplateLoader.getWithEmotion(
            "status.current_activity.suffix",
            STATUS_ACTIVITY_SUFFIX_FALLBACK,
            companion.getEmotionController().getCurrent()
        );
        String healthPrefix = ResponseTemplateLoader.getWithEmotion(
            "status.health.prefix",
            STATUS_HEALTH_PREFIX_FALLBACK,
            companion.getEmotionController().getCurrent()
        );
        String healthSuffix = ResponseTemplateLoader.getWithEmotion(
            "status.health.suffix",
            STATUS_HEALTH_SUFFIX_FALLBACK,
            companion.getEmotionController().getCurrent()
        );
        return (prefix
            + activity
            + suffix
            + " "
            + healthPrefix
            + Math.round(companion.getHealth() * 10.0D) / 10.0D
            + "/"
            + Math.round(companion.getMaxHealth() * 10.0D) / 10.0D
            + healthSuffix).trim();
    }

    private String buildImmediateInventoryReply(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        String summary = companion.getBehaviorSettings().getLastInventorySummary();
        if (summary == null || summary.isBlank() || "empty".equalsIgnoreCase(summary)) {
            return ResponseTemplateLoader.get("inventory.empty", INVENTORY_EMPTY_FALLBACK);
        }
        return ResponseTemplateLoader.get("inventory.summary.prefix", INVENTORY_PREFIX_FALLBACK)
            + summary
            + ResponseTemplateLoader.get("inventory.summary.suffix", INVENTORY_SUFFIX_FALLBACK);
    }

    private String currentActivityLabel(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        String requestedTarget = companion.getBehaviorSettings().getRequestedExplorationTarget();
        return switch (companion.getBehaviorSettings().getCurrentDirective()) {
            case FOLLOW_PLAYER -> ResponseTemplateLoader.get("activity.follow", "주인 곁을 따라가는");
            case WAIT -> ResponseTemplateLoader.get("activity.wait", "이 자리에서 기다리는");
            case COMBAT_SUPPORT -> ResponseTemplateLoader.get("activity.combat", "주변 위협을 상대하는");
            case GATHER_RESOURCE -> ResponseTemplateLoader.get("activity.gather", "자원을 모으는");
            case EXPLORE_AREA -> companion.getBehaviorSettings().isRequestedLeadMode()
                ? (requestedTarget == null || requestedTarget.isBlank()
                    ? ResponseTemplateLoader.get("activity.lead", "앞길을 살피는")
                    : requestedTarget + " " + ResponseTemplateLoader.get("activity.lead", "앞길을 살피는"))
                : (requestedTarget == null || requestedTarget.isBlank()
                    ? ResponseTemplateLoader.get("activity.explore", "주변을 살피는")
                    : requestedTarget + " " + ResponseTemplateLoader.get("activity.explore", "주변을 살피는"));
            case SURVIVAL_RECOVER -> ResponseTemplateLoader.get("activity.recover", "안전한 곳으로 빠지는");
            case OBSERVE_WORLD -> ResponseTemplateLoader.get("activity.observe", "주변을 지켜보는");
            default -> ResponseTemplateLoader.get("activity.default", "움직일 준비를 하는");
        };
    }

    private String composeSituationalReply(CompanionEntity companion, ServerPlayerEntity player, DialogueIntent intent) {
        if (intent == null) {
            return "";
        }
        if (companion != null) {
            this.styleIntegrator.applyStyle(
                companion.getBehaviorSettings().getSocialStyle(),
                null,
                null,
                this.mischiefSystem,
                this.banterSystem
            );
        }
        if (intent.type() == DialogueIntentType.COMBAT || intent.intentFamily().filter("protection_combat"::equals).isPresent()) {
            float trust = companion == null ? 0.5F : companion.getRelationshipState().trust() / 100.0F;
            int seed = intent.originalMessage() == null ? 0 : intent.originalMessage().hashCode();
            String dangerVariantKey = this.responseVariant.getDangerVariant(seed);
            String combatBanter = companion == null ? "" : this.banterSystem.checkCombatBanter(companion).orElse("");
            String cowardMoment = companion == null || companion.getPerceptionSnapshot() == null
                ? ""
                : this.mischiefSystem.checkCowardMoment(companion, companion.getPerceptionSnapshot().nearbyHostileCount()).orElse("");
            return applyDialogueTone(
                companion,
                joinStatuses(composeCombatReplyForTest(trust, seed, isRecentCombat(companion)), dangerVariantKey, combatBanter, cowardMoment),
                true,
                true,
                (int) Math.round(trust * 100.0D)
            );
        }
        // Intent-specific ack responses for action commands
        String intentAck = resolveIntentSpecificAck(intent);
        if (!intentAck.isBlank()) {
            return applyDialogueTone(companion, intentAck, false, false,
                companion == null ? 50 : companion.getRelationshipState().trust());
        }
        if (intent.type() == DialogueIntentType.FREEFORM_CONVERSATION || intent.type() == DialogueIntentType.TALK) {
            float trust = companion == null ? 0.5F : companion.getRelationshipState().trust() / 100.0F;
            String reply = composeConversationReplyForTest(trust, isRecentCombat(companion));
            String relationshipStatus = companion == null ? "" : latestRelationshipStatus(companion);
            String firstContactStatus = companion == null
                ? ""
                : firstContactStatusForTest(
                    trust,
                    !companion.getRelationshipState().recentEvents(1).isEmpty(),
                    isRecentCombat(companion)
                );
            String companionMood = companion == null ? "" : joinStatuses(
                companion.getEmotionStatusCode(),
                companion.getConfidenceTracker().getConfidenceDisplayCode(),
                companion.getPersonalityStatusCode(),
                this.personalityStatusEmitter.emitSummary(companion.getPersonalityType()),
                companion.getPersonalityType() == dev.aicompanion.mod.ai.personality.PersonalityType.CURIOUS
                    ? this.personalityStatusEmitter.emitCuriousQuestion()
                    : ""
            );
            String careStatus = player == null ? "" : this.playerCareDialogue.checkPlayerHealth(player.getHealth() / Math.max(1.0F, player.getMaxHealth()));
            String recoveryCareStatus = player == null ? "" : updateAndCheckPlayerRecovery(player);
            String observedHealthStatus = player == null ? "" : this.playerHealthObserver.checkHealth(player.getHealth(), player.getMaxHealth()).orElse("");
            String playerContextStatus = playerContextStatus(intent.originalMessage());
            String alternative = companion == null ? "" : latestFailureAlternative(companion);
            String idleMonologue = idleMonologueStatus(companion, intent, alternative);
            String quantitativeHealth = quantitativeHealthStatus(companion, player);
            String distanceStatus = companion == null ? "" : quantitativeDistanceStatus(companion);
            String relationshipDelta = companion == null ? "" : latestRelationshipDelta(companion);
            String relationshipStats = companion == null ? "" : companion.getRelationshipStatsTracker().generateStatusCode();
            String personalityGrowth = companion == null ? "" : companion.getPersonalityEvolution().growthStatus(companion.getPersonalityType());
            String relationshipSpecial = companion == null ? "" : contextualRelationshipSpecial(companion);
            String sentimentResponse = sentimentResponseStatus(companion, intent.originalMessage());
            String humorStatus = humorStatus(intent.originalMessage(), isRecentCombat(companion), alternative);
            String workSummaryStatus = companion == null ? "" : workSummaryStatus(companion.getBehaviorSettings().getLastWorkCycleSummary());
            String banter = companion == null ? "" : this.banterSystem.tick(companion, companion.getWorld().getTime()).orElse("");
            String mischief = companion == null ? "" : this.mischiefSystem.tick(companion, companion.getWorld().getTime()).orElse("");
            String merged = joinStatuses(reply, relationshipStatus, relationshipDelta, relationshipStats, personalityGrowth, relationshipSpecial, firstContactStatus, companionMood, quantitativeHealth, distanceStatus, careStatus, recoveryCareStatus, observedHealthStatus, playerContextStatus, alternative, idleMonologue, sentimentResponse, humorStatus, banter, mischief, workSummaryStatus);
            return applyDialogueTone(companion, merged, isRecentCombat(companion), false, (int) Math.round(trust * 100.0D));
        }
        return "";
    }

    private static String resolveIntentSpecificAck(DialogueIntent intent) {
        if (intent == null) {
            return "";
        }
        String family = intent.intentFamily().orElse("");
        String subaction = intent.subaction().orElse("");
        DialogueIntentType type = intent.type();

        // Map intent types/families to specific ack template keys
        if (type == DialogueIntentType.FOLLOW) {
            if ("hold_position".equals(subaction) || "wait".equals(subaction)) {
                return ResponseTemplateLoader.get("ack.wait", "");
            }
            if ("keep_distance".equals(subaction)) {
                return ResponseTemplateLoader.get("ack.wait", "");
            }
            if ("patrol_area".equals(subaction)) {
                return ResponseTemplateLoader.get("ack.follow", "");
            }
            if ("guard_area".equals(subaction)) {
                return ResponseTemplateLoader.get("ack.combat", "");
            }
            return ResponseTemplateLoader.get("ack.follow", "");
        }
        if (type == DialogueIntentType.DIG) {
            return ResponseTemplateLoader.get("ack.dig", "");
        }
        if (type == DialogueIntentType.BUILD) {
            return ResponseTemplateLoader.get("ack.build", "");
        }
        if ("mining_digging".equals(family)) {
            return ResponseTemplateLoader.get("mining.start", "");
        }
        if ("gathering_resources".equals(family)) {
            return ResponseTemplateLoader.get("ack.gather", "");
        }
        if ("crafting_processing".equals(family)) {
            return ResponseTemplateLoader.get("ack.build", "");
        }
        if ("animals_husbandry".equals(family)) {
            if ("animal_interact".equals(subaction) || "hunt".equals(subaction)) {
                return ResponseTemplateLoader.get("ack.combat", "");
            }
            return ResponseTemplateLoader.get("ack.gather", "");
        }
        if ("exploration_navigation".equals(family)) {
            return ResponseTemplateLoader.get("ack.follow", "");
        }
        if ("observation_reporting".equals(family)) {
            return ResponseTemplateLoader.get("ack.status", "");
        }
        if ("inventory_storage".equals(family)) {
            return ResponseTemplateLoader.get("ack.inventory", "");
        }
        if ("redstone_utility".equals(family)) {
            return ResponseTemplateLoader.get("ack.apply", "");
        }
        if ("farming_crops".equals(family)) {
            return ResponseTemplateLoader.get("ack.gather", "");
        }
        // Don't return ack for conversation/chat — let existing logic handle it
        return "";
    }

    private String contextualRelationshipSpecial(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        int trust = companion.getRelationshipState().trust();
        String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        java.util.Optional<String> anniversary = this.relationshipDialogue.emitAnniversary(companion.getRelationshipState().totalInteractions(), trust);
        if (anniversary.isPresent()) {
            return anniversary.orElse("");
        }
        if (workSummary != null && workSummary.contains("jukebox")) {
            return this.relationshipDialogue.emitJukeboxMoment(workSummary, trust, isNight(companion)).orElse("");
        }
        java.util.Optional<String> giftReaction = companion.getRelationshipState().giftPreferences().entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .flatMap(entry -> this.relationshipDialogue.emitGiftPreferenceReaction(entry.getKey(), entry.getValue(), trust));
        if (giftReaction.isPresent()) {
            return giftReaction.get();
        }
        if (companion.getRelationshipState().betrayalCount() > 0) {
            return this.relationshipDialogue.emitRevengeVow(companion.getRelationshipState().betrayalCount(), trust).orElse("");
        }
        return "";
    }

    private static boolean isNight(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        long daytime = Math.floorMod(companion.getWorld().getTime(), 24000L);
        return daytime >= 12000L && daytime <= 23000L;
    }

    private String applyDialogueTone(
        CompanionEntity companion,
        String rawReply,
        boolean inCombat,
        boolean combatBias,
        int trustLevel
    ) {
        if (rawReply == null || rawReply.isBlank() || companion == null) {
            return rawReply == null ? "" : rawReply;
        }
        SocialStyle socialStyle = companion.getBehaviorSettings().getSocialStyle();
        EmotionDialogueToneMapper.ToneContext tone = this.emotionDialogueToneMapper.buildToneContext(
            companion.getEmotionController().getCurrent(),
            companion.getEmotionController().getIntensity(),
            socialStyle
        );
        tone = this.emotionDialogueToneMapper.adjustToneForTimeOfDay(tone, companion.getWorld().getTime());
        tone = this.emotionDialogueToneMapper.adjustToneForRelationship(tone, trustLevel);
        tone = this.emotionDialogueToneMapper.adjustToneForDanger(tone, combatBias ? 0.8D : 0.2D);
        tone = this.emotionDialogueToneMapper.overrideToneForCombat(tone, inCombat);
        return this.emotionDialogueToneMapper.applyToneToResponse(rawReply, tone);
    }

    static String composeCombatReplyForTest(float trustLevel, int seed, boolean recentCombat) {
        CombatDialogue combatDialogue = new CombatDialogue();
        SituationalDialogue situationalDialogue = new SituationalDialogue();
        RelationshipDialogue relationshipDialogue = new RelationshipDialogue();
        String phase = combatDialogue.getCombatLine(recentCombat ? CombatDialogue.CombatPhase.END : CombatDialogue.CombatPhase.START, seed);
        String situation = situationalDialogue.getCombatSituationalLine(
            trustLevel >= 0.7F ? SituationalDialogue.CombatSituation.KILL_CONFIRM : SituationalDialogue.CombatSituation.OUTNUMBERED,
            seed
        );
        return phase + "|" + situation + "|" + relationshipDialogue.getRelationshipLine(trustLevel, seed);
    }

    static String composeConversationReplyForTest(float trustLevel, boolean recentCombat) {
        GreetingGenerator greetingGenerator = new GreetingGenerator();
        RelationshipDialogue relationshipDialogue = new RelationshipDialogue();
        String greeting = recentCombat ? greetingGenerator.getPostCombatGreeting() : greetingGenerator.getMorningGreeting();
        return greeting + "|" + relationshipDialogue.getRelationshipLine(trustLevel, 0);
    }

    static String latestFailureAlternativeForTest(String outcomeKind, boolean success) {
        if (success || outcomeKind == null || outcomeKind.isBlank()) {
            return "";
        }
        int seed = outcomeKind.hashCode();
        FailureResponseVariator failureVariator = new FailureResponseVariator();
        return joinStatuses(
            failureVariator.selectVariant(new java.util.Random(seed)),
            new AlternativeSuggester().suggestAlternative(outcomeKind),
            AlternativeSuggestionEngine.suggestAlternative(outcomeKind)
        );
    }

    static String relationshipStatusForTest(String eventType, String milestoneCode) {
        return joinStatuses(
            eventType == null || eventType.isBlank() ? "" : "relationship:event:" + eventType,
            milestoneCode == null ? "" : milestoneCode
        );
    }

    static String preciseHealthStatusForTest(float companionHealth, float playerHealth) {
        PreciseAnswerGenerator generator = new PreciseAnswerGenerator();
        return generator.generateStatAnswer("companion_health", companionHealth)
            + "|"
            + generator.generateStatAnswer("player_health", playerHealth);
    }

    static String quantitativeHealthStatusForTest(float companionHealth, float companionMaxHealth, float playerHealth, float playerMaxHealth) {
        return joinStatuses(
            QuantitativeAnswerBuilder.buildHealthReport(companionHealth, companionMaxHealth),
            QuantitativeAnswerBuilder.buildHealthReport(playerHealth, playerMaxHealth)
        );
    }

    static String quantitativeDistanceStatusForTest(double distance) {
        return QuantitativeAnswerBuilder.buildDistanceReport(distance);
    }

    static String inventoryCountStatusForTest(String mainItemId, int mainCount, String offhandItemId, int offhandCount) {
        return joinStatuses(
            mainItemId == null || mainItemId.isBlank() ? "" : QuantitativeAnswerBuilder.buildInventoryCount(mainItemId, mainCount),
            offhandItemId == null || offhandItemId.isBlank() ? "" : QuantitativeAnswerBuilder.buildInventoryCount(offhandItemId, offhandCount)
        );
    }

    static String relationshipDeltaStatusForTest(String eventType, int trustBefore, int trustAfter, int familiarityBefore, int familiarityAfter) {
        return "relationship:delta:"
            + eventType
            + ":trust="
            + (trustAfter - trustBefore)
            + ":familiarity="
            + (familiarityAfter - familiarityBefore);
    }

    static String careStatusForTest(float playerHealthPercent) {
        return new PlayerCareDialogue().checkPlayerHealth(playerHealthPercent);
    }

    static String observedPlayerHealthStatusForTest(float currentHealth, float maxHealth) {
        return new PlayerHealthObserver().checkHealth(currentHealth, maxHealth).orElse("");
    }

    static String recoveryCareStatusForTest(float previousHealthPercent, float currentHealthPercent) {
        return new PlayerCareDialogue().checkPlayerRecovery(previousHealthPercent, currentHealthPercent);
    }

    static String masteryStatusForTest(double confidence, String actionType, int experience) {
        return new MasteryStatusEmitter().emitStatus(confidence, actionType, experience);
    }

    static String masteryProgressForTest(String actionType, int experience, String level) {
        return new MasteryStatusEmitter().emitProgressReport(actionType, experience, level);
    }

    static String autonomousDecisionStatusForTest(
        String decision,
        double score,
        String reason,
        String comparison,
        String candidates
    ) {
        if (decision == null || decision.isBlank()) {
            return "";
        }
        List<String> statuses = new java.util.ArrayList<>();
        statuses.add("autonomy:decision=" + decision);
        statuses.add("autonomy:score=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, score)));
        if (reason != null && !reason.isBlank()) {
            statuses.add("autonomy:reason=" + sanitizeStatusValue(reason));
        }
        if (comparison != null && !comparison.isBlank()) {
            statuses.add("autonomy:compare=" + sanitizeStatusValue(comparison));
        }
        if (candidates != null && !candidates.isBlank()) {
            statuses.add("autonomy:candidates=" + sanitizeStatusValue(candidates));
        }
        return String.join("|", statuses);
    }

    static String runtimeStateStatusForTest(
        String directive,
        boolean standby,
        boolean paused,
        int queueSize,
        double dangerScore,
        String inventorySummary,
        RuntimeTaskResult runtimeResult
    ) {
        List<String> statuses = new java.util.ArrayList<>();
        if (directive != null && !directive.isBlank()) {
            statuses.add("runtime:directive=" + directive.toLowerCase(Locale.ROOT));
        }
        statuses.add("runtime:standby=" + standby);
        statuses.add("runtime:queue_state=" + (queueSize <= 0 ? "empty" : paused ? "paused" : "running"));
        statuses.add("runtime:queue_size=" + Math.max(0, queueSize));
        statuses.add("runtime:danger_score=" + String.format(Locale.ROOT, "%.2f", Math.max(0.0D, dangerScore)));
        if (inventorySummary != null && !inventorySummary.isBlank()) {
            statuses.add("runtime:inventory=" + sanitizeStatusValue(inventorySummary));
        }
        if (runtimeResult != null) {
            if (!runtimeResult.taskId().isBlank()) {
                statuses.add("runtime:result_task=" + sanitizeStatusValue(runtimeResult.taskId()));
            }
            if (!runtimeResult.actionId().isBlank()) {
                statuses.add("runtime:result_action=" + sanitizeStatusValue(runtimeResult.actionId().toLowerCase(Locale.ROOT)));
                statuses.add("runtime:result_family=" + sanitizeStatusValue(runtimeResult.actionFamily()));
                statuses.add("runtime:result_label=" + sanitizeStatusValue(runtimeResult.actionLabel()));
            }
            statuses.add("runtime:result_success=" + runtimeResult.success());
            if (!runtimeResult.outcomeKind().isBlank()) {
                statuses.add("runtime:result_outcome=" + sanitizeStatusValue(runtimeResult.outcomeKind()));
            }
            if (runtimeResult.recordedAtTick() >= 0L) {
                statuses.add("runtime:result_tick=" + runtimeResult.recordedAtTick());
            }
            if (!runtimeResult.detail().isBlank()) {
                statuses.add("runtime:result_detail=" + sanitizeStatusValue(runtimeResult.detail()));
            }
        }
        return String.join("|", statuses);
    }

    static String runtimeProfileStatusForTest(
        String talkativeness,
        String aggression,
        String autonomy,
        boolean askBeforeBuilding,
        boolean learningMode,
        boolean teachMode,
        boolean voiceRepliesEnabled,
        boolean subtitleRepliesEnabled,
        double followDistanceOverride,
        String explorationTarget,
        String recoveryMode,
        String combatTarget,
        boolean combatNearbyOnly,
        String animalAction,
        String animalTarget,
        String tradeAction,
        String tradeTarget,
        String utilityAction,
        String utilityTarget
    ) {
        List<String> statuses = new java.util.ArrayList<>();
        if (talkativeness != null && !talkativeness.isBlank()) {
            statuses.add("profile:talkativeness=" + talkativeness.toLowerCase(Locale.ROOT));
        }
        if (aggression != null && !aggression.isBlank()) {
            statuses.add("profile:aggression=" + aggression.toLowerCase(Locale.ROOT));
        }
        if (autonomy != null && !autonomy.isBlank()) {
            statuses.add("profile:autonomy=" + autonomy.toLowerCase(Locale.ROOT));
        }
        statuses.add("profile:ask_before_building=" + askBeforeBuilding);
        statuses.add("profile:learning_mode=" + learningMode);
        statuses.add("profile:teach_mode=" + teachMode);
        statuses.add("profile:voice_replies=" + voiceRepliesEnabled);
        statuses.add("profile:subtitle_replies=" + subtitleRepliesEnabled);
        if (followDistanceOverride > 0.0D) {
            statuses.add("profile:follow_distance=" + String.format(Locale.ROOT, "%.1f", followDistanceOverride));
        }
        if (explorationTarget != null && !explorationTarget.isBlank()) {
            statuses.add("profile:exploration_target=" + sanitizeStatusValue(explorationTarget));
        }
        if (recoveryMode != null && !recoveryMode.isBlank()) {
            statuses.add("profile:recovery_mode=" + sanitizeStatusValue(recoveryMode));
        }
        if (combatTarget != null && !combatTarget.isBlank()) {
            statuses.add("profile:combat_target=" + sanitizeStatusValue(combatTarget));
        }
        statuses.add("profile:combat_nearby_only=" + combatNearbyOnly);
        if (animalAction != null && !animalAction.isBlank()) {
            statuses.add("profile:animal_action=" + sanitizeStatusValue(animalAction));
        }
        if (animalTarget != null && !animalTarget.isBlank()) {
            statuses.add("profile:animal_target=" + sanitizeStatusValue(animalTarget));
        }
        if (tradeAction != null && !tradeAction.isBlank()) {
            statuses.add("profile:trade_action=" + sanitizeStatusValue(tradeAction));
        }
        if (tradeTarget != null && !tradeTarget.isBlank()) {
            statuses.add("profile:trade_target=" + sanitizeStatusValue(tradeTarget));
        }
        if (utilityAction != null && !utilityAction.isBlank()) {
            statuses.add("profile:utility_action=" + sanitizeStatusValue(utilityAction));
        }
        if (utilityTarget != null && !utilityTarget.isBlank()) {
            statuses.add("profile:utility_target=" + sanitizeStatusValue(utilityTarget));
        }
        return String.join("|", statuses);
    }

    static String requestStatusForTest(
        String buildTarget,
        String resourceTarget,
        int resourceAmount,
        String terrainTask,
        String inventoryAction,
        String inventoryTarget,
        int inventoryAmount,
        String inventoryContainerType,
        String craftAction,
        String craftTarget,
        String farmingAction,
        String farmingTarget,
        boolean farmingReplant,
        String preferredIdleDirective,
        boolean hasGuardAnchor,
        String guardAnchor,
        double guardRadius,
        String guardLocation,
        boolean hasTerrainAnchor,
        String terrainAnchor,
        boolean leadMode
    ) {
        return requestStatusForTest(
            buildTarget,
            resourceTarget,
            resourceAmount,
            terrainTask,
            inventoryAction,
            inventoryTarget,
            inventoryAmount,
            inventoryContainerType,
            "",
            "",
            "",
            craftAction,
            craftTarget,
            farmingAction,
            farmingTarget,
            farmingReplant,
            preferredIdleDirective,
            hasGuardAnchor,
            guardAnchor,
            guardRadius,
            guardLocation,
            hasTerrainAnchor,
            terrainAnchor,
            leadMode
        );
    }

    static String requestStatusForTest(
        String buildTarget,
        String resourceTarget,
        int resourceAmount,
        String terrainTask,
        String inventoryAction,
        String inventoryTarget,
        int inventoryAmount,
        String inventoryContainerType,
        String inventoryStorageCategory,
        String inventoryStorageReason,
        String inventoryStorageTarget,
        String craftAction,
        String craftTarget,
        String farmingAction,
        String farmingTarget,
        boolean farmingReplant,
        String preferredIdleDirective,
        boolean hasGuardAnchor,
        String guardAnchor,
        double guardRadius,
        String guardLocation,
        boolean hasTerrainAnchor,
        String terrainAnchor,
        boolean leadMode
    ) {
        List<String> statuses = new java.util.ArrayList<>();
        if (buildTarget != null && !buildTarget.isBlank()) {
            statuses.add("request:build_target=" + sanitizeStatusValue(buildTarget));
        }
        if (resourceTarget != null && !resourceTarget.isBlank()) {
            statuses.add("request:resource_target=" + sanitizeStatusValue(resourceTarget));
            statuses.add("request:resource_amount=" + Math.max(0, resourceAmount));
        }
        if (terrainTask != null && !terrainTask.isBlank()) {
            statuses.add("request:terrain_task=" + sanitizeStatusValue(terrainTask));
        }
        if (inventoryAction != null && !inventoryAction.isBlank()) {
            statuses.add("request:inventory_action=" + sanitizeStatusValue(inventoryAction));
        }
        if (inventoryTarget != null && !inventoryTarget.isBlank()) {
            statuses.add("request:inventory_target=" + sanitizeStatusValue(inventoryTarget));
        }
        if (inventoryAmount > 0) {
            statuses.add("request:inventory_amount=" + inventoryAmount);
        }
        if (inventoryContainerType != null && !inventoryContainerType.isBlank()) {
            statuses.add("request:inventory_container=" + sanitizeStatusValue(inventoryContainerType));
        }
        if (inventoryStorageCategory != null && !inventoryStorageCategory.isBlank()) {
            statuses.add("request:inventory_storage_category=" + sanitizeStatusValue(inventoryStorageCategory));
        }
        if (inventoryStorageReason != null && !inventoryStorageReason.isBlank()) {
            statuses.add("request:inventory_storage_reason=" + sanitizeStatusValue(inventoryStorageReason));
        }
        if (inventoryStorageTarget != null && !inventoryStorageTarget.isBlank()) {
            statuses.add("request:inventory_storage_target=" + sanitizeStatusValue(inventoryStorageTarget));
        }
        if (craftAction != null && !craftAction.isBlank()) {
            statuses.add("request:craft_action=" + sanitizeStatusValue(craftAction));
        }
        if (craftTarget != null && !craftTarget.isBlank()) {
            statuses.add("request:craft_target=" + sanitizeStatusValue(craftTarget));
        }
        if (farmingAction != null && !farmingAction.isBlank()) {
            statuses.add("request:farming_action=" + sanitizeStatusValue(farmingAction));
        }
        if (farmingTarget != null && !farmingTarget.isBlank()) {
            statuses.add("request:farming_target=" + sanitizeStatusValue(farmingTarget));
        }
        statuses.add("request:farming_replant=" + farmingReplant);
        if (preferredIdleDirective != null && !preferredIdleDirective.isBlank()) {
            statuses.add("request:preferred_idle=" + preferredIdleDirective.toLowerCase(Locale.ROOT));
        }
        statuses.add("request:guard_anchor_present=" + hasGuardAnchor);
        if (guardAnchor != null && !guardAnchor.isBlank()) {
            statuses.add("request:guard_anchor=" + sanitizeStatusValue(guardAnchor));
        }
        if (guardRadius > 0.0D) {
            statuses.add("request:guard_radius=" + String.format(Locale.ROOT, "%.1f", guardRadius));
        }
        if (guardLocation != null && !guardLocation.isBlank()) {
            statuses.add("request:guard_location=" + sanitizeStatusValue(guardLocation));
        }
        statuses.add("request:terrain_anchor_present=" + hasTerrainAnchor);
        if (terrainAnchor != null && !terrainAnchor.isBlank()) {
            statuses.add("request:terrain_anchor=" + sanitizeStatusValue(terrainAnchor));
        }
        statuses.add("request:lead_mode=" + leadMode);
        return String.join("|", statuses);
    }

    static String plannerStatusForTest(
        String bundleKey,
        String bundleSummary,
        int retrievedMemoryCount,
        int reliedKeyCount,
        int reliedSummaryCount,
        int actionClusterCount,
        long playerCommandHoldUntilTick,
        long lastPlayerCommandTick
    ) {
        List<String> statuses = new java.util.ArrayList<>();
        if (bundleKey != null && !bundleKey.isBlank()) {
            statuses.add("planner:bundle_key=" + sanitizeStatusValue(bundleKey));
        }
        if (bundleSummary != null && !bundleSummary.isBlank()) {
            statuses.add("planner:bundle_summary=" + sanitizeStatusValue(bundleSummary));
        }
        statuses.add("planner:retrieved_memories=" + Math.max(0, retrievedMemoryCount));
        statuses.add("planner:relied_keys=" + Math.max(0, reliedKeyCount));
        statuses.add("planner:relied_summaries=" + Math.max(0, reliedSummaryCount));
        statuses.add("planner:action_clusters=" + Math.max(0, actionClusterCount));
        if (playerCommandHoldUntilTick > Long.MIN_VALUE) {
            statuses.add("planner:command_hold_until=" + playerCommandHoldUntilTick);
        }
        if (lastPlayerCommandTick > Long.MIN_VALUE) {
            statuses.add("planner:last_player_command_tick=" + lastPlayerCommandTick);
        }
        return String.join("|", statuses);
    }

    static String plannerCompletionStatusForTest(
        String completedBundleKey,
        String completedBundleSummary,
        int completedRetrievedMemoryCount,
        int completedReliedKeyCount,
        int completedReliedSummaryCount,
        int completedActionClusterCount,
        int decisionHistoryCount
    ) {
        List<String> statuses = new java.util.ArrayList<>();
        if (completedBundleKey != null && !completedBundleKey.isBlank()) {
            statuses.add("planner:completed_bundle_key=" + sanitizeStatusValue(completedBundleKey));
        }
        if (completedBundleSummary != null && !completedBundleSummary.isBlank()) {
            statuses.add("planner:completed_bundle_summary=" + sanitizeStatusValue(completedBundleSummary));
        }
        statuses.add("planner:completed_memories=" + Math.max(0, completedRetrievedMemoryCount));
        statuses.add("planner:completed_relied_keys=" + Math.max(0, completedReliedKeyCount));
        statuses.add("planner:completed_relied_summaries=" + Math.max(0, completedReliedSummaryCount));
        statuses.add("planner:completed_action_clusters=" + Math.max(0, completedActionClusterCount));
        statuses.add("planner:decision_history=" + Math.max(0, decisionHistoryCount));
        return String.join("|", statuses);
    }

    static String runtimeDeltaStatusForTest(
        String activeInventoryBaseline,
        String activeDestinationBaseline,
        String inventoryDelta,
        String destinationDelta,
        RuntimeTaskResult lastRuntimeResult
    ) {
        List<String> statuses = new java.util.ArrayList<>();
        if (activeInventoryBaseline != null && !activeInventoryBaseline.isBlank()) {
            statuses.add("runtime:inventory_baseline=" + sanitizeStatusValue(activeInventoryBaseline));
        }
        if (activeDestinationBaseline != null && !activeDestinationBaseline.isBlank()) {
            statuses.add("runtime:destination_baseline=" + sanitizeStatusValue(activeDestinationBaseline));
        }
        if (inventoryDelta != null && !inventoryDelta.isBlank()) {
            statuses.add("runtime:inventory_delta=" + sanitizeStatusValue(inventoryDelta));
        }
        if (destinationDelta != null && !destinationDelta.isBlank()) {
            statuses.add("runtime:destination_delta=" + sanitizeStatusValue(destinationDelta));
        }
        if (lastRuntimeResult != null) {
            statuses.add("runtime:last_result_success=" + lastRuntimeResult.success());
            if (!lastRuntimeResult.outcomeKind().isBlank()) {
                statuses.add("runtime:last_result_outcome=" + sanitizeStatusValue(lastRuntimeResult.outcomeKind()));
            }
            if (!lastRuntimeResult.detail().isBlank()) {
                statuses.add("runtime:last_result_detail=" + sanitizeStatusValue(lastRuntimeResult.detail()));
            }
        }
        return String.join("|", statuses);
    }

    static String runtimeDialogueStatusForTest(
        String lastDialogueReply,
        String lastDialogueContext,
        String latestVerifiedOutcome,
        boolean latestVerifiedSuccess,
        String latestVerifiedDetail,
        String latestDecisionHistoryEntry
    ) {
        List<String> statuses = new java.util.ArrayList<>();
        if (lastDialogueReply != null && !lastDialogueReply.isBlank()) {
            statuses.add("dialogue:last_reply=" + sanitizeStatusValue(lastDialogueReply));
        }
        if (lastDialogueContext != null && !lastDialogueContext.isBlank()) {
            statuses.add("dialogue:last_context=" + sanitizeStatusValue(lastDialogueContext));
            for (String contextStatus : discoveryContextStatusesForTest(lastDialogueContext)) {
                if (!contextStatus.isBlank()) {
                    statuses.add(contextStatus);
                }
            }
        }
        if (latestVerifiedOutcome != null && !latestVerifiedOutcome.isBlank()) {
            statuses.add("runtime:verified_outcome=" + sanitizeStatusValue(latestVerifiedOutcome));
            statuses.add("runtime:verified_success=" + latestVerifiedSuccess);
        }
        if (latestVerifiedDetail != null && !latestVerifiedDetail.isBlank()) {
            statuses.add("runtime:verified_detail=" + sanitizeStatusValue(latestVerifiedDetail));
        }
        if (latestDecisionHistoryEntry != null && !latestDecisionHistoryEntry.isBlank()) {
            statuses.add("planner:decision_latest=" + sanitizeStatusValue(latestDecisionHistoryEntry));
        }
        return String.join("|", statuses);
    }

    private static List<String> discoveryContextStatusesForTest(String lastDialogueContext) {
        if (lastDialogueContext == null || lastDialogueContext.isBlank()) {
            return List.of();
        }
        List<String> statuses = new java.util.ArrayList<>();
        for (String part : lastDialogueContext.split("\\|")) {
            String trimmed = part == null ? "" : part.trim();
            if (trimmed.isBlank()) {
                continue;
            }
            if (trimmed.startsWith("discovery_report:")) {
                statuses.addAll(discoveryReportStatusesForTest(trimmed));
                continue;
            }
            String mapped = workSummaryStatusForTest(trimmed);
            if (!mapped.isBlank()) {
                statuses.add(mapped);
            }
        }
        return statuses;
    }

    private static List<String> discoveryReportStatusesForTest(String discoveryReport) {
        List<String> statuses = new java.util.ArrayList<>();
        for (String token : discoveryReport.substring("discovery_report:".length()).split(":")) {
            String trimmed = token == null ? "" : token.trim();
            if (trimmed.isBlank()) {
                continue;
            }
            statuses.add("dialogue:discovery:" + trimmed);
        }
        return statuses;
    }

    static String playerContextStatusForTest(String originalMessage) {
        return playerContextStatus(originalMessage);
    }

    static String idleMonologueStatusForTest(boolean recentCombat, String originalMessage, String alternative) {
        return idleMonologueStatus(recentCombat, originalMessage, alternative);
    }

    static String sentimentResponseStatusForTest(String originalMessage) {
        return sentimentResponseStatus(null, originalMessage);
    }

    static String humorStatusForTest(String originalMessage, boolean recentCombat, String alternative) {
        return humorStatus(originalMessage, recentCombat, alternative);
    }

    static String firstContactStatusForTest(float trustLevel, boolean hasRecentRelationshipEvent, boolean recentCombat) {
        if (recentCombat || hasRecentRelationshipEvent || trustLevel > 0.2F) {
            return "";
        }
        return "dialogue:first_contact:intro";
    }

    static String workSummaryStatusForTest(String lastWorkCycleSummary) {
        if (lastWorkCycleSummary == null || lastWorkCycleSummary.isBlank()) {
            return "";
        }
        if (lastWorkCycleSummary.startsWith("autonomy:state:key=")) {
            return "dialogue:" + lastWorkCycleSummary;
        }
        if (lastWorkCycleSummary.startsWith("autonomy:monitor:stalled:key=")) {
            return "dialogue:" + lastWorkCycleSummary;
        }
        if (lastWorkCycleSummary.startsWith("dialogue:")) {
            return lastWorkCycleSummary;
        }
        if (lastWorkCycleSummary.startsWith("fatigue:level=")) {
            return "dialogue:" + lastWorkCycleSummary;
        }
        if ("standby".equals(lastWorkCycleSummary)) {
            return "dialogue:status:standby";
        }
        if ("observe".equals(lastWorkCycleSummary)) {
            return "dialogue:idle:observe";
        }
        if (lastWorkCycleSummary.startsWith("celebration:task_complete:total=")) {
            String total = lastWorkCycleSummary.substring("celebration:task_complete:total=".length()).trim();
            return total.isBlank() ? "" : "dialogue:task_complete:celebration:total=" + total;
        }
        if (lastWorkCycleSummary.startsWith("status:health_recovering:")) {
            String health = lastWorkCycleSummary.substring("status:health_recovering:".length()).trim();
            return health.isBlank() ? "" : "dialogue:health_recovery:current=" + health;
        }
        if (lastWorkCycleSummary.startsWith("utility:torch:placed=1:")) {
            String mode = statusTokenValue(lastWorkCycleSummary, "mode=", ":");
            String pos = statusTokenValue(lastWorkCycleSummary, "pos=", null);
            return "dialogue:utility:torch_placed:mode="
                + sanitizeStatusValue(mode)
                + ":pos="
                + sanitizeStatusValue(pos);
        }
        if (lastWorkCycleSummary.startsWith("survival:night_light:placed=1:")) {
            String mode = statusTokenValue(lastWorkCycleSummary, "mode=", ":");
            String pos = statusTokenValue(lastWorkCycleSummary, "pos=", null);
            return "dialogue:utility:night_light:mode="
                + sanitizeStatusValue(mode)
                + ":pos="
                + sanitizeStatusValue(pos);
        }
        if (lastWorkCycleSummary.startsWith("discovery:rare_mob:")) {
            String mobId = lastWorkCycleSummary.substring("discovery:rare_mob:".length()).trim();
            return mobId.isBlank() ? "" : "dialogue:rare_discovery:mob=" + mobId;
        }
        String discoverySurface = structuredDiscoveryStatusForTest(lastWorkCycleSummary);
        if (!discoverySurface.isBlank()) {
            return discoverySurface;
        }
        if (lastWorkCycleSummary.startsWith("observation:forecast:")) {
            String level = statusTokenValue(lastWorkCycleSummary, "observation:forecast:", ":");
            String reason = statusTokenValue(lastWorkCycleSummary, "reason=", ":");
            String severity = statusTokenValue(lastWorkCycleSummary, "severity=", null);
            return "dialogue:observe:forecast:level="
                + sanitizeStatusValue(level)
                + ":reason="
                + sanitizeStatusValue(reason)
                + ":severity="
                + sanitizeStatusValue(severity);
        }
        if (lastWorkCycleSummary.startsWith("observation:movement_hazard:")) {
            String level = statusTokenValue(lastWorkCycleSummary, "level=", ":");
            String risk = statusTokenValue(lastWorkCycleSummary, "risk=", ":");
            return "dialogue:observe:movement_hazard:level="
                + sanitizeStatusValue(level)
                + ":risk="
                + sanitizeStatusValue(risk);
        }
        if (lastWorkCycleSummary.startsWith("observation:danger_surface:")) {
            String level = statusTokenValue(lastWorkCycleSummary, "level=", ":");
            String reason = statusTokenValue(lastWorkCycleSummary, "reason=", ":");
            String severity = statusTokenValue(lastWorkCycleSummary, "severity=", ":");
            return "dialogue:observe:danger_surface:level="
                + sanitizeStatusValue(level)
                + ":reason="
                + sanitizeStatusValue(reason)
                + ":severity="
                + sanitizeStatusValue(severity);
        }
        if (lastWorkCycleSummary.startsWith("observation:scan_area:")) {
            String filter = statusTokenValue(lastWorkCycleSummary, "filter=", ":");
            String count = statusTokenValue(lastWorkCycleSummary, "count=", ":");
            String top = statusTokenValue(lastWorkCycleSummary, "top=", null);
            return "dialogue:observe:scan_area:filter="
                + sanitizeStatusValue(filter)
                + ":count="
                + sanitizeStatusValue(count)
                + ":top="
                + sanitizeStatusValue(top);
        }
        if (lastWorkCycleSummary.startsWith("observation:inventory_report:")) {
            String free = statusTokenValue(lastWorkCycleSummary, "free=", ":");
            String tools = statusTokenValue(lastWorkCycleSummary, "tools=", ":");
            String resources = statusTokenValue(lastWorkCycleSummary, "resources=", ":");
            String food = statusTokenValue(lastWorkCycleSummary, "food=", ":");
            String top = statusTokenValue(lastWorkCycleSummary, "top=", null);
            return "dialogue:observe:inventory_report:free="
                + sanitizeStatusValue(free)
                + ":tools="
                + sanitizeStatusValue(tools)
                + ":resources="
                + sanitizeStatusValue(resources)
                + ":food="
                + sanitizeStatusValue(food)
                + ":top="
                + sanitizeStatusValue(top);
        }
        if (lastWorkCycleSummary.startsWith("observation:time_weather:")) {
            String phase = statusTokenValue(lastWorkCycleSummary, "phase=", ":");
            String weather = statusTokenValue(lastWorkCycleSummary, "weather=", null);
            return "dialogue:observe:time_weather:phase="
                + sanitizeStatusValue(phase)
                + ":weather="
                + sanitizeStatusValue(weather);
        }
        if (lastWorkCycleSummary.startsWith("observation:inspect_target:")) {
            String type = statusTokenValue(lastWorkCycleSummary, "type=", ":");
            String id = statusTokenValue(lastWorkCycleSummary, "id=", ":");
            String health = statusTokenValue(lastWorkCycleSummary, "health=", ":");
            String maxHealth = statusTokenValue(lastWorkCycleSummary, "max_health=", null);
            String base = "dialogue:observe:inspect_target:type=" + sanitizeStatusValue(type);
            if (!id.isBlank()) {
                base += ":id=" + sanitizeStatusValue(id);
            }
            if (!health.isBlank()) {
                base += ":health=" + sanitizeStatusValue(health);
            }
            if (!maxHealth.isBlank()) {
                base += ":max_health=" + sanitizeStatusValue(maxHealth);
            }
            return base;
        }
        if (lastWorkCycleSummary.startsWith("observation:report:type=")) {
            return "dialogue:" + lastWorkCycleSummary;
        }
        if (lastWorkCycleSummary.startsWith("observation:entered_cave:y=")) {
            String y = lastWorkCycleSummary.substring("observation:entered_cave:y=".length()).trim();
            return y.isBlank() ? "" : "dialogue:explore:cave_enter:y=" + y;
        }
        if ("observation:exited_cave".equals(lastWorkCycleSummary)) {
            return "dialogue:explore:cave_exit";
        }
        if (lastWorkCycleSummary.startsWith("observation:friendly_mob:")) {
            String mobId = lastWorkCycleSummary.substring("observation:friendly_mob:".length()).trim();
            return mobId.isBlank() ? "" : "dialogue:friendly_mob:" + mobId;
        }
        if ("observation:sunset_beautiful".equals(lastWorkCycleSummary)) {
            return "dialogue:observe:sunset";
        }
        if (lastWorkCycleSummary.startsWith("suggest:return_surface:underground_ticks=")) {
            String ticks = lastWorkCycleSummary.substring("suggest:return_surface:underground_ticks=".length()).trim();
            return ticks.isBlank() ? "" : "dialogue:suggest:return_surface:ticks=" + ticks;
        }
        if (lastWorkCycleSummary.startsWith("remind:items_on_ground:count=")) {
            String count = lastWorkCycleSummary.substring("remind:items_on_ground:count=".length()).trim();
            return count.isBlank() ? "" : "dialogue:remind:items_on_ground:count=" + count;
        }
        if ("suggest:milk_for_healing".equals(lastWorkCycleSummary)) {
            return "dialogue:suggest:milk_for_healing";
        }
        if (lastWorkCycleSummary.startsWith("observation:nearby_players:")) {
            String count = lastWorkCycleSummary.substring("observation:nearby_players:".length()).trim();
            return count.isBlank() ? "" : "dialogue:observe:nearby_players:count=" + count;
        }
        if (lastWorkCycleSummary.startsWith("status:companion_hungry:food=")) {
            String food = lastWorkCycleSummary.substring("status:companion_hungry:food=".length()).trim();
            return food.isBlank() ? "" : "dialogue:status:hungry:food=" + food;
        }
        if (lastWorkCycleSummary.startsWith("observation:player_equipped:")) {
            String itemId = lastWorkCycleSummary.substring("observation:player_equipped:".length()).trim();
            return itemId.isBlank() ? "" : "dialogue:observe:player_equipped:item=" + itemId;
        }
        if (lastWorkCycleSummary.startsWith("alert:boss:")) {
            String bossId = lastWorkCycleSummary.substring("alert:boss:".length()).trim();
            return bossId.isBlank() ? "" : "dialogue:alert:boss=" + bossId;
        }
        if (lastWorkCycleSummary.startsWith("observation:containers_nearby:count=")) {
            String count = lastWorkCycleSummary.substring("observation:containers_nearby:count=".length()).trim();
            return count.isBlank() ? "" : "dialogue:observe:containers_nearby:count=" + count;
        }
        if (lastWorkCycleSummary.startsWith("discovery:campfire:distance=")) {
            String distance = lastWorkCycleSummary.substring("discovery:campfire:distance=".length()).trim();
            return distance.isBlank() ? "" : "dialogue:discover:campfire:distance=" + distance;
        }
        if ("observation:container_full".equals(lastWorkCycleSummary)) {
            return "dialogue:observe:container_full";
        }
        if (lastWorkCycleSummary.startsWith("equipment:durability_low:")) {
            String payload = lastWorkCycleSummary.substring("equipment:durability_low:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:equipment:durability_low:" + payload.replace(':', '=');
        }
        if (lastWorkCycleSummary.startsWith("status:hungry:food=")) {
            String food = lastWorkCycleSummary.substring("status:hungry:food=".length()).trim();
            return food.isBlank() ? "" : "dialogue:status:hungry:food=" + food;
        }
        if (lastWorkCycleSummary.startsWith("alert:lava:distance=")) {
            String distance = lastWorkCycleSummary.substring("alert:lava:distance=".length()).trim();
            return distance.isBlank() ? "" : "dialogue:alert:lava:distance=" + distance;
        }
        if (lastWorkCycleSummary.startsWith("observation:dark:light=")) {
            String light = lastWorkCycleSummary.substring("observation:dark:light=".length()).trim();
            return light.isBlank() ? "" : "dialogue:observe:dark:light=" + light;
        }
        if (lastWorkCycleSummary.startsWith("discovery:villager_trade:villagers=")) {
            String villagers = lastWorkCycleSummary.substring("discovery:villager_trade:villagers=".length()).trim();
            return villagers.isBlank() ? "" : "dialogue:discover:villager_trade:villagers=" + villagers;
        }
        if (lastWorkCycleSummary.startsWith("ambient:mood:")) {
            String mood = lastWorkCycleSummary.substring("ambient:mood:".length()).trim();
            return mood.isBlank() ? "" : "dialogue:ambient:mood=" + mood;
        }
        if (lastWorkCycleSummary.startsWith("observation:animals:count=")) {
            String count = lastWorkCycleSummary.substring("observation:animals:count=".length()).trim();
            return count.isBlank() ? "" : "dialogue:observe:animals:count=" + count;
        }
        if ("observation:block_break_nearby".equals(lastWorkCycleSummary)) {
            return "dialogue:observe:block_break_nearby";
        }
        if (lastWorkCycleSummary.startsWith("reaction:damage_taken:amount=")) {
            String amount = lastWorkCycleSummary.substring("reaction:damage_taken:amount=".length()).trim();
            return amount.isBlank() ? "" : "dialogue:reaction:damage_taken:amount=" + amount;
        }
        if ("alert:falling_block".equals(lastWorkCycleSummary)) {
            return "dialogue:alert:falling_block";
        }
        if (lastWorkCycleSummary.startsWith("alert:fire_spread:count=")) {
            String count = lastWorkCycleSummary.substring("alert:fire_spread:count=".length()).trim();
            return count.isBlank() ? "" : "dialogue:alert:fire_spread:count=" + count;
        }
        if (lastWorkCycleSummary.startsWith("inventory:critical:free=")) {
            String free = lastWorkCycleSummary.substring("inventory:critical:free=".length()).trim();
            return free.isBlank() ? "" : "dialogue:inventory:critical:free=" + free;
        }
        if (lastWorkCycleSummary.startsWith("inventory:low:free=")) {
            String free = lastWorkCycleSummary.substring("inventory:low:free=".length()).trim();
            return free.isBlank() ? "" : "dialogue:inventory:low:free=" + free;
        }
        if (lastWorkCycleSummary.startsWith("discovery:item_drop:count=")) {
            String count = lastWorkCycleSummary.substring("discovery:item_drop:count=".length()).trim();
            return count.isBlank() ? "" : "dialogue:discover:item_drop:count=" + count;
        }
        if (lastWorkCycleSummary.startsWith("alert:possible_explosion:damage=")) {
            String damage = lastWorkCycleSummary.substring("alert:possible_explosion:damage=".length()).trim();
            return damage.isBlank() ? "" : "dialogue:alert:possible_explosion:damage=" + damage;
        }
        if ("idle:stretch".equals(lastWorkCycleSummary)) {
            return "dialogue:idle:stretch";
        }
        if ("discovery:nether_portal".equals(lastWorkCycleSummary)) {
            return "dialogue:discover:nether_portal";
        }
        if ("prediction:mob_spawn_likely".equals(lastWorkCycleSummary)) {
            return "dialogue:prediction:mob_spawn_likely";
        }
        if (lastWorkCycleSummary.startsWith("discovery:structure:")) {
            String structure = lastWorkCycleSummary.substring("discovery:structure:".length()).trim();
            return structure.isBlank() ? "" : "dialogue:discover:structure=" + structure;
        }
        if ("player:death:nearby".equals(lastWorkCycleSummary)) {
            return "dialogue:player:death:nearby";
        }
        if (lastWorkCycleSummary.startsWith("status:effect:")) {
            String payload = lastWorkCycleSummary.substring("status:effect:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:status:effect:" + payload.replace(":duration=", ":duration=");
        }
        if ("action:seek_shelter:rain".equals(lastWorkCycleSummary)) {
            return "dialogue:action:seek_shelter:rain";
        }
        if ("suggest:sleep".equals(lastWorkCycleSummary)) {
            return "dialogue:suggest:sleep";
        }
        if (lastWorkCycleSummary.startsWith("nav:spawn_point:distance=")) {
            String distance = lastWorkCycleSummary.substring("nav:spawn_point:distance=".length()).trim();
            return distance.isBlank() ? "" : "dialogue:nav:spawn_point:distance=" + distance;
        }
        if (lastWorkCycleSummary.startsWith("warning:tool_break_soon:")) {
            String payload = lastWorkCycleSummary.substring("warning:tool_break_soon:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:warning:tool_break_soon:" + payload.replace(':', '=');
        }
        if (lastWorkCycleSummary.startsWith("alert:drowning:depth=")) {
            String depth = lastWorkCycleSummary.substring("alert:drowning:depth=".length()).trim();
            return depth.isBlank() ? "" : "dialogue:alert:drowning:depth=" + depth;
        }
        if (lastWorkCycleSummary.startsWith("status:work_efficiency:collected=")) {
            String collected = lastWorkCycleSummary.substring("status:work_efficiency:collected=".length()).trim();
            return collected.isBlank() ? "" : "dialogue:status:work_efficiency:collected=" + collected;
        }
        if (lastWorkCycleSummary.startsWith("discovery:xp_orbs:")) {
            String count = lastWorkCycleSummary.substring("discovery:xp_orbs:".length()).trim();
            return count.isBlank() ? "" : "dialogue:discover:xp_orbs:count=" + count;
        }
        if (lastWorkCycleSummary.startsWith("biome:entered:")) {
            String biome = lastWorkCycleSummary.substring("biome:entered:".length()).trim();
            return biome.isBlank() ? "" : "dialogue:biome:entered=" + biome;
        }
        if (lastWorkCycleSummary.startsWith("alert:creeper:distance=")) {
            String distance = lastWorkCycleSummary.substring("alert:creeper:distance=".length()).trim();
            return distance.isBlank() ? "" : "dialogue:alert:creeper:distance=" + distance;
        }
        if ("time:dusk".equals(lastWorkCycleSummary)) {
            return "dialogue:time:dusk";
        }
        if ("time:dawn".equals(lastWorkCycleSummary)) {
            return "dialogue:time:dawn";
        }
        if (lastWorkCycleSummary.startsWith("player:health_low:")) {
            String health = lastWorkCycleSummary.substring("player:health_low:".length()).trim();
            return health.isBlank() ? "" : "dialogue:player:health_low=" + health;
        }
        if ("player:health_recovered".equals(lastWorkCycleSummary)) {
            return "dialogue:player:health_recovered";
        }
        if ("player:far_away:worried".equals(lastWorkCycleSummary)) {
            return "dialogue:player:far_away:worried";
        }
        if ("player:returned:happy".equals(lastWorkCycleSummary)) {
            return "dialogue:player:returned:happy";
        }
        if ("weather:thunder_start".equals(lastWorkCycleSummary)) {
            return "dialogue:weather:thunder_start";
        }
        if ("weather:rain_start".equals(lastWorkCycleSummary)) {
            return "dialogue:weather:rain_start";
        }
        if ("weather:clear".equals(lastWorkCycleSummary)) {
            return "dialogue:weather:clear";
        }
        if (lastWorkCycleSummary.startsWith("status:zone_safety:")) {
            String safety = lastWorkCycleSummary.substring("status:zone_safety:".length()).trim();
            return safety.isBlank() ? "" : "dialogue:status:zone_safety=" + safety;
        }
        if (lastWorkCycleSummary.startsWith("autonomy:flee:danger=")) {
            String payload = lastWorkCycleSummary.substring("autonomy:flee:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:autonomy:flee:" + payload;
        }
        if (lastWorkCycleSummary.startsWith("suggest:village_nearby:villagers=")) {
            String villagers = lastWorkCycleSummary.substring("suggest:village_nearby:villagers=".length()).trim();
            return villagers.isBlank() ? "" : "dialogue:suggest:village_nearby:villagers=" + villagers;
        }
        if (lastWorkCycleSummary.startsWith("suggest:items_on_ground:count=")) {
            String count = lastWorkCycleSummary.substring("suggest:items_on_ground:count=".length()).trim();
            return count.isBlank() ? "" : "dialogue:suggest:items_on_ground:count=" + count;
        }
        if ("suggest:crops_ready".equals(lastWorkCycleSummary)) {
            return "dialogue:suggest:crops_ready";
        }
        if ("suggest:safe_night".equals(lastWorkCycleSummary)) {
            return "dialogue:suggest:safe_night";
        }
        if ("suggest:container_nearby".equals(lastWorkCycleSummary)) {
            return "dialogue:suggest:container_nearby";
        }
        if ("guard:returning".equals(lastWorkCycleSummary)) {
            return "dialogue:guard:returning";
        }
        if ("guard:holding".equals(lastWorkCycleSummary)) {
            return "dialogue:guard:holding";
        }
        if ("patrol:returning".equals(lastWorkCycleSummary)) {
            return "dialogue:patrol:returning";
        }
        if ("patrol:holding".equals(lastWorkCycleSummary)) {
            return "dialogue:patrol:holding";
        }
        if ("patrol:moving".equals(lastWorkCycleSummary)) {
            return "dialogue:patrol:moving";
        }
        if ("lead:regroup".equals(lastWorkCycleSummary)) {
            return "dialogue:lead:regroup";
        }
        if (lastWorkCycleSummary.startsWith("lead:found:")) {
            String label = lastWorkCycleSummary.substring("lead:found:".length()).trim();
            return label.isBlank() ? "" : "dialogue:lead:found:" + label;
        }
        if (lastWorkCycleSummary.startsWith("lead:advanced:")) {
            String label = lastWorkCycleSummary.substring("lead:advanced:".length()).trim();
            return label.isBlank() ? "" : "dialogue:lead:advanced:" + label;
        }
        if (lastWorkCycleSummary.startsWith("lead:retry:")) {
            String label = lastWorkCycleSummary.substring("lead:retry:".length()).trim();
            return label.isBlank() ? "" : "dialogue:lead:retry:" + label;
        }
        if (lastWorkCycleSummary.startsWith("lead:failed:")) {
            String label = lastWorkCycleSummary.substring("lead:failed:".length()).trim();
            return label.isBlank() ? "" : "dialogue:lead:failed:" + label;
        }
        if (lastWorkCycleSummary.startsWith("explore:found:")) {
            String label = lastWorkCycleSummary.substring("explore:found:".length()).trim();
            return label.isBlank() ? "" : "dialogue:explore:found:" + label;
        }
        if (lastWorkCycleSummary.startsWith("explore:empty:")) {
            String label = lastWorkCycleSummary.substring("explore:empty:".length()).trim();
            return label.isBlank() ? "" : "dialogue:explore:empty:" + label;
        }
        if (lastWorkCycleSummary.startsWith("explore:chain-gather:")) {
            String label = lastWorkCycleSummary.substring("explore:chain-gather:".length()).trim();
            return label.isBlank() ? "" : "dialogue:explore:chain_gather:" + label;
        }
        if (lastWorkCycleSummary.startsWith("explore:retry:")) {
            String label = lastWorkCycleSummary.substring("explore:retry:".length()).trim();
            return label.isBlank() ? "" : "dialogue:explore:retry:" + label;
        }
        if (lastWorkCycleSummary.startsWith("explore:failed:")) {
            String label = lastWorkCycleSummary.substring("explore:failed:".length()).trim();
            return label.isBlank() ? "" : "dialogue:explore:failed:" + label;
        }
        if (lastWorkCycleSummary.startsWith("survival_recover:arrived:")) {
            String mode = lastWorkCycleSummary.substring("survival_recover:arrived:".length()).trim();
            return mode.isBlank() ? "" : "dialogue:survival_recover:arrived:" + mode;
        }
        if (lastWorkCycleSummary.startsWith("survival_recover:moving:")) {
            String mode = lastWorkCycleSummary.substring("survival_recover:moving:".length()).trim();
            return mode.isBlank() ? "" : "dialogue:survival_recover:moving:" + mode;
        }
        if ("survival_recover:fallback-owner".equals(lastWorkCycleSummary)) {
            return "dialogue:survival_recover:fallback_owner";
        }
        if ("combat:callout:victory".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:callout:victory";
        }
        if ("combat:callout:engage".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:callout:engage";
        }
        if ("combat:shield:block".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:shield:block";
        }
        if ("combat:shield:raised".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:shield:raised";
        }
        if (lastWorkCycleSummary.startsWith("combat:callout:low_health:")) {
            String health = lastWorkCycleSummary.substring("combat:callout:low_health:".length()).trim();
            return health.isBlank() ? "" : "dialogue:combat:callout:low_health=" + health;
        }
        if (lastWorkCycleSummary.startsWith("combat:callout:half_health:")) {
            String health = lastWorkCycleSummary.substring("combat:callout:half_health:".length()).trim();
            return health.isBlank() ? "" : "dialogue:combat:callout:half_health=" + health;
        }
        if (lastWorkCycleSummary.startsWith("combat:cooldown:progress=")) {
            String progress = lastWorkCycleSummary.substring("combat:cooldown:progress=".length()).trim();
            return progress.isBlank() ? "" : "dialogue:combat:cooldown:progress=" + progress;
        }
        if (lastWorkCycleSummary.startsWith("combat:creeper:retreat")) {
            String fuse = statusTokenValue(lastWorkCycleSummary, "fuse=", null);
            return fuse.isBlank()
                ? "dialogue:combat:creeper:retreat"
                : "dialogue:combat:creeper:retreat:fuse=" + fuse;
        }
        if ("combat:creeper:reposition".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:creeper:reposition";
        }
        if ("combat:creeper:ranged_ready".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:creeper:ranged_ready";
        }
        if (lastWorkCycleSummary.startsWith("alert:hostile_group:count=")) {
            String count = lastWorkCycleSummary.substring("alert:hostile_group:count=".length()).trim();
            return count.isBlank() ? "" : "dialogue:alert:hostile_group:count=" + count;
        }
        if (lastWorkCycleSummary.startsWith("idle:activity:")) {
            String activity = lastWorkCycleSummary.substring("idle:activity:".length()).trim();
            return activity.isBlank() ? "" : "dialogue:idle:activity=" + activity;
        }
        if (lastWorkCycleSummary.startsWith("player:activity:")) {
            String activity = lastWorkCycleSummary.substring("player:activity:".length()).trim();
            return activity.isBlank() ? "" : "dialogue:player:activity=" + activity;
        }
        if (lastWorkCycleSummary.startsWith("follow_recovery:move:stationary=")) {
            String ticks = lastWorkCycleSummary.substring("follow_recovery:move:stationary=".length()).trim();
            return ticks.isBlank() ? "" : "dialogue:follow_recovery:move:stationary=" + ticks;
        }
        if (lastWorkCycleSummary.startsWith("follow_recovery:jump:stationary=")) {
            String ticks = lastWorkCycleSummary.substring("follow_recovery:jump:stationary=".length()).trim();
            return ticks.isBlank() ? "" : "dialogue:follow_recovery:jump:stationary=" + ticks;
        }
        if (lastWorkCycleSummary.startsWith("follow_recovery:teleport:stationary=")) {
            String ticks = lastWorkCycleSummary.substring("follow_recovery:teleport:stationary=".length()).trim();
            return ticks.isBlank() ? "" : "dialogue:follow_recovery:teleport:stationary=" + ticks;
        }
        if (lastWorkCycleSummary.startsWith("follow_recovery:reroute:stationary=")) {
            String ticks = lastWorkCycleSummary.substring("follow_recovery:reroute:stationary=".length()).trim();
            return ticks.isBlank() ? "" : "dialogue:follow_recovery:reroute:stationary=" + ticks;
        }
        if (lastWorkCycleSummary.startsWith("follow_recovery:break_obstacle:stationary=")) {
            String ticks = lastWorkCycleSummary.substring("follow_recovery:break_obstacle:stationary=".length()).trim();
            return ticks.isBlank() ? "" : "dialogue:follow_recovery:break_obstacle:stationary=" + ticks;
        }
        if (lastWorkCycleSummary.startsWith("player_command:override:")
            || lastWorkCycleSummary.startsWith("player_command:interrupt:")) {
            return "dialogue:command:acknowledge";
        }
        if (lastWorkCycleSummary.startsWith("combat:sound:")) {
            return "dialogue:" + lastWorkCycleSummary;
        }
        if ("combat:lost_target:search".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:lost_target:search";
        }
        if ("combat:lost_target:gone".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:lost_target:gone";
        }
        if ("night_safety:follow_owner".equals(lastWorkCycleSummary)) {
            return "dialogue:night_safety:follow_owner";
        }
        if ("night_safety:hold_near_owner".equals(lastWorkCycleSummary)) {
            return "dialogue:night_safety:hold_near_owner";
        }
        if ("dimension:entered_end".equals(lastWorkCycleSummary)) {
            return "dialogue:dimension:entered_end";
        }
        if ("dimension:left_end".equals(lastWorkCycleSummary)) {
            return "dialogue:dimension:left_end";
        }
        if ("dimension:entered_nether".equals(lastWorkCycleSummary)) {
            return "dialogue:dimension:entered_nether";
        }
        if ("dimension:left_nether".equals(lastWorkCycleSummary)) {
            return "dialogue:dimension:left_nether";
        }
        if ("observation:snow_terrain".equals(lastWorkCycleSummary)) {
            return "dialogue:observe:snow_terrain";
        }
        if (lastWorkCycleSummary.startsWith("combat:environment:")) {
            String environment = lastWorkCycleSummary.substring("combat:environment:".length()).trim();
            return environment.isBlank() ? "" : "dialogue:combat:environment=" + environment;
        }
        if (lastWorkCycleSummary.startsWith("combat:defense:")) {
            String defense = lastWorkCycleSummary.substring("combat:defense:".length()).trim();
            return defense.isBlank() ? "" : "dialogue:combat:defense=" + defense;
        }
        if (lastWorkCycleSummary.startsWith("combat:lure:")) {
            String lure = lastWorkCycleSummary.substring("combat:lure:".length()).trim();
            return lure.isBlank() ? "" : "dialogue:combat:lure=" + lure;
        }
        if (lastWorkCycleSummary.startsWith("combat:item:")) {
            String item = lastWorkCycleSummary.substring("combat:item:".length()).trim();
            return item.isBlank() ? "" : "dialogue:combat:item=" + item;
        }
        if (lastWorkCycleSummary.startsWith("combat:weapon:")) {
            String weapon = lastWorkCycleSummary.substring("combat:weapon:".length()).trim();
            return weapon.isBlank() ? "" : "dialogue:combat:weapon=" + weapon;
        }
        if ("combat:evasion:zigzag".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:evasion:zigzag";
        }
        if ("combat:terrain:high_ground".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:terrain:high_ground";
        }
        if (lastWorkCycleSummary.startsWith("combat:mob_specific:")) {
            String payload = lastWorkCycleSummary.substring("combat:mob_specific:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:combat:mob_specific=" + payload;
        }
        if (lastWorkCycleSummary.startsWith("combat:post_recover:wait=")) {
            String ticks = lastWorkCycleSummary.substring("combat:post_recover:wait=".length()).trim();
            return ticks.isBlank() ? "" : "dialogue:combat:post_recover:wait=" + ticks;
        }
        if (lastWorkCycleSummary.startsWith("combat:post_loot:radius=")) {
            String payload = lastWorkCycleSummary.substring("combat:post_loot:radius=".length()).trim();
            return payload.isBlank() ? "" : "dialogue:combat:post_loot:radius=" + payload;
        }
        if (lastWorkCycleSummary.startsWith("combat:stats:mob=")) {
            String mob = lastWorkCycleSummary.substring("combat:stats:mob=".length()).trim();
            return mob.isBlank() ? "" : "dialogue:combat:stats:mob=" + mob;
        }
        if (lastWorkCycleSummary.startsWith("combat:style:")) {
            String payload = lastWorkCycleSummary.substring("combat:style:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:combat:style=" + payload;
        }
        if (lastWorkCycleSummary.startsWith("combat:inventory:top=")) {
            String item = lastWorkCycleSummary.substring("combat:inventory:top=".length()).trim();
            return item.isBlank() ? "" : "dialogue:combat:inventory:top=" + item;
        }
        if (lastWorkCycleSummary.startsWith("combat:experience:mob=")) {
            String payload = lastWorkCycleSummary.substring("combat:experience:mob=".length()).trim();
            return payload.isBlank() ? "" : "dialogue:combat:experience:mob=" + payload;
        }
        if ("combat:strategy:flank".equals(lastWorkCycleSummary)) {
            return "dialogue:combat:strategy:flank";
        }
        return "";
    }

    private static String structuredDiscoveryStatusForTest(String lastWorkCycleSummary) {
        if (lastWorkCycleSummary == null || !lastWorkCycleSummary.startsWith("discovery:")) {
            return "";
        }
        if (lastWorkCycleSummary.startsWith("discovery:mob:")) {
            String mob = lastWorkCycleSummary.substring("discovery:mob:".length()).trim();
            return mob.isBlank() ? "" : "dialogue:discover:mob=" + mob;
        }
        if (lastWorkCycleSummary.startsWith("discovery:ore:")) {
            String ore = lastWorkCycleSummary.substring("discovery:ore:".length()).trim();
            return ore.isBlank() ? "" : "dialogue:discover:ore=" + ore;
        }
        if (lastWorkCycleSummary.startsWith("discovery:biome:")) {
            String biome = lastWorkCycleSummary.substring("discovery:biome:".length()).trim();
            return biome.isBlank() ? "" : "dialogue:discover:biome=" + biome;
        }
        if (lastWorkCycleSummary.startsWith("discovery:anomaly:")) {
            String anomaly = lastWorkCycleSummary.substring("discovery:anomaly:".length()).trim();
            return anomaly.isBlank() ? "" : "dialogue:discover:anomaly=" + anomaly;
        }
        if (lastWorkCycleSummary.startsWith("discovery:summary:")) {
            String payload = lastWorkCycleSummary.substring("discovery:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:" + payload;
        }
        if (lastWorkCycleSummary.startsWith("discovery:unexplored:")) {
            String payload = lastWorkCycleSummary.substring("discovery:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:" + payload;
        }
        if (lastWorkCycleSummary.startsWith("discovery:share:")) {
            String payload = lastWorkCycleSummary.substring("discovery:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:" + payload;
        }
        if (lastWorkCycleSummary.startsWith("discovery:followup:")) {
            String payload = lastWorkCycleSummary.substring("discovery:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:" + payload;
        }
        if (lastWorkCycleSummary.startsWith("discovery:danger:")) {
            String payload = lastWorkCycleSummary.substring("discovery:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:" + payload;
        }
        if (lastWorkCycleSummary.startsWith("discovery:catalog:")) {
            String payload = lastWorkCycleSummary.substring("discovery:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:" + payload;
        }
        if (lastWorkCycleSummary.startsWith("discovery:avoid:")) {
            String payload = lastWorkCycleSummary.substring("discovery:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:" + payload;
        }
        if (lastWorkCycleSummary.startsWith("discovery:efficiency:")) {
            String payload = lastWorkCycleSummary.substring("discovery:".length()).trim();
            return payload.isBlank() ? "" : "dialogue:" + payload;
        }
        return "";
    }

    private static boolean isRecentCombat(CompanionEntity companion) {
        return companion != null
            && companion.getBehaviorSettings().getLastWorkCycleSummary().startsWith("combat:");
    }

    private String idleMonologueStatus(CompanionEntity companion, DialogueIntent intent, String alternative) {
        if (companion == null) {
            return idleMonologueStatus(
                false,
                intent == null ? "" : intent.originalMessage(),
                alternative
            );
        }
        if (isRecentCombat(companion) || (alternative != null && !alternative.isBlank())) {
            return "";
        }
        return this.monologueGenerator.generateMonologue(
            companion.getEmotionController().getCurrent(),
            companion.getBehaviorSettings().getSocialStyle(),
            intent == null ? "idle" : intent.originalMessage()
        );
    }

    private static String idleMonologueStatus(boolean recentCombat, String originalMessage, String alternative) {
        if (recentCombat || (alternative != null && !alternative.isBlank())) {
            return "";
        }
        String message = originalMessage == null ? "" : originalMessage;
        int seed = message.isBlank() ? 0 : message.hashCode();
        return new MonologueGenerator().getIdleMonologue(seed);
    }

    private static String sentimentResponseStatus(CompanionEntity companion, String originalMessage) {
        String message = originalMessage == null ? "" : originalMessage.trim();
        if (message.isBlank()) {
            return "";
        }
        if (PraiseDetector.isPraise(message)) {
            String classification = PraiseDetector.classifyPraise(message);
            String suffix = classification.contains("strong") ? "strong" : "mild";
            return "dialogue:praise_response:" + suffix;
        }
        if (CriticismDetector.isCriticism(message)) {
            return "dialogue:criticism_response:detected";
        }
        return "";
    }

    private static String humorStatus(String originalMessage, boolean recentCombat, String alternative) {
        String message = originalMessage == null ? "" : originalMessage.trim();
        if (message.isBlank() || recentCombat || (alternative != null && !alternative.isBlank())) {
            return "";
        }
        if (!HumorInjector.isAppropriate(false, false) || PraiseDetector.isPraise(message) || CriticismDetector.isCriticism(message)) {
            return "";
        }
        Random random = new Random(message.hashCode());
        return HumorInjector.shouldInjectHumor(random) ? HumorInjector.selectHumorCode(random) : "";
    }

    private static String workSummaryStatus(String lastWorkCycleSummary) {
        return workSummaryStatusForTest(lastWorkCycleSummary);
    }

    private String latestFailureAlternative(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        return companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
            .map(result -> buildFailureAlternative(companion, result.outcomeKind(), result.success()))
            .orElse("");
    }

    private String buildFailureAlternative(CompanionEntity companion, String outcomeKind, boolean success) {
        if (success) {
            return "";
        }
        String failureResponse = this.failureResponseVariator.getFailureResponse(
            outcomeKind,
            companion.getEmotionController().getCurrent(),
            companion.getBehaviorSettings().getSocialStyle(),
            companion.getRelationshipState().dialogueToneCode(),
            companion.getRelationshipState().trust()
        );
        return joinStatuses(
            failureResponse,
            latestFailureAlternativeForTest(outcomeKind, false),
            AlternativeSuggestionEngine.suggestAlternative(
                outcomeKind,
                companion.getEmotionController().getCurrent(),
                companion.getBehaviorSettings().getSocialStyle()
            )
        );
    }

    private String latestRelationshipStatus(CompanionEntity companion) {
        java.util.List<RelationshipEventLogger.RelationshipEvent> events = companion.getRelationshipState().recentEvents(1);
        String eventType = events.isEmpty() ? "" : events.get(events.size() - 1).eventType();
        return relationshipStatusForTest(eventType, companion.getRelationshipState().lastMilestoneCode());
    }

    private String latestRelationshipDelta(CompanionEntity companion) {
        java.util.List<RelationshipEventLogger.RelationshipEvent> events = companion.getRelationshipState().recentEvents(1);
        if (events.isEmpty()) {
            return "";
        }
        RelationshipEventLogger.RelationshipEvent event = events.get(events.size() - 1);
        return relationshipDeltaStatusForTest(
            event.eventType(),
            event.trustBefore(),
            event.trustAfter(),
            event.familiarityBefore(),
            event.familiarityAfter()
        );
    }

    private String preciseHealthStatus(CompanionEntity companion, ServerPlayerEntity player) {
        float companionHealth = companion == null ? 0.0F : companion.getHealth();
        float playerHealth = player == null ? 0.0F : player.getHealth();
        return preciseHealthStatusForTest(companionHealth, playerHealth);
    }

    private String quantitativeHealthStatus(CompanionEntity companion, ServerPlayerEntity player) {
        float companionHealth = companion == null ? 0.0F : companion.getHealth();
        float companionMaxHealth = companion == null ? 0.0F : companion.getMaxHealth();
        float playerHealth = player == null ? 0.0F : player.getHealth();
        float playerMaxHealth = player == null ? 0.0F : player.getMaxHealth();
        return quantitativeHealthStatusForTest(companionHealth, companionMaxHealth, playerHealth, playerMaxHealth);
    }

    private String quantitativeDistanceStatus(CompanionEntity companion) {
        if (companion == null || companion.getPerceptionSnapshot() == null) {
            return "";
        }
        return quantitativeDistanceStatusForTest(companion.getPerceptionSnapshot().ownerDistance());
    }

    private String inventoryCountStatus(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        String mainItemId = companion.getMainHandStack().isEmpty() ? "" : companion.getMainHandStack().getItem().toString().toLowerCase(Locale.ROOT);
        String offhandItemId = companion.getOffHandStack().isEmpty() ? "" : companion.getOffHandStack().getItem().toString().toLowerCase(Locale.ROOT);
        return inventoryCountStatusForTest(mainItemId, companion.getMainHandStack().getCount(), offhandItemId, companion.getOffHandStack().getCount());
    }

    private String updateAndCheckPlayerRecovery(ServerPlayerEntity player) {
        if (player == null) {
            return "";
        }
        float current = player.getMaxHealth() <= 0.0F ? 1.0F : player.getHealth() / player.getMaxHealth();
        Float previous = this.lastPlayerHealthRatioByPlayer.put(player.getUuid(), current);
        return previous == null ? "" : recoveryCareStatusForTest(previous, current);
    }

    private String buildMasteryStatus(CompanionEntity companion) {
        java.util.Map.Entry<String, Integer> top = companion.getMasteryTracker().getExperienceMap().entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .orElse(null);
        if (top == null) {
            return "";
        }
        return masteryStatusForTest(companion.getConfidenceTracker().getConfidence(), top.getKey(), top.getValue());
    }

    private String buildMasteryProgress(CompanionEntity companion) {
        java.util.Map.Entry<String, Integer> top = companion.getMasteryTracker().getExperienceMap().entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .orElse(null);
        if (top == null) {
            return "";
        }
        String level = companion.getMasteryTracker().getMasteryLevel(top.getValue());
        return masteryProgressForTest(top.getKey(), top.getValue(), level);
    }

    private String autonomousDecisionStatus(CompanionEntity companion) {
        String decision = autonomousDecisionStatusForTest(
            companion.getBehaviorSettings().getLastAutonomousDecision(),
            companion.getBehaviorSettings().getLastAutonomousDecisionScore(),
            companion.getBehaviorSettings().getLastAutonomousDecisionReason(),
            companion.getBehaviorSettings().getLastAutonomousDecisionComparison(),
            companion.getBehaviorSettings().getLastAutonomousCandidateSummary()
        );
        if (companion.getCompanionBrain() == null) {
            return decision;
        }
        dev.aicompanion.mod.ai.AutonomousActivityController controller = companion.getCompanionBrain().getAutonomousActivityController();
        String activity = controller.currentActivityStatusCode();
        String event = controller.recentAutonomyEventCodes(1).stream().findFirst().orElse("");
        String stats = controller.recentActivityStatCodes(1).stream().findFirst().orElse("");
        return joinStatuses(decision, activity, event, stats);
    }

    private static String statusTokenValue(String source, String prefix, String terminator) {
        if (source == null || prefix == null || prefix.isBlank()) {
            return "";
        }
        int start = source.indexOf(prefix);
        if (start < 0) {
            return "";
        }
        int valueStart = start + prefix.length();
        int valueEnd = terminator == null || terminator.isBlank() ? -1 : source.indexOf(terminator, valueStart);
        String value = valueEnd < 0 ? source.substring(valueStart) : source.substring(valueStart, valueEnd);
        return sanitizeStatusValue(value);
    }

    private String runtimeStateStatus(CompanionEntity companion) {
        return runtimeStateStatusForTest(
            companion.getBehaviorSettings().getCurrentDirective().name(),
            companion.getBehaviorSettings().isStandbyMode(),
            companion.getTaskQueue().isPaused(),
            companion.getTaskQueue().snapshot().size(),
            companion.getBehaviorSettings().getLastDangerScore(),
            companion.getBehaviorSettings().getLastInventorySummary(),
            companion.getBehaviorSettings().getLatestVerifiedRuntimeResult().orElse(null)
        );
    }

    private String runtimeProfileStatus(CompanionEntity companion) {
        return runtimeProfileStatusForTest(
            companion.getBehaviorSettings().getTalkativeness().name(),
            companion.getBehaviorSettings().getAggression().name(),
            companion.getBehaviorSettings().getAutonomy().name(),
            companion.getBehaviorSettings().isAskBeforeBuilding(),
            companion.getBehaviorSettings().isLearningMode(),
            companion.getBehaviorSettings().isTeachMode(),
            companion.getBehaviorSettings().isVoiceRepliesEnabled(),
            companion.getBehaviorSettings().isSubtitleRepliesEnabled(),
            companion.getBehaviorSettings().getRequestedFollowDistanceOverride(),
            companion.getBehaviorSettings().getRequestedExplorationTarget(),
            companion.getBehaviorSettings().getRequestedRecoveryMode(),
            companion.getBehaviorSettings().getRequestedCombatTarget(),
            companion.getBehaviorSettings().isRequestedCombatNearbyOnly(),
            companion.getBehaviorSettings().getRequestedAnimalAction(),
            companion.getBehaviorSettings().getRequestedAnimalTarget(),
            companion.getBehaviorSettings().getRequestedTradeAction(),
            companion.getBehaviorSettings().getRequestedTradeTarget(),
            companion.getBehaviorSettings().getRequestedUtilityAction(),
            companion.getBehaviorSettings().getRequestedUtilityTarget()
        );
    }

    private String requestStatus(CompanionEntity companion) {
        return requestStatusForTest(
            companion.getBehaviorSettings().getRequestedBuild(),
            companion.getBehaviorSettings().getRequestedResource(),
            companion.getBehaviorSettings().getRequestedResourceAmount(),
            companion.getBehaviorSettings().getRequestedTerrainTask(),
            companion.getBehaviorSettings().getRequestedInventoryAction(),
            companion.getBehaviorSettings().getRequestedInventoryTarget(),
            companion.getBehaviorSettings().getRequestedInventoryAmount(),
            companion.getBehaviorSettings().getRequestedInventoryContainerType(),
            companion.getBehaviorSettings().getRequestedInventoryStorageCategory(),
            companion.getBehaviorSettings().getRequestedInventoryStorageReason(),
            companion.getBehaviorSettings().getRequestedInventoryStorageTarget(),
            companion.getBehaviorSettings().getRequestedCraftAction(),
            companion.getBehaviorSettings().getRequestedCraftTarget(),
            companion.getBehaviorSettings().getRequestedFarmingAction(),
            companion.getBehaviorSettings().getRequestedFarmingTarget(),
            companion.getBehaviorSettings().isRequestedFarmingReplant(),
            companion.getBehaviorSettings().getPreferredIdleDirective().name(),
            companion.getBehaviorSettings().hasRequestedGuardAnchor(),
            formatBlockPos(companion.getBehaviorSettings().getRequestedGuardAnchor()),
            companion.getBehaviorSettings().getRequestedGuardRadius(),
            companion.getBehaviorSettings().getRequestedGuardLocation(),
            companion.getBehaviorSettings().getRequestedTerrainAnchor() != null,
            formatBlockPos(companion.getBehaviorSettings().getRequestedTerrainAnchor()),
            companion.getBehaviorSettings().isRequestedLeadMode()
        );
    }

    private static String formatBlockPos(BlockPos pos) {
        if (pos == null) {
            return "";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String plannerStatus(CompanionEntity companion) {
        return plannerStatusForTest(
            companion.getBehaviorSettings().getPlannerRetrievedBundleKey(),
            companion.getBehaviorSettings().getPlannerRetrievedBundleSummary(),
            companion.getBehaviorSettings().getPlannerRetrievedMemories().size(),
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentKeys().size(),
            companion.getBehaviorSettings().getPlannerReliedMemoryComponentSummaries().size(),
            companion.getBehaviorSettings().getPlannerActionClusterBindings().size(),
            companion.getBehaviorSettings().getPlayerCommandHoldUntilTick(),
            companion.getBehaviorSettings().getLastPlayerCommandTick()
        );
    }

    private String plannerCompletionStatus(CompanionEntity companion) {
        return plannerCompletionStatusForTest(
            companion.getBehaviorSettings().getCompletedPlannerRetrievedBundleKey(),
            companion.getBehaviorSettings().getCompletedPlannerRetrievedBundleSummary(),
            companion.getBehaviorSettings().getCompletedPlannerRetrievedMemories().size(),
            companion.getBehaviorSettings().getCompletedPlannerReliedMemoryComponentKeys().size(),
            companion.getBehaviorSettings().getCompletedPlannerReliedMemoryComponentSummaries().size(),
            companion.getBehaviorSettings().getCompletedPlannerActionClusterBindings().size(),
            companion.getBehaviorSettings().getDecisionHistory().size()
        );
    }

    private String goalStatus(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        String context = companion.getLongTermGoalManager().activeGoalContextCode();
        String stats = companion.getLongTermGoalManager().statisticsSummary();
        String event = companion.getLongTermGoalManager().lastEventCode();
        String memory = companion.getMemorySystem().summarizeGoalMemory(2);
        return joinStatuses(context, stats, event, memory);
    }

    private String buildStatus(CompanionEntity companion) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return "";
        }
        return joinStatuses(
            companion.getCompanionBrain().getBuildController().getBuildProgressStatusCode(),
            companion.getCompanionBrain().getBuildController().getBuildRuntimeStatusCode(),
            companion.getCompanionBrain().getBuildController().getBuildLearningStatusCode(),
            companion.getBuildObservationLearner().getLastStatus()
        );
    }

    private String digStatus(CompanionEntity companion) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return "";
        }
        return joinStatuses(
            companion.getCompanionBrain().getDigController().getRuntimeStatusCode(),
            companion.getCompanionBrain().getDigController().getDebugInfo(),
            companion.getCompanionBrain().getDigController().selfTest()
        );
    }

    private String memoryStats(CompanionEntity companion) {
        if (companion == null) {
            return "";
        }
        return companion.getMemorySystem().getMemoryStatsSummary();
    }

    private String utilityStatus(CompanionEntity companion) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return "";
        }
        java.util.Map<String, String> context = companion.getCompanionBrain().getUtilityTaskController().getUtilityContextForDialogue(companion.getWorld().getTime());
        return joinStatuses(
            context.getOrDefault("utility_status", ""),
            context.getOrDefault("utility_health", ""),
            "utility:torch_stock=" + context.getOrDefault("torch_stock", "0"),
            context.getOrDefault("recent_utility_event", ""),
            context.getOrDefault("last_torch", "").isBlank() ? "" : "utility:last_torch=" + context.get("last_torch")
        );
    }

    private String gatherStatus(CompanionEntity companion) {
        if (companion == null || companion.getCompanionBrain() == null) {
            return "";
        }
        java.util.Map<String, String> context = companion.getCompanionBrain().getGatherController().getGatherContextForDialogue(companion.getWorld().getTime());
        return joinStatuses(
            context.getOrDefault("gather_status", ""),
            context.getOrDefault("gather_priority", ""),
            context.getOrDefault("gather_event", ""),
            context.getOrDefault("gather_health", ""),
            context.getOrDefault("farm_health", ""),
            context.getOrDefault("animal_health", ""),
            context.getOrDefault("trade_health", ""),
            context.getOrDefault("utility_health", ""),
            context.getOrDefault("survival_health", "")
        );
    }

    private String runtimeDeltaStatus(CompanionEntity companion) {
        return runtimeDeltaStatusForTest(
            companion.getBehaviorSettings().getActiveRuntimeInventoryBaselineSummary(),
            companion.getBehaviorSettings().getActiveRuntimeDestinationBaselineSummary(),
            companion.getBehaviorSettings().getLastRuntimeInventoryDeltaSummary(),
            companion.getBehaviorSettings().getLastRuntimeDestinationDeltaSummary(),
            companion.getBehaviorSettings().getLastRuntimeResult().orElse(null)
        );
    }

    private String runtimeDialogueStatus(CompanionEntity companion) {
        RuntimeTaskResult verified = companion.getBehaviorSettings().getLatestVerifiedRuntimeResult().orElse(null);
        java.util.List<String> history = companion.getBehaviorSettings().getDecisionHistory();
        String latestHistory = history.isEmpty() ? "" : history.get(history.size() - 1);
        return runtimeDialogueStatusForTest(
            companion.getBehaviorSettings().getLastDialogueReply(),
            companion.getBehaviorSettings().getLastDialogueContextSummary(),
            verified == null ? "" : verified.outcomeKind(),
            verified != null && verified.success(),
            verified == null ? "" : verified.detail(),
            latestHistory
        );
    }

    private static String sanitizeStatusValue(String value) {
        return value == null ? "" : value.trim().replace(' ', '_');
    }

    private static String playerContextStatus(String originalMessage) {
        if (originalMessage == null || originalMessage.isBlank()) {
            return "";
        }
        int contextStart = originalMessage.indexOf("player_context=");
        if (contextStart < 0) {
            return "";
        }
        String context = originalMessage.substring(contextStart + "player_context=".length()).trim();
        if (context.isBlank()) {
            return "";
        }
        int mentionsIndex = context.indexOf(" mentions=");
        if (mentionsIndex >= 0) {
            context = context.substring(0, mentionsIndex).trim();
        }
        String nicknameStatus = "";
        String giftStatus = "";
        String dislikeStatus = "";
        String activityStatus = "";
        String preferenceStatus = "";
        for (String rawEntry : context.split(",")) {
            String entry = rawEntry == null ? "" : rawEntry.trim();
            if (entry.startsWith("activity=")) {
                String activity = entry.substring("activity=".length()).trim();
                if (!activity.isBlank()) {
                    activityStatus = "dialogue:player_context:activity=" + activity;
                }
            } else if (entry.startsWith("preference=")) {
                String preference = entry.substring("preference=".length()).trim();
                if (!preference.isBlank()) {
                    preferenceStatus = "dialogue:player_context:preference=" + preference;
                }
            } else if (entry.startsWith("nickname=")) {
                String nickname = entry.substring("nickname=".length()).trim();
                if (!nickname.isBlank()) {
                    nicknameStatus = "dialogue:player_context:nickname=" + nickname;
                }
            } else if (entry.startsWith("gifted=")) {
                String gifted = entry.substring("gifted=".length()).trim();
                if (!gifted.isBlank()) {
                    giftStatus = "dialogue:player_context:gifted=" + gifted;
                }
            } else if (entry.equals("dislikes_known=true")) {
                dislikeStatus = "dialogue:player_context:dislikes_known";
            }
        }
        return joinStatuses(activityStatus, preferenceStatus, nicknameStatus, giftStatus, dislikeStatus);
    }

    private static String joinStatuses(String... parts) {
        return String.join("|", java.util.Arrays.stream(parts)
            .filter(part -> part != null && !part.isBlank())
            .toList());
    }

    private String formatTaskQueueReply(CompanionEntity companion) {
        List<CompanionTask> tasks = companion.getTaskQueue().snapshot();
        if (tasks.isEmpty()) {
            if (companion.getBehaviorSettings().isStandbyMode()) {
                return ResponseTemplateLoader.get("task_queue_standby_empty", TASK_QUEUE_STANDBY_EMPTY);
            }
            return companion.getTaskQueue().isPaused() ? ResponseTemplateLoader.get("task_queue_paused_empty", TASK_QUEUE_PAUSED_EMPTY) : ResponseTemplateLoader.get("task_queue_empty", TASK_QUEUE_EMPTY);
        }

        String queueState = companion.getTaskQueue().isPaused() ? ResponseTemplateLoader.get("task_queue_paused", TASK_QUEUE_PAUSED) : ResponseTemplateLoader.get("task_queue_running", TASK_QUEUE_RUNNING);
        if (companion.getBehaviorSettings().isStandbyMode()) {
            queueState = ResponseTemplateLoader.get("task_queue_standby", TASK_QUEUE_STANDBY);
        }
        CompanionTask head = tasks.get(0);
        String tail = tasks.stream()
            .skip(1)
            .limit(2)
            .map(this::describeTask)
            .collect(Collectors.joining(" -> "));
        StringBuilder reply = new StringBuilder(queueState)
            .append(ResponseTemplateLoader.get("task_head_prefix", TASK_HEAD_PREFIX))
            .append(describeTask(head))
            .append(ResponseTemplateLoader.get("task_head_suffix", TASK_HEAD_SUFFIX));
        if (!tail.isBlank()) {
            reply.append(ResponseTemplateLoader.get("task_tail_prefix", TASK_TAIL_PREFIX)).append(tail).append(ResponseTemplateLoader.get("task_tail_suffix", TASK_TAIL_SUFFIX));
        }
        companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
            .map(this::formatVerifiedRuntimeResult)
            .filter(result -> !result.isBlank())
            .ifPresent(result -> reply.append(" ").append(result));
        return reply.toString();
    }

    private String formatDiagnosticsReply(CompanionEntity companion) {
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
        VoiceRuntimeDiagnostics voiceDiagnostics = VoiceRuntimeDiagnostics.INSTANCE;
        String queueState = companion.getTaskQueue().isPaused() ? "paused" : "running";
        int queueSize = companion.getTaskQueue().snapshot().size();
        String decision = companion.getBehaviorSettings().getLastAutonomousDecision().isBlank()
            ? "none"
            : companion.getBehaviorSettings().getLastAutonomousDecision();
        return formatDiagnosticsSummary(
            diagnostics.lastInterpreterUsed(),
            diagnostics.lastFallbackReason(),
            diagnostics.lastParsedIntent(),
            queueState,
            queueSize,
            decision,
            companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
                .map(DynamicResponseGenerationAdapter::formatDiagnosticsRuntimeResult)
                .orElse("none"),
            diagnostics.lastImmediateAckLatencyMillis(),
            diagnostics.lastModelLatencyMillis(),
            diagnostics.lastEndToEndLatencyMillis(),
            diagnostics.lastProcessingOverheadMillis(),
            diagnostics.inFlightRejectCount(),
            voiceDiagnostics.lastAudioAckLatencyMillis(),
            voiceDiagnostics.lastSttLatencyMillis(),
            voiceDiagnostics.lastRouteLatencyMillis(),
            voiceDiagnostics.lastTtsLatencyMillis(),
            voiceDiagnostics.lastVoiceEndToEndMillis(),
            voiceDiagnostics.duplicateTranscriptSuppressions(),
            companion.getBehaviorSettings().getLastDangerScore()
        );
    }

    static String formatDiagnosticsSummary(
        String interpreter,
        String fallback,
        String lastIntent,
        String queueState,
        int queueSize,
        String decision,
        String runtimeResult,
        long ackMs,
        long modelMs,
        long totalMs,
        long overheadMs,
        long inFlightRejects,
        long voiceAckMs,
        long sttMs,
        long routeMs,
        long ttsMs,
        long voiceTotalMs,
        long duplicateTranscripts,
        double danger
    ) {
        return ResponseTemplateLoader.get("diagnostics_prefix", DIAGNOSTICS_PREFIX) + interpreter
            + ", fallback=" + fallback
            + ", last_intent=" + lastIntent
            + ", queue=" + queueState + "/" + queueSize
            + ", decision=" + decision
            + ", runtime=" + runtimeResult
            + ", ack_ms=" + ackMs
            + ", model_ms=" + modelMs
            + ", total_ms=" + totalMs
            + ", overhead_ms=" + overheadMs
            + ", inflight_rejects=" + inFlightRejects
            + ", voice_ack_ms=" + voiceAckMs
            + ", stt_ms=" + sttMs
            + ", route_ms=" + routeMs
            + ", tts_ms=" + ttsMs
            + ", voice_total_ms=" + voiceTotalMs
            + ", dup_transcripts=" + duplicateTranscripts
            + ", danger=" + String.format(Locale.ROOT, "%.1f", danger)
            + ".";
    }

    String formatVerifiedRuntimeResult(RuntimeTaskResult result) {
        if (result == null || result.detail().isBlank()) {
            return "";
        }
        String recency = result.recordedAtTick() >= 0 ? " tick=" + result.recordedAtTick() : "";
        if (result.success()) {
            String base = "방금 검증한 " + result.actionLabel() + " " + result.outcomeKind() + recency + " 결과는 " + result.detail() + ".";
            try {
                String successVariant = this.successResponseVariator.getSuccessResponse(
                    result.outcomeKind(), null, null);
                if (!successVariant.isBlank()) {
                    return base + " " + successVariant;
                }
            } catch (RuntimeException ignored) { /* fall through */ }
            return base;
        }
        return "최근 검증한 " + result.actionLabel() + " " + result.outcomeKind() + recency + " 실패는 " + result.detail() + ".";
    }

    static String formatDiagnosticsRuntimeResult(RuntimeTaskResult result) {
        if (result == null) {
            return "none";
        }
        String tick = result.recordedAtTick() >= 0 ? Long.toString(result.recordedAtTick()) : "na";
        String detail = sanitizeDiagnosticsValue(result.detail());
        return result.actionId().toLowerCase(Locale.ROOT)
            + ":" + sanitizeDiagnosticsValue(result.outcomeKind())
            + ":tick=" + tick
            + ":detail=" + detail;
    }

    private static String sanitizeDiagnosticsValue(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace(',', ';')
            .trim();
    }

    private String describeTask(CompanionTask task) {
        return switch (task.actionId()) {
            case "FOLLOW_PLAYER" -> describeFollowTask(task);
            case "GUARD_AREA" -> "주변 경계 지키기";
            case "PATROL_AREA" -> "주변 순찰";
            case "LEAD_WAY" -> describeLeadTask(task);
            case "WAIT" -> "대기";
            case "EXPLORE_AREA" -> "주변 탐색";
            case "GATHER_RESOURCE" -> "자원 수집";
            case "BUILD_STRUCTURE" -> "구조물 짓기";
            case "DIG_TERRAIN" -> "지형 파기";
            case "COMBAT_SUPPORT" -> "전투 지원";
            case "DELIVER_ITEMS_TO_PLAYER" -> "아이템 전달";
            case "STORE_ITEMS_IN_CONTAINER" -> "보관함 저장";
            case "RETRIEVE_ITEMS_FROM_CONTAINER" -> "보관함 회수";
            case "CRAFT_RECIPE" -> "제작";
            case "SMELT_ITEMS" -> "제련";
            case "PREPARE_FARMLAND" -> "밭 준비";
            case "RING_BELL" -> "종 울리기";
            case "PLAY_JUKEBOX" -> "주크박스 재생";
            case "PLANT_CROPS" -> "작물 심기";
            case "HARVEST_RIPE_CROPS" -> "작물 수확";
            default -> task.actionId().toLowerCase(Locale.ROOT);
        };
    }

    private String describeFollowTask(CompanionTask task) {
        String base = isKeepDistanceTask(task) ? "거리를 두고 따라가기" : "따라가기";
        String modifier = movementModifierLabel(task);
        String direction = movementDirectionLabel(task);
        if (modifier.isBlank() && direction.isBlank()) {
            return base;
        }
        return String.join(" ", List.of(modifier, direction, base).stream().filter(part -> part != null && !part.isBlank()).toList());
    }

    private String describeLeadTask(CompanionTask task) {
        String modifier = movementModifierLabel(task);
        String direction = movementDirectionLabel(task);
        if (modifier.isBlank() && direction.isBlank()) {
            return "앞장서 안내";
        }
        return String.join(" ", List.of(modifier, direction, "앞장서 안내").stream().filter(part -> part != null && !part.isBlank()).toList());
    }

    private boolean isKeepDistanceTask(CompanionTask task) {
        String distancePolicy = task.params().has("distance_policy")
            ? task.params().get("distance_policy").getAsString()
            : "";
        return "far".equalsIgnoreCase(distancePolicy)
            || "wide".equalsIgnoreCase(distancePolicy)
            || task.params().has("distance_blocks");
    }

    private String movementModifierLabel(CompanionTask task) {
        if (!task.params().has("movement_modifier")) {
            return "";
        }
        return switch (task.params().get("movement_modifier").getAsString()) {
            case "modifier.fast" -> "빠르게";
            case "modifier.slow" -> "천천히";
            case "modifier.careful" -> "조심해서";
            default -> "";
        };
    }

    private String movementDirectionLabel(CompanionTask task) {
        String direction = task.params().has("movement_direction")
            ? task.params().get("movement_direction").getAsString()
            : (task.params().has("location") ? task.params().get("location").getAsString() : "");
        return switch (direction) {
            case "toward_player" -> "주인 쪽";
            case "back" -> "뒤쪽";
            case "left" -> "왼쪽";
            case "right" -> "오른쪽";
            case "up" -> "위쪽";
            case "down" -> "아래쪽";
            case "north" -> "북쪽";
            case "south" -> "남쪽";
            case "east" -> "동쪽";
            case "west" -> "서쪽";
            case "northeast" -> "북동쪽";
            case "northwest" -> "북서쪽";
            case "southeast" -> "남동쪽";
            case "southwest" -> "남서쪽";
            case "there" -> "그쪽";
            default -> "";
        };
    }
}
