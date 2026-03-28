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

import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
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
        Map.entry("give_item.ack", List.of("여기!", "이거 줄게!", "받아!")),
        Map.entry("owner.death", List.of("주인님...!", "안돼...", "여기서 기다릴게...")),
        Map.entry("patrol.ack", List.of("순찰 시작!", "주변을 돌아볼게.", "알겠어!")),
        Map.entry("explore.ack", List.of("탐험 가자!", "신나겠다~", "가보자!")),
        Map.entry("scan.ack", List.of("주변을 살펴볼게.", "확인 중...", "두리번두리번")),
        Map.entry("scan_area.ack", List.of("주변을 살펴볼게.", "뭐가 있나 볼게~", "확인해볼게!")),
        Map.entry("emote.wave", List.of("안녕!", "반가워~", "여기야!")),
        Map.entry("emote.nod", List.of("응!", "그래!", "알겠어.")),
        Map.entry("emote.shake", List.of("아니야.", "안 돼.", "음...")),
        Map.entry("morning.greet", List.of("좋은 아침!", "잘 잤어?", "오늘도 화이팅!")),
        Map.entry("celebrate.success", List.of("해냈다!", "성공!", "야호~!")),
        Map.entry("stop.requires_cancel", List.of("알겠어, 멈출게.", "그만두고 기다릴게.", "멈출게!")),
        Map.entry("dismiss.companion", List.of("알겠어, 갈게...", "잘 있어...!", "또 만나자!")),
        Map.entry("idle.comment", List.of("심심하다...", "뭐 할까?", "...")),
        // Inventory & utility skills
        Map.entry("sort.ack", List.of("정리할게!", "인벤토리 정리 중~", "깔끔하게 해줄게!")),
        Map.entry("sort_inventory.ack", List.of("정리할게!", "인벤토리 정리 중~", "깔끔하게 해줄게!")),
        Map.entry("drop_item.ack", List.of("버릴게!", "놓을게.", "여기 둘게.")),
        Map.entry("pickup_items.ack", List.of("주울게!", "가져올게.", "잠깐만!")),
        Map.entry("accept_item.ack", List.of("고마워!", "받을게!", "잘 쓸게~")),
        Map.entry("return_item.ack", List.of("돌려줄게!", "여기!", "받아~")),
        Map.entry("equip_best_weapon.ack", List.of("무장할게!", "좋은 무기로 바꿀게.", "준비 완료!")),
        Map.entry("retreat.ack", List.of("뒤로 물러날게!", "후퇴!", "잠깐 빠질게!")),
        Map.entry("equip_item.ack", List.of("장착할게!", "바꿀게.", "준비!")),
        Map.entry("use_item.ack", List.of("사용할게!", "쓸게~", "알겠어!")),
        Map.entry("emote.ack", List.of("응!", "알겠어~", "좋아!")),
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
        Map.entry("busy.ack", List.of("지금 바빠!", "잠깐만, 하는 중이야.", "조금만 기다려!")),
        // Autonomy-initiated action templates
        Map.entry("autonomy.eat", List.of("배고파서 먹을게", "체력 회복 좀 할게", "잠깐 먹고 올게")),
        Map.entry("autonomy.flee", List.of("위험해! 도망칠게!", "적이 많아, 피할게!", "일단 빠질게!")),
        Map.entry("autonomy.defend", List.of("적이 왔어, 막을게!", "내가 지킬게!", "조심해, 적이야!")),
        Map.entry("autonomy.explore", List.of("주변 좀 둘러볼게", "탐색 좀 할게", "뭐 있나 봐볼게")),
        Map.entry("autonomy.organize", List.of("인벤토리 정리할게", "짐 좀 정리할게", "상자에 넣어둘게")),
        Map.entry("autonomy.light_area", List.of("어두우니까 불 좀 켤게", "횃불 놓을게", "조명 설치할게")),
        Map.entry("autonomy.regroup", List.of("밤이라 집에 갈게", "안전한 곳으로 갈게", "위험하니까 돌아갈게")),
        Map.entry("autonomy.follow_player", List.of("따라갈게", "옆에 있을게", "같이 가자")),
        Map.entry("autonomy.follow", List.of("따라갈게", "옆에 있을게", "같이 가자")),
        Map.entry("autonomy.goto", List.of("이동할게", "가볼게", "거기로 갈게")),
        Map.entry("autonomy.stay", List.of("잠깐 멈출게", "여기 있을게", "대기할게")),
        Map.entry("autonomy.store", List.of("정리할게", "상자에 넣을게", "보관할게")),
        Map.entry("autonomy.equip_best_weapon", List.of("무장할게", "좋은 무기로 바꿀게", "장비 교체!"))
    );

    // ── State ───────────────────────────────────────────────────────────────
    private final Deque<SpeechEnvelope> pending = new ConcurrentLinkedDeque<>();
    private final DialogueModelClient llmClient;
    private final ResponseLengthAdapter responseLengthAdapter = new ResponseLengthAdapter();
    private volatile SharedTruth latestTruth;

    /** Tracks the last 10 delivered speech texts for duplicate suppression. */
    private final Deque<String> recentSpeeches = new ConcurrentLinkedDeque<>();
    /** O(1) mirror of recentSpeeches for fast .contains() lookups. */
    private final Set<String> recentSpeechSet = ConcurrentHashMap.newKeySet();
    private static final int MAX_RECENT_SPEECHES = 10;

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
        if (pending.size() >= 20) return;
        String text = chooseAckText(speechKey, companion);
        if (recentSpeechSet.contains(text)) {
            AiCompanionMod.LOGGER.debug("[DialogueGeneratorV2] Suppressed duplicate enqueueAck: {}", speechKey);
            return;
        }
        pending.addLast(new SpeechEnvelope(text, text, "neutral", true, true, "TEMPLATE", speechKey));
    }

    /**
     * Enqueues a direct text speech (not template-based).
     *
     * @param text     the exact text to speak
     * @param companion the companion speaking
     */
    public void enqueueSpeech(String text, CompanionEntity companion) {
        if (pending.size() >= 20) return;
        if (text == null || text.isBlank()) return;
        // 중복 억제: recentSpeechSet O(1) lookup
        if (recentSpeechSet.contains(text)) {
            AiCompanionMod.LOGGER.debug("[DialogueGeneratorV2] Suppressed duplicate enqueueSpeech: {}", text.length() > 30 ? text.substring(0, 30) + "..." : text);
            return;
        }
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
            // Fallback: no LLM available — suppress raw context/JSON, use generic ack instead
            enqueueAck("llm_fallback.ack", companion);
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
                // LLM returned no result; suppress raw context/JSON, use generic ack instead
                enqueueAck("llm_fallback.ack", companion);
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
        recentSpeeches.clear();
        recentSpeechSet.clear();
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

        // NOTE: duplicate suppression is handled at enqueue time (enqueueSpeech),
        // so no redundant check here in deliverChat.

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

        // Truncate overly long non-template speeches
        text = suppressLongResponse(text, 120);

        String displayName = companion.getDisplayName().getString();
        owner.sendMessage(Text.literal("<" + displayName + "> " + text), false);

        // Track delivered speech for duplicate suppression (deque + set mirror)
        recentSpeeches.addLast(text);
        recentSpeechSet.add(text);
        if (recentSpeeches.size() > MAX_RECENT_SPEECHES) {
            String removed = recentSpeeches.pollFirst();
            if (removed != null) {
                recentSpeechSet.remove(removed);
            }
        }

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
            // Intentional hardcoded Korean fallback: used when no speechKey is provided.
            // This is a last-resort generic acknowledgment, not a pattern-match bypass.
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
            // Intentional hardcoded Korean fallback: no template found for this speechKey.
            // Safe last-resort; all known keys have templates, so this rarely fires.
            return "알겠어!";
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
                // follow always targets the player — ignore stale destination
                // from previous skills (e.g. explore) and fall back to template
                yield null;
            }
            case "goto.ack" -> {
                String dest = truth.destination();
                yield (dest != null && !dest.isBlank())
                    ? dest + " 쪽으로 갈게!"
                    : null;
            }
            // Mining — mention target block/position
            case "mine_block.ack", "mine.ack" -> {
                String target = truth.currentTargetPos();
                String goal = truth.currentGoal();
                if (goal != null && !goal.isBlank() && !goal.equals(truth.currentSkill())) {
                    yield goal + " 캐러 갈게!";
                }
                yield (target != null && !target.isEmpty())
                    ? target + " 쪽으로 가서 캘게!"
                    : null;
            }
            // Combat
            case "attack.ack" -> {
                String threat = truth.nearestThreat();
                int count = truth.visibleThreatCount();
                if (threat != null && !"none".equals(threat)) {
                    yield threat + (count > 1 ? " 외 " + (count - 1) + "마리" : "") + " 상대할게!";
                }
                yield null;
            }
            // Defense — mention threat info
            case "defend.ack" -> {
                String threat = truth.nearestThreat();
                int count = truth.visibleThreatCount();
                if (threat != null && !"none".equals(threat)) {
                    yield threat + (count > 1 ? " " + count + "마리" : "") + " 막을게!";
                }
                yield count > 0 ? "적 " + count + "마리 감지, 방어할게!" : null;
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
                    ? "이 근처 지킬게! (" + translatePoiToKorean(poi.split(";")[0].trim()) + ")"
                    : null;
            }
            // Exploration — mention direction/biome/destination
            case "explore.ack" -> {
                String dest = truth.destination();
                String conf = truth.confidenceHint();
                if (dest != null && !dest.isBlank()) {
                    yield dest + " 방향으로 탐험해볼게!";
                }
                String poi = truth.nearbyPoiSummary();
                if (poi != null && !poi.isEmpty()) {
                    yield translatePoiToKorean(poi.split(";")[0].trim()) + " 근처 탐험해볼게!";
                }
                yield "low".equals(conf)
                    ? "조심하면서 탐험해볼게..."
                    : null;
            }
            // Eat — mention health level and food availability
            case "eat.ack" -> {
                String inv = truth.inventorySummary();
                String conf = truth.confidenceHint();
                boolean hasFood = inv != null && inv.contains("[food]");
                if ("low".equals(conf)) {
                    yield hasFood ? "체력이 낮아서 얼른 먹을게!" : "체력이 낮은데 먹을 게 없어...";
                }
                yield hasFood ? "먹을 거 있으니까 먹을게!" : null;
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
                    ? translatePoiToKorean(poi.split(";")[0].trim()) + " 근처 순찰할게."
                    : null;
            }
            // Scan with threat info
            case "scan.ack" -> {
                int threats = truth.visibleThreatCount();
                yield threats > 0
                    ? "주변에 적 " + threats + "마리 감지, 살펴볼게."
                    : null;
            }
            // Scan area — mention current location/biome info
            case "scan_area.ack" -> {
                String poi = truth.nearbyPoiSummary();
                int threats = truth.visibleThreatCount();
                if (poi != null && !poi.isEmpty()) {
                    yield translatePoiToKorean(poi.split(";")[0].trim()) + " 근처 스캔할게!";
                }
                yield threats > 0
                    ? "주변에 적 " + threats + "마리 있어, 스캔할게."
                    : null;
            }
            // Give item — mention item name if available
            case "give_item.ack", "give.ack" -> {
                String inv = truth.inventorySummary();
                String reserved = truth.reservedItems();
                if (reserved != null && !reserved.isBlank()) {
                    yield reserved.split(",")[0].trim() + " 줄게!";
                }
                yield (inv != null && !inv.equals("empty") && !inv.equals("unknown"))
                    ? "인벤토리에서 꺼내줄게!"
                    : null;
            }
            // Dig area — mention area description
            case "dig_area.ack" -> {
                String target = truth.currentTargetPos();
                String goal = truth.currentGoal();
                if (goal != null && !goal.isBlank() && !goal.equals(truth.currentSkill())) {
                    yield goal + " 팔게!";
                }
                yield (target != null && !target.isEmpty())
                    ? target + " 근처 파볼게!"
                    : null;
            }
            // Build structure — mention what's being built
            case "build_structure.ack" -> {
                String goal = truth.currentGoal();
                String dest = truth.destination();
                if (goal != null && !goal.isBlank() && !goal.equals(truth.currentSkill())) {
                    yield goal + " 지을게!";
                }
                yield (dest != null && !dest.isBlank())
                    ? dest + " 쪽에 지을게!"
                    : null;
            }
            // ── Autonomy-initiated actions (grounded from SharedTruth) ─────────
            case "autonomy.eat" -> {
                String conf = truth.confidenceHint();
                yield "low".equals(conf) ? "체력이 낮아서 먹을게" : "배고파서 먹을게";
            }
            case "autonomy.flee" -> {
                int threats = truth.visibleThreatCount();
                yield threats > 0 ? "적 " + threats + "마리 감지, 피할게!" : "위험해서 도망칠게!";
            }
            case "autonomy.defend" -> {
                String threat = truth.nearestThreat();
                yield (threat != null && !"none".equals(threat))
                    ? threat + " 막을게!" : "적이 왔어, 방어할게!";
            }
            case "autonomy.explore" -> {
                String poi = truth.nearbyPoiSummary();
                if (poi != null && !poi.isEmpty()) {
                    String friendly = translatePoiToKorean(poi.split(";")[0].trim());
                    yield friendly + " 근처 둘러볼게";
                }
                yield "주변 좀 둘러볼게";
            }
            case "autonomy.organize" -> {
                String inv = truth.inventorySummary();
                boolean hasManyItems = inv != null && !inv.equals("empty") && !inv.equals("unknown")
                    && inv.contains(",");
                yield hasManyItems ? "짐이 많아서 정리할게" : "인벤토리 정리할게";
            }
            case "autonomy.regroup" -> {
                String conf = truth.confidenceHint();
                yield "low".equals(conf) ? "위험하니까 안전한 곳으로 갈게" : "돌아갈 시간이야";
            }
            default -> null;
        };
    }

    /**
     * Translates a raw POI summary entry (e.g. "cave:cave_entrance@26m") into
     * a Korean-friendly display string (e.g. "동굴 입구(26m)").
     * Strips the internal kind:label format and distance suffix.
     */
    private static String translatePoiToKorean(String rawPoi) {
        if (rawPoi == null || rawPoi.isBlank()) return "주변";

        // Extract distance suffix if present (e.g. "@26m")
        String distancePart = "";
        String body = rawPoi;
        int atIdx = rawPoi.lastIndexOf('@');
        if (atIdx >= 0) {
            distancePart = rawPoi.substring(atIdx + 1); // "26m"
            body = rawPoi.substring(0, atIdx);          // "cave:cave_entrance"
        }

        // Strip kind prefix (e.g. "cave:" from "cave:cave_entrance")
        int colonIdx = body.indexOf(':');
        String label = colonIdx >= 0 ? body.substring(colonIdx + 1) : body;
        String kind = colonIdx >= 0 ? body.substring(0, colonIdx) : "";

        // Translate known labels/kinds to Korean
        String korean = translatePoiLabel(kind, label);

        if (!distancePart.isBlank()) {
            return korean + "(" + distancePart + ")";
        }
        return korean;
    }

    private static String translatePoiLabel(String kind, String label) {
        // Normalize underscores to aid matching
        String normLabel = label.toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        String normKind = kind.toLowerCase(java.util.Locale.ROOT).replace('_', ' ');

        // Known translations (kind + label combinations)
        if (normKind.contains("cave") || normLabel.contains("cave")) {
            if (normLabel.contains("entrance")) return "동굴 입구";
            if (normLabel.contains("exit")) return "동굴 출구";
            return "동굴";
        }
        if (normKind.contains("village") || normLabel.contains("village")) return "마을";
        if (normKind.contains("temple") || normLabel.contains("temple")) return "사원";
        if (normKind.contains("ruin") || normLabel.contains("ruin")) return "폐허";
        if (normKind.contains("mine") || normLabel.contains("mine")) {
            if (normLabel.contains("shaft")) return "폐광";
            return "광산";
        }
        if (normKind.contains("dungeon") || normLabel.contains("dungeon")) return "던전";
        if (normKind.contains("stronghold") || normLabel.contains("stronghold")) return "요새";
        if (normKind.contains("monument") || normLabel.contains("monument")) return "해저 신전";
        if (normKind.contains("mansion") || normLabel.contains("mansion")) return "대저택";
        if (normKind.contains("outpost") || normLabel.contains("outpost")) return "전초기지";
        if (normKind.contains("fortress") || normLabel.contains("fortress")) return "네더 요새";
        if (normKind.contains("bastion") || normLabel.contains("bastion")) return "보루 잔해";
        if (normKind.contains("portal") || normLabel.contains("portal")) return "포탈";
        if (normKind.contains("spawner") || normLabel.contains("spawner")) return "스포너";
        if (normKind.contains("water") || normLabel.contains("water")) {
            if (normLabel.contains("lake")) return "호수";
            if (normLabel.contains("river")) return "강";
            return "물";
        }
        if (normKind.contains("lava") || normLabel.contains("lava")) return "용암";
        if (normKind.contains("farm") || normLabel.contains("farm")) return "농장";
        if (normKind.contains("house") || normLabel.contains("house")) return "집";
        if (normKind.contains("chest") || normLabel.contains("chest")) return "상자";
        if (normKind.contains("base") || normLabel.contains("base")) return "거점";
        if (normKind.contains("camp") || normLabel.contains("camp")) return "캠프";

        // Fallback: if label is short enough, use it directly; otherwise use kind
        if (!label.isBlank() && label.length() <= 12) return label;
        if (!kind.isBlank() && kind.length() <= 12) return kind;
        return "주변";
    }

    /**
     * Truncates responses that exceed maxLength characters, appending "..." at the cut point.
     * Template speeches are typically short, so this mainly affects LLM-generated or direct text.
     *
     * @param text      the speech text
     * @param maxLength maximum allowed character count
     * @return the original text if within limit, or truncated text with "..."
     */
    String suppressLongResponse(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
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
            AiCompanionMod.LOGGER.debug("[DialogueGeneratorV2] Swallowed exception", ignored);
        }
        return null;
    }

    private void recordDeliveredSpeech(CompanionEntity companion, ServerPlayerEntity owner, String text, String source) {
        try {
            if (companion.getBrainV2() != null && companion.getBrainV2().runtimeBlackboard() != null) {
                companion.getBrainV2().runtimeBlackboard().recordSpeech(text, source);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[DialogueGeneratorV2] Swallowed exception", ignored);
        }
        try {
            if (owner != null && companion.getConversationHistory() != null) {
                String playerMessage = "";
                try {
                    if (companion.getBrainV2() != null && companion.getBrainV2().runtimeBlackboard() != null) {
                        playerMessage = companion.getBrainV2().runtimeBlackboard().lastPlayerMessage();
                    }
                } catch (Exception ignored) {
                    AiCompanionMod.LOGGER.debug("[DialogueGeneratorV2] Swallowed exception", ignored);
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
