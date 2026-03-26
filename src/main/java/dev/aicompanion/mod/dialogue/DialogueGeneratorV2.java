package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.diagnostic.RuntimeStats;
import dev.aicompanion.mod.diagnostic.TruthChecker;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.SharedTruth;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.voice.VoiceSystem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Canonical DialogueGenerator (V2).
 * <p>
 * Manages a speech queue ({@link SpeechEnvelope}) and delivers one speech
 * per tick to the player's chat and/or the voice subsystem.
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Fast acknowledgment via template speech keys</li>
 *   <li>Direct text speech</li>
 *   <li>Async LLM-generated rich dialogue</li>
 *   <li>Per-tick delivery of the next queued speech</li>
 * </ul>
 * <p>
 * This class does NOT make behavior decisions.
 * Speech delivery does NOT block action execution.
 */
public final class DialogueGeneratorV2 {

    // ── Speech templates for fast-path acknowledgments ──────────────────────
    private static final Map<String, List<String>> SPEECH_TEMPLATES = Map.ofEntries(
        Map.entry("follow.ack", List.of("알겠어, 따라갈게!", "따라갈게~", "응, 가자!")),
        Map.entry("stay.ack", List.of("여기서 기다릴게.", "알겠어, 기다리고 있을게.", "응!")),
        Map.entry("eat.ack", List.of("밥 먹을게!", "냠냠~", "배고팠어!")),
        Map.entry("attack.ack", List.of("공격할게!", "가자!", "맡겨!")),
        Map.entry("defend.ack", List.of("지킬게!", "내가 막을게!", "방어 준비!")),
        Map.entry("flee.ack", List.of("도망가자!", "위험해!", "빨리!")),
        Map.entry("goto.ack", List.of("가는 중!", "알겠어, 이동할게.", "거기로 갈게!")),
        Map.entry("mine.ack", List.of("캘게!", "채굴 시작!", "열심히 파볼게!")),
        Map.entry("craft.ack", List.of("만들어볼게!", "제작 시작!", "뚝딱뚝딱~")),
        Map.entry("store.ack", List.of("넣어둘게!", "보관할게.", "정리 중~")),
        Map.entry("take.ack", List.of("가져올게!", "꺼내올게.", "잠깐만!")),
        Map.entry("give.ack", List.of("여기!", "줄게!", "받아!")),
        Map.entry("patrol.ack", List.of("순찰 시작!", "주변을 돌아볼게.", "알겠어!")),
        Map.entry("explore.ack", List.of("탐험 가자!", "신나겠다~", "가보자!")),
        Map.entry("scan.ack", List.of("주변을 살펴볼게.", "확인 중...", "두리번두리번")),
        Map.entry("emote.wave", List.of("안녕!", "반가워~", "여기야!")),
        Map.entry("emote.nod", List.of("응!", "그래!", "알겠어.")),
        Map.entry("emote.shake", List.of("아니야.", "안 돼.", "음...")),
        Map.entry("morning.greet", List.of("좋은 아침!", "잘 잤어?", "오늘도 화이팅!")),
        Map.entry("celebrate.success", List.of("해냈다!", "성공!", "야호~!")),
        Map.entry("stop.requires_cancel", List.of("알겠어, 멈출게.", "그만두고 기다릴게.", "멈췄어!")),
        Map.entry("idle.comment", List.of("심심하다...", "뭐 할까?", "...")),
        // Inventory & utility skills
        Map.entry("sort.ack", List.of("정리할게!", "인벤토리 정리 중~", "깔끔하게 해줄게!")),
        Map.entry("sort_inventory.ack", List.of("정리할게!", "인벤토리 정리 중~", "깔끔하게 해줄게!")),
        Map.entry("drop_item.ack", List.of("버릴게!", "놓을게.", "여기 둘게.")),
        Map.entry("pickup_items.ack", List.of("주울게!", "가져올게.", "잠깐만!")),
        Map.entry("accept_item.ack", List.of("고마워!", "받을게!", "잘 쓸게~")),
        Map.entry("return_item.ack", List.of("돌려줄게!", "여기!", "받아~")),
        Map.entry("equip_best_weapon.ack", List.of("무장할게!", "좋은 무기로 바꿀게.", "준비 완료!")),
        // Animal & farming skills
        Map.entry("breed.ack", List.of("번식시킬게!", "교배 시작~", "알겠어!")),
        Map.entry("feed.ack", List.of("먹이줄게!", "밥 줄게~", "알겠어!")),
        Map.entry("tame.ack", List.of("길들일게!", "친해져볼게~", "다가가볼게!")),
        Map.entry("shear.ack", List.of("깎을게!", "양털 깎기~", "알겠어!")),
        Map.entry("milk.ack", List.of("우유 짤게!", "잠깐만~", "알겠어!")),
        Map.entry("collect_eggs.ack", List.of("달걀 모을게!", "주울게~", "알겠어!")),
        Map.entry("harvest_crops.ack", List.of("수확할게!", "거둘게~", "알겠어!")),
        Map.entry("harvest_honey.ack", List.of("꿀 딸게!", "조심조심~", "알겠어!")),
        Map.entry("plant_seed.ack", List.of("심을게!", "씨앗 뿌릴게~", "알겠어!")),
        Map.entry("till_soil.ack", List.of("밭 갈게!", "경작 시작~", "알겠어!")),
        Map.entry("fish.ack", List.of("낚시할게!", "물고기 잡아볼게~", "기다려봐!")),
        // Building & utility skills
        Map.entry("build_structure.ack", List.of("지을게!", "건축 시작!", "알겠어!")),
        Map.entry("build_bridge.ack", List.of("다리 놓을게!", "건설 시작~", "알겠어!")),
        Map.entry("place_block.ack", List.of("놓을게!", "설치할게~", "알겠어!")),
        Map.entry("dig_area.ack", List.of("파볼게!", "굴착 시작!", "알겠어!")),
        Map.entry("light_area.ack", List.of("밝힐게!", "횃불 놓을게~", "알겠어!")),
        Map.entry("mine_block.ack", List.of("캘게!", "채굴 시작!", "열심히 파볼게!")),
        // Combat & movement skills
        Map.entry("guard_area.ack", List.of("경비 서겠어!", "지키고 있을게.", "맡겨!")),
        Map.entry("ride.ack", List.of("타볼게!", "올라탈게~", "알겠어!")),
        Map.entry("sleep.ack", List.of("잘게~", "굿나잇!", "자야지...")),
        Map.entry("find_villager.ack", List.of("주민 찾아볼게!", "어디 있을까~", "알겠어!")),
        Map.entry("trade.ack", List.of("거래할게!", "사러 갈게~", "알겠어!")),
        Map.entry("use_portal.ack", List.of("포탈 탈게!", "가보자!", "알겠어!")),
        Map.entry("smelt.ack", List.of("굽는 중!", "제련 시작~", "알겠어!")),
        Map.entry("cook.ack", List.of("요리할게!", "맛있게 만들어볼게~", "알겠어!")),
        Map.entry("brew.ack", List.of("양조할게!", "포션 만들게~", "알겠어!")),
        Map.entry("enchant.ack", List.of("인챈트할게!", "마법 부여 시작~", "알겠어!")),
        Map.entry("repair.ack", List.of("수리할게!", "고쳐볼게~", "알겠어!")),
        // System/error keys
        Map.entry("lifecycle.locked", List.of("잠깐만, 아직 준비 중이야...", "조금만 기다려줘.", "아직 초기화 중...")),
        Map.entry("error.unknown_skill", List.of("그건 못 하겠어...", "뭘 해야 하는지 모르겠어.", "음... 잘 모르겠어.")),
        Map.entry("busy.ack", List.of("지금 바빠!", "잠깐만, 하는 중이야.", "조금만 기다려!"))
    );

    // ── State ───────────────────────────────────────────────────────────────
    private final Deque<SpeechEnvelope> pending = new ArrayDeque<>();
    private final DialogueModelClient llmClient;
    private final ResponseLengthAdapter responseLengthAdapter = new ResponseLengthAdapter();
    private volatile SharedTruth latestTruth;

    // ── Diagnostic systems (optional, set from BrainV2) ─────────────────────
    private TruthChecker truthChecker;
    private RuntimeStats runtimeStats;
    private SkillResult lastKnownResult;
    private Map<ControlLane, ControlArbiter.LaneClaim> lastLaneClaims;

    // ── Construction ────────────────────────────────────────────────────────

    /**
     * Creates a DialogueGeneratorV2 with the given LLM client for async speech generation.
     *
     * @param llmClient the LLM client for generating rich dialogue, or null for template-only mode
     */
    public DialogueGeneratorV2(DialogueModelClient llmClient) {
        this.llmClient = llmClient;
    }

    /**
     * Creates a DialogueGeneratorV2 in template-only mode (no LLM).
     */
    public DialogueGeneratorV2() {
        this(null);
    }

    /**
     * Attaches diagnostic systems for truth-checking speech.
     * Must be called from CompanionBrainV2 during init.
     */
    public void setDiagnostics(TruthChecker truthChecker, RuntimeStats runtimeStats) {
        this.truthChecker = truthChecker;
        this.runtimeStats = runtimeStats;
    }

    /**
     * Updates the latest skill result and lane claims for truth-checking.
     * Called from CompanionBrainV2 before speech delivery tick.
     */
    public void updateDiagnosticState(SkillResult lastResult, Map<ControlLane, ControlArbiter.LaneClaim> laneClaims) {
        this.lastKnownResult = lastResult;
        this.lastLaneClaims = laneClaims;
    }

    // ── Enqueue methods ─────────────────────────────────────────────────────

    /**
     * Enqueues a template-based fast acknowledgment speech.
     * Picks a random variant from the template list for the given key.
     *
     * @param speechKey template key (e.g. "follow.ack", "eat.ack")
     * @param companion the companion speaking
     */
    public void enqueueAck(String speechKey, CompanionEntity companion) {
        String text = chooseAckText(speechKey, companion);
        pending.addLast(new SpeechEnvelope(text, text, "neutral", true, true, "TEMPLATE", speechKey));
    }

    /**
     * Enqueues a direct text speech (not template-based).
     *
     * @param text     the exact text to speak
     * @param companion the companion speaking
     */
    public void enqueueSpeech(String text, CompanionEntity companion) {
        pending.addLast(SpeechEnvelope.direct(text, companion.getUuid()));
    }

    /**
     * Enqueues an async LLM-generated speech. Returns immediately.
     * The LLM result will be added to the queue when available.
     * Uses {@link ColdContext} to provide personality/memory context to the LLM.
     *
     * @param context   user-facing context string describing the situation
     * @param companion the companion speaking
     * @return a future that completes when the speech is enqueued (or fails)
     */
    public CompletableFuture<Void> enqueueGeneratedAsync(String context, CompanionEntity companion) {
        if (llmClient == null) {
            // Fallback: no LLM available, enqueue context as direct speech
            enqueueSpeech(context, companion);
            return CompletableFuture.completedFuture(null);
        }

        // Build a DialogueContext compatible with the existing DialogueModelClient
        net.minecraft.server.network.ServerPlayerEntity owner = companion.getOwnerPlayer();
        DialogueContext dialogueCtx = new DialogueContext(companion, owner, context);

        return CompletableFuture.supplyAsync(() -> {
            try {
                return llmClient.interpret(dialogueCtx);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("[DialogueGeneratorV2] LLM call failed: {}", e.getMessage());
                return java.util.Optional.<DialogueIntent>empty();
            }
        }).thenAccept(optionalIntent -> {
            if (optionalIntent.isPresent()) {
                DialogueIntent intent = optionalIntent.get();
                String reply = intent.generatedReply().orElse(context);
                pending.addLast(new SpeechEnvelope(reply, reply, "neutral", true, true, "LLM_PLAN", null));
            } else {
                // LLM returned no result; enqueue original context as fallback
                pending.addLast(new SpeechEnvelope(context, context, "neutral", true, true, "LLM_FALLBACK", null));
            }
        });
    }

    // ── Tick ─────────────────────────────────────────────────────────────────

    /**
     * Delivers the next pending speech to the player.
     * Called once per tick from CompanionBrainV2.
     * <p>
     * Chat is sent immediately. Voice is routed through {@link RoutedVoiceSystem}
     * if available.
     *
     * @param companion the companion speaking
     */
    public void tickPendingSpeech(CompanionEntity companion) {
        // Deliver up to 3 pending speeches per tick to prevent queue backup
        int delivered = 0;
        while (delivered < 3) {
            SpeechEnvelope next = pending.pollFirst();
            if (next == null) break;

            // [TRACE] Speech emission logging
            if (next.hasChat() && next.chatText() != null) {
                if ("TEMPLATE".equals(next.source())) {
                    AiCompanionMod.LOGGER.info("[TRACE] speech text=\"{}\" source=TEMPLATE key={}",
                        next.chatText(), next.sourceKey());
                } else {
                    AiCompanionMod.LOGGER.info("[TRACE] speech text=\"{}\" source={}",
                        next.chatText(), next.source());
                }
            }

            if (next.hasChat()) {
                deliverChat(companion, next.chatText());
            }

            if (next.hasVoice()) {
                deliverVoice(companion, next);
            }
            delivered++;
        }
    }

    // ── Query ───────────────────────────────────────────────────────────────

    /**
     * Returns the number of pending speeches in the queue.
     */
    public int pendingCount() {
        return pending.size();
    }

    /**
     * Returns true if the speech queue is empty.
     */
    public boolean isIdle() {
        return pending.isEmpty();
    }

    /**
     * Clears all pending speech. Used during lifecycle reset.
     */
    public void clearAll() {
        pending.clear();
    }

    // ── SharedTruth ─────────────────────────────────────────────────────────

    /**
     * Refreshes the SharedTruth snapshot from the companion's current state.
     * Called once per tick from CompanionBrainV2 before speech delivery.
     */
    public void refreshTruth(CompanionEntity companion) {
        try {
            this.latestTruth = SharedTruth.capture(companion);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueGeneratorV2] SharedTruth capture failed: {}", e.getMessage());
        }
    }

    /**
     * Returns the latest SharedTruth snapshot, or null if not yet captured.
     */
    public SharedTruth latestTruth() {
        return latestTruth;
    }

    // ── Internal delivery ───────────────────────────────────────────────────

    private void deliverChat(CompanionEntity companion, String text) {
        ServerPlayerEntity owner = resolveAudience(companion);
        if (owner == null || text == null || text.isBlank()) {
            return;
        }

        // Adapt response length based on combat state and social style
        String adaptedText = text;
        try {
            if (companion.isInCombat()) {
                adaptedText = responseLengthAdapter.adaptLength(text,
                    companion.getBehaviorSettings().getSocialStyle());
            } else {
                // Emotion-based length: short in danger, longer when happy
                var emotion = companion.getEmotionController() != null
                    ? companion.getEmotionController().getCurrent() : null;
                if (emotion != null) {
                    adaptedText = responseLengthAdapter.adaptLengthForEmotion(text, emotion);
                }
            }
            if (adaptedText != null && !adaptedText.isBlank()) {
                text = adaptedText;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueGeneratorV2] Length adaptation failed: {}", e.getMessage());
        }

        // Truth-check BEFORE delivery (diagnostic only, never blocks)
        if (truthChecker != null) {
            try {
                String currentSkill = latestTruth != null ? latestTruth.currentSkill() : "";
                var bb = companion.getBrainV2() != null ? companion.getBrainV2().runtimeBlackboard() : null;
                // Use enhanced check with SharedTruth when available
                java.util.List<TruthChecker.Violation> violations;
                if (latestTruth != null) {
                    violations = truthChecker.checkWithTruth(
                        text, latestTruth, lastKnownResult, bb, lastLaneClaims
                    );
                } else {
                    violations = truthChecker.check(
                        text, currentSkill, lastKnownResult, bb, lastLaneClaims
                    );
                }
                truthChecker.logAndRecord(violations, text, currentSkill, lastKnownResult, runtimeStats);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[TRUTH-CHECK] Check failed: {}", e.getMessage());
            }
        }

        String displayName = companion.getDisplayName().getString();
        owner.sendMessage(Text.literal("<" + displayName + "> " + text), false);
        recordDeliveredSpeech(companion, owner, text, "chat");
    }

    private void deliverVoice(CompanionEntity companion, SpeechEnvelope envelope) {
        VoiceSystem voiceSystem = AiCompanionMod.VOICE_SYSTEM;
        if (voiceSystem == null) {
            return;
        }
        ServerPlayerEntity owner = resolveAudience(companion);
        if (owner == null) {
            return;
        }
        String ttsText = envelope.ttsText() != null ? envelope.ttsText() : envelope.chatText();
        if (ttsText == null || ttsText.isBlank()) {
            return;
        }
        try {
            voiceSystem.queueReply(companion, owner, ttsText, false);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[DialogueGeneratorV2] Voice delivery failed: {}", e.getMessage());
        }
    }

    private String chooseAckText(String speechKey, CompanionEntity companion) {
        if (speechKey == null || speechKey.isBlank()) {
            // Extract skill name from key pattern "xxx.ack" if possible
            return "알겠어.";
        }

        SharedTruth truth = latestTruth != null ? latestTruth : SharedTruth.capture(companion);

        // 1) Prefer grounded ack from actual game state
        String grounded = groundedAck(speechKey, truth);
        if (grounded != null) {
            return grounded;
        }

        // 2) Fall back to templates as low-latency backup
        List<String> variants = SPEECH_TEMPLATES.get(speechKey);
        if (variants == null || variants.isEmpty()) {
            // No template for this key — build a minimal grounded fallback from the key itself
            String skillPart = speechKey.contains(".") ? speechKey.substring(0, speechKey.indexOf('.')) : speechKey;
            return skillPart.replace('_', ' ') + " 시작.";
        }

        String lastSpeech = truth != null ? truth.lastSpeechText() : "";
        if (variants.size() == 1) {
            return variants.getFirst();
        }

        for (int attempt = 0; attempt < Math.min(variants.size(), 4); attempt++) {
            String candidate = variants.get(ThreadLocalRandom.current().nextInt(variants.size()));
            if (!candidate.equals(lastSpeech)) {
                return candidate;
            }
        }
        return variants.getFirst();
    }

    /**
     * Generates a grounded acknowledgment from actual game state in SharedTruth.
     * Returns null if no grounded ack can be composed (falls back to template).
     */
    private String groundedAck(String speechKey, SharedTruth truth) {
        if (truth == null) return null;
        return switch (speechKey) {
            // Movement
            case "follow.ack" -> {
                String dest = truth.destination();
                yield (dest != null && !dest.isBlank())
                    ? "따라갈게, " + dest + " 쪽이지?"
                    : null;
            }
            case "goto.ack" -> {
                String dest = truth.destination();
                yield (dest != null && !dest.isBlank())
                    ? dest + " 쪽으로 갈게!"
                    : null;
            }
            // Mining
            case "mine_block.ack", "mine.ack" -> {
                String target = truth.currentTargetPos();
                yield (target != null && !target.isEmpty())
                    ? target + " 쪽으로 가서 캘게!"
                    : null;
            }
            // Combat & defense
            case "attack.ack", "defend.ack" -> {
                String threat = truth.nearestThreat();
                int count = truth.visibleThreatCount();
                if (threat != null && !"none".equals(threat)) {
                    yield threat + (count > 1 ? " 외 " + (count - 1) + "마리" : "") + " 상대할게!";
                }
                yield null;
            }
            case "flee.ack" -> {
                String threat = truth.nearestThreat();
                yield (threat != null && !"none".equals(threat))
                    ? threat + " 있어, 도망가자!"
                    : null;
            }
            // Guard
            case "guard_area.ack" -> {
                String poi = truth.nearbyPoiSummary();
                yield (poi != null && !poi.isEmpty())
                    ? "이 근처 지킬게! (" + poi.split(";")[0].trim() + ")"
                    : null;
            }
            // Exploration
            case "explore.ack" -> {
                String conf = truth.confidenceHint();
                yield "low".equals(conf)
                    ? "조심하면서 탐험해볼게..."
                    : null;
            }
            // Inventory state-aware
            case "eat.ack" -> {
                String inv = truth.inventorySummary();
                int food = 0;
                if (inv != null && inv.contains("[food]")) {
                    food = 1; // at least some food
                }
                yield food > 0 ? "먹을 거 있으니까 먹을게!" : null;
            }
            case "store.ack" -> {
                String inv = truth.inventorySummary();
                yield (inv != null && !inv.equals("empty") && !inv.equals("unknown"))
                    ? "정리할게, 인벤토리에 좀 있어."
                    : null;
            }
            // Morning greet — use actual time/weather/health data
            case "morning.greet" -> {
                String failure = truth.lastFailure();
                boolean hadTrouble = failure != null && !"NONE".equals(failure);
                yield hadTrouble
                    ? "아침이야... 어젯밤에 좀 힘들었어."
                    : null;
            }
            // Patrol with nearby info
            case "patrol.ack" -> {
                String poi = truth.nearbyPoiSummary();
                int threats = truth.visibleThreatCount();
                if (threats > 0) yield "주변에 적이 있어, 순찰하면서 살펴볼게.";
                yield (poi != null && !poi.isEmpty())
                    ? "이 근처 순찰할게."
                    : null;
            }
            // Scan with threat info
            case "scan.ack" -> {
                int threats = truth.visibleThreatCount();
                yield threats > 0
                    ? "주변에 적 " + threats + "마리 감지, 살펴볼게."
                    : null;
            }
            default -> null;
        };
    }

    private ServerPlayerEntity resolveAudience(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            return owner;
        }
        try {
            if (companion.getBrainV2() != null && companion.getBrainV2().runtimeBlackboard() != null) {
                UUID activeOwner = companion.getBrainV2().runtimeBlackboard().activeOwnerPlayerId();
                if (activeOwner != null && companion.getServer() != null) {
                    return companion.getServer().getPlayerManager().getPlayer(activeOwner);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void recordDeliveredSpeech(CompanionEntity companion, ServerPlayerEntity owner, String text, String source) {
        try {
            if (companion.getBrainV2() != null && companion.getBrainV2().runtimeBlackboard() != null) {
                companion.getBrainV2().runtimeBlackboard().recordSpeech(text, source);
            }
        } catch (Exception ignored) {
        }
        try {
            if (owner != null && companion.getConversationHistory() != null) {
                String playerMessage = "";
                try {
                    if (companion.getBrainV2() != null && companion.getBrainV2().runtimeBlackboard() != null) {
                        playerMessage = companion.getBrainV2().runtimeBlackboard().lastPlayerMessage();
                    }
                } catch (Exception ignored) {
                }
                if (playerMessage != null && !playerMessage.isBlank()) {
                    companion.getConversationHistory().recordExchange(owner.getUuid(), playerMessage, text, companion.getWorld().getTime());
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[DialogueGeneratorV2] Conversation history update failed: {}", e.getMessage());
        }
    }


    // ═════════════════════════════════════════════════════════════════════════
    // SpeechEnvelope — immutable speech unit
    // ═════════════════════════════════════════════════════════════════════════

    /**
     * An immutable envelope carrying chat text, TTS text, emotion hint,
     * and delivery channel flags.
     */
    public record SpeechEnvelope(
        String chatText,
        String ttsText,
        String emotionHint,
        boolean hasChat,
        boolean hasVoice,
        String source,
        String sourceKey
    ) {
        /**
         * Creates a template-based speech envelope.
         * Picks a random variant from {@link #SPEECH_TEMPLATES} for the given key.
         * Falls back to the key itself if no template is found.
         *
         * @param key       template key (e.g. "follow.ack")
         * @param speakerId companion UUID (reserved for future speaker disambiguation)
         */
        public static SpeechEnvelope template(String key, UUID speakerId) {
            List<String> variants = SPEECH_TEMPLATES.get(key);
            String text;
            if (variants != null && !variants.isEmpty()) {
                text = variants.get(ThreadLocalRandom.current().nextInt(variants.size()));
            } else {
                text = key;
            }
            return new SpeechEnvelope(text, text, "neutral", true, true, "TEMPLATE", key);
        }

        /**
         * Creates a direct-text speech envelope.
         *
         * @param text      the exact text to speak
         * @param speakerId companion UUID (reserved for future speaker disambiguation)
         */
        public static SpeechEnvelope direct(String text, UUID speakerId) {
            return new SpeechEnvelope(text, text, "neutral", true, true, "DIRECT", null);
        }

        /**
         * Creates a chat-only envelope (no TTS).
         */
        public static SpeechEnvelope chatOnly(String text, UUID speakerId) {
            return new SpeechEnvelope(text, null, "neutral", true, false, "DIRECT", null);
        }

        /**
         * Creates a voice-only envelope (no chat text).
         */
        public static SpeechEnvelope voiceOnly(String ttsText, UUID speakerId) {
            return new SpeechEnvelope(null, ttsText, "neutral", false, true, "DIRECT", null);
        }

        /**
         * Creates an envelope with explicit emotion hint.
         */
        public static SpeechEnvelope withEmotion(String text, String emotionHint, UUID speakerId) {
            return new SpeechEnvelope(text, text, emotionHint, true, true, "DIRECT", null);
        }

        public boolean hasChat() { return hasChat; }
        public boolean hasVoice() { return hasVoice; }
    }
}
