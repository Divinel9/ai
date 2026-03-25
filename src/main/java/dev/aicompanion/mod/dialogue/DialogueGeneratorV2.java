package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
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
        Map.entry("idle.comment", List.of("심심하다...", "뭐 할까?", "..."))
    );

    // ── State ───────────────────────────────────────────────────────────────
    private final Deque<SpeechEnvelope> pending = new ArrayDeque<>();
    private final DialogueModelClient llmClient;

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

    // ── Enqueue methods ─────────────────────────────────────────────────────

    /**
     * Enqueues a template-based fast acknowledgment speech.
     * Picks a random variant from the template list for the given key.
     *
     * @param speechKey template key (e.g. "follow.ack", "eat.ack")
     * @param companion the companion speaking
     */
    public void enqueueAck(String speechKey, CompanionEntity companion) {
        pending.addLast(SpeechEnvelope.template(speechKey, companion.getUuid()));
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
                pending.addLast(SpeechEnvelope.direct(reply, companion.getUuid()));
            } else {
                // LLM returned no result; enqueue original context as fallback
                pending.addLast(SpeechEnvelope.direct(context, companion.getUuid()));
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
        SpeechEnvelope next = pending.pollFirst();
        if (next == null) {
            return;
        }

        if (next.hasChat()) {
            deliverChat(companion, next.chatText());
        }

        if (next.hasVoice()) {
            deliverVoice(companion, next);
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

    // ── Internal delivery ───────────────────────────────────────────────────

    private void deliverChat(CompanionEntity companion, String text) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return;
        }
        String displayName = companion.getDisplayName().getString();
        owner.sendMessage(Text.literal("<" + displayName + "> " + text), false);
    }

    private void deliverVoice(CompanionEntity companion, SpeechEnvelope envelope) {
        VoiceSystem voiceSystem = AiCompanionMod.VOICE_SYSTEM;
        if (voiceSystem == null) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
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
        boolean hasVoice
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
            return new SpeechEnvelope(text, text, "neutral", true, true);
        }

        /**
         * Creates a direct-text speech envelope.
         *
         * @param text      the exact text to speak
         * @param speakerId companion UUID (reserved for future speaker disambiguation)
         */
        public static SpeechEnvelope direct(String text, UUID speakerId) {
            return new SpeechEnvelope(text, text, "neutral", true, true);
        }

        /**
         * Creates a chat-only envelope (no TTS).
         */
        public static SpeechEnvelope chatOnly(String text, UUID speakerId) {
            return new SpeechEnvelope(text, null, "neutral", true, false);
        }

        /**
         * Creates a voice-only envelope (no chat text).
         */
        public static SpeechEnvelope voiceOnly(String ttsText, UUID speakerId) {
            return new SpeechEnvelope(null, ttsText, "neutral", false, true);
        }

        /**
         * Creates an envelope with explicit emotion hint.
         */
        public static SpeechEnvelope withEmotion(String text, String emotionHint, UUID speakerId) {
            return new SpeechEnvelope(text, text, emotionHint, true, true);
        }

        public boolean hasChat() { return hasChat; }
        public boolean hasVoice() { return hasVoice; }
    }
}
