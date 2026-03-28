package dev.aicompanion.mod.agent;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.util.StatusCodeBuilder;
import dev.aicompanion.mod.agent.tool.ToolCall;
import dev.aicompanion.mod.agent.tool.ToolRegistry;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.ai.confidence.ConfidenceTracker;
import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.ai.emotion.EmotionParticleSpawner;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityRiskThreshold;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.dialogue.ClaudeRuntimeConfig;
import dev.aicompanion.mod.dialogue.LlmProviderConfig;
import dev.aicompanion.mod.dialogue.OpenAiRuntimeConfig;
import dev.aicompanion.mod.dialogue.PromptAssetLoader;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

/**
 * 에이전트 루프의 핵심 클래스.
 *
 * 플레이어 입력 → LLM에 도구 목록과 함께 전송 → 도구 호출 실행 → 결과 피드백 → 반복
 *
 * 비동기(LLM 요청)와 동기(Minecraft 틱 실행)를 조율합니다.
 *
 * 서버 인스턴스당 하나 존재합니다 (싱글턴).
 */
public final class AgentLoop {

    private static final int THREAD_COUNT = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 2));
    private static final ExecutorService LLM_EXECUTOR = Executors.newFixedThreadPool(THREAD_COUNT, r -> {
        Thread t = new Thread(r, "ai-agent-llm");
        t.setDaemon(true);
        return t;
    });

    private static final String CLAUDE_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String OPENAI_API_URL = "https://api.openai.com/v1/chat/completions";
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final int MAX_TOKENS = 512;
    private static final int STREAM_PREVIEW_MAX_LENGTH = 72;
    private static final long LLM_TIMEOUT_SECONDS = 30L;

    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    private final ToolRegistry toolRegistry = ToolRegistry.createDefault();

    /** Thread-safe session manager for all companion sessions */
    private final AgentSessionManager sessionManager = new AgentSessionManager();

    /** Lock object for tick-level state mutations */
    private final Object tickLock = new Object();

    private static final long SESSION_TIMEOUT_MS = 60_000L; // 1분
    private volatile long lastCleanupTick = 0L;

    // -----------------------------------------------------------------------
    // 진입점: 플레이어가 말을 걸었을 때
    // -----------------------------------------------------------------------

    /**
     * 플레이어 입력을 받아 에이전트 루프를 시작합니다.
     * CompanionInteractionRuntime 에서 호출됩니다.
     */
    public void handleInput(CompanionEntity companion, ServerPlayerEntity player, String message) {
        if (true) return; // V2: AgentLoop disabled — AutonomyLoop+SkillExecutorV2 is sole authority
        UUID id = companion.getUuid();

        // 이미 진행 중인 요청이 있으면 이전 것 취소
        this.sessionManager.cancelInFlight(id);

        AgentSession session = this.sessionManager.getOrCreate(id);
        synchronized (session) {
            session.reset();
            session.setStatus(AgentSession.Status.WAITING_LLM);
        }

        String lastResult = this.sessionManager.getLastTaskResult(id);
        String context = AgentContextBuilder.build(companion, player, message, lastResult);
        synchronized (session) {
            session.addUserMessage(context);
        }
        sendImmediateAcknowledgement(companion, player);

        launchLlmRequest(companion, player, session, id);
    }

    // -----------------------------------------------------------------------
    // 서버 틱에서 호출: 실행 중인 도구가 있는지 확인
    // -----------------------------------------------------------------------

    /**
     * CompanionBrain.tickServer() 에서 매 틱 호출됩니다.
     * EXECUTING 상태일 때 pendingCalls 를 실행합니다.
     */
    public void tick(CompanionEntity companion) {
        if (true) return; // V2: AgentLoop disabled — AutonomyLoop+SkillExecutorV2 is sole authority
        UUID id = companion.getUuid();
        this.sessionManager.touchActivity(id);

        // 주기적으로 비활성 세션 정리 (메모리 누수 방지)
        long now = System.currentTimeMillis();
        if (now - this.lastCleanupTick > SESSION_TIMEOUT_MS) {
            synchronized (this.tickLock) {
                if (now - this.lastCleanupTick > SESSION_TIMEOUT_MS) {
                    this.lastCleanupTick = now;
                    this.sessionManager.cleanupStaleSessions();
                }
            }
        }

        AgentSession session = this.sessionManager.get(id);
        if (session == null) {
            return;
        }
        synchronized (session) {
            if (!session.isExecuting()) {
                return;
            }
        }

        ServerPlayerEntity player = companion.getOwnerPlayer();
        if (player == null) {
            synchronized (session) {
                session.setStatus(AgentSession.Status.DONE);
            }
            return;
        }

        List<ToolCall> pending;
        synchronized (session) {
            pending = new ArrayList<>(session.pendingCalls());
        }

        for (ToolCall call : pending) {
            this.toolRegistry.find(call.toolName()).ifPresentOrElse(
                tool -> {
                    ToolResult result = tool.executor().execute(companion, player, call.params());
                    synchronized (session) {
                        session.addCompletedResult(result);
                    }
                    // EVENT-BASED: update emotion/confidence/personality on tool completion
                    onToolResultEvent(companion, call.toolName(), result);
                    AiCompanionMod.LOGGER.debug("Tool [{}] -> {}", call.toolName(), result.output());
                },
                () -> {
                    synchronized (session) {
                        session.addCompletedResult(ToolResult.fail(call, "알 수 없는 도구: " + call.toolName()));
                    }
                }
            );
        }

        synchronized (session) {
            if (!session.allCallsCompleted()) {
                return;
            }

            // 모든 도구 실행 완료 -> 결과를 LLM에 피드백 (provider별 형식)
            List<ToolResult> results = new ArrayList<>(session.completedResults());
            if (LlmProviderConfig.load().isClaude()) {
                session.addClaudeToolResultsMessage(results);
            } else {
                session.addOpenAiToolResultsMessages(results);
            }
            session.clearCompletedResults();
            session.incrementTurn();

            if (session.hasExceededMaxTurns()) {
                AiCompanionMod.LOGGER.warn("AgentLoop: 최대 턴 초과 (companion={})", companion.getUuid());
                session.setStatus(AgentSession.Status.DONE);
                return;
            }

            session.setStatus(AgentSession.Status.WAITING_LLM);
        }
        launchLlmRequest(companion, player, session, id);
    }

    // -----------------------------------------------------------------------
    // 비동기 LLM 요청
    // -----------------------------------------------------------------------

    private void launchLlmRequest(CompanionEntity companion, ServerPlayerEntity player,
                                   AgentSession session, UUID companionId) {
        HttpRequest request;
        synchronized (session) {
            request = buildLlmRequest(session);
        }
        if (request == null) {
            synchronized (session) {
                session.setStatus(AgentSession.Status.DONE);
            }
            return;
        }

        CompletableFuture<Void> future = this.httpClient
            .sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .orTimeout(LLM_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .thenAcceptAsync(response -> {
                if (companion.getWorld() instanceof ServerWorld serverWorld) {
                    serverWorld.getServer().execute(() ->
                        handleLlmResponse(companion, player, session, response));
                }
            }, LLM_EXECUTOR)
            .exceptionally(ex -> {
                Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                if (cause instanceof TimeoutException) {
                    AiCompanionMod.LOGGER.warn("AgentLoop: LLM request timed out after {}s (companion={})",
                        LLM_TIMEOUT_SECONDS, companionId);
                } else if (cause instanceof java.util.concurrent.CancellationException) {
                    AiCompanionMod.LOGGER.debug("AgentLoop: LLM request cancelled (companion={})", companionId);
                } else {
                    AiCompanionMod.LOGGER.warn("AgentLoop: LLM 요청 실패 (companion={})", companionId, ex);
                }
                synchronized (session) {
                    session.setStatus(AgentSession.Status.DONE);
                }
                return null;
            });

        this.sessionManager.registerInFlight(companionId, future);
    }

    // -----------------------------------------------------------------------
    // LLM 응답 처리 (서버 틱 스레드에서 실행됨)
    // -----------------------------------------------------------------------

    private void handleLlmResponse(CompanionEntity companion, ServerPlayerEntity player,
                                    AgentSession session, HttpResponse<String> response) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            AiCompanionMod.LOGGER.warn("AgentLoop: LLM 응답 오류 status={}", response.statusCode());
            synchronized (session) {
                session.setStatus(AgentSession.Status.DONE);
            }
            return;
        }

        try {
            JsonObject body = JsonParser.parseString(response.body()).getAsJsonObject();
            boolean isClaude = LlmProviderConfig.load().isClaude();

            List<ToolCall> toolCalls;
            synchronized (session) {
                toolCalls = isClaude
                    ? parseClaudeToolCalls(body, session)
                    : parseOpenAiToolCalls(body, session);
            }

            if (toolCalls.isEmpty()) {
                // 도구 없음 = 최종 텍스트 응답 -> 플레이어에게 전달
                String text = isClaude
                    ? extractClaudeText(body)
                    : extractOpenAiText(body);
                if (text != null && !text.isBlank() && player != null) {
                    sendDetailedResponse(companion, player, text);
                    this.sessionManager.setLastTaskResult(companion.getUuid(), "[이전 응답] " + text);
                }
                // EVENT-BASED: session complete -> emit HAPPY if confidence is high
                onSessionComplete(companion);
                synchronized (session) {
                    session.setStatus(AgentSession.Status.DONE);
                }
            } else {
                // 도구 호출 있음 -> EXECUTING 상태로 전환
                synchronized (session) {
                    session.setPendingCalls(toolCalls);
                    session.setStatus(AgentSession.Status.EXECUTING);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("AgentLoop: 응답 파싱 실패", e);
            synchronized (session) {
                session.setStatus(AgentSession.Status.DONE);
            }
        }
    }

    // -----------------------------------------------------------------------
    // 세션 정리 (메모리 누수 방지)
    // -----------------------------------------------------------------------

    /** Returns the session manager for external access. */
    public AgentSessionManager sessionManager() {
        return this.sessionManager;
    }

    private void sendImmediateAcknowledgement(CompanionEntity companion, ServerPlayerEntity player) {
        if (companion == null || player == null) {
            return;
        }
        SocialStyle style = companion.getBehaviorSettings() == null ? null : companion.getBehaviorSettings().getSocialStyle();
        String fallback = ResponseTemplateLoader.get("ack.apply", "dialogue:ack:apply");
        String acknowledgement = ResponseTemplateLoader.getWithStyle("instant_ack", fallback, style);
        if (acknowledgement == null || acknowledgement.isBlank()) {
            return;
        }
        if (StatusCodeBuilder.isStatusCode(acknowledgement)) {
            AiCompanionMod.LOGGER.debug("Suppressed status code from player chat: {}", acknowledgement);
            return;
        }
        try {
            companion.getBrainV2().dialogueGenerator().enqueueSpeech(acknowledgement, companion);
        } catch (Exception e) {
            // Fallback for V2 not ready
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[SPEECH-FALLBACK] agent ack dropped: {}", acknowledgement);
        }
        if (companion.getBehaviorSettings().isVoiceRepliesEnabled() && !companion.getBehaviorSettings().isSubtitleRepliesEnabled()) {
            AiCompanionMod.VOICE_SYSTEM.queueReply(companion, player, acknowledgement, true);
        }
    }

    private void sendDetailedResponse(CompanionEntity companion, ServerPlayerEntity player, String text) {
        if (companion == null || player == null || text == null || text.isBlank()) {
            return;
        }
        if (StatusCodeBuilder.isStatusCode(text.trim())) {
            AiCompanionMod.LOGGER.debug("Suppressed status code from player chat: {}", text);
            return;
        }
        String normalized = text.trim();
        String preview = leadingPreview(normalized);
        String remainder = normalized.substring(Math.min(normalized.length(), preview.length())).trim();
        if (!preview.isBlank()) {
            try {
                companion.getBrainV2().dialogueGenerator().enqueueSpeech(preview, companion);
            } catch (Exception e) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[SPEECH-FALLBACK] agent preview dropped: {}", preview);
            }
        }
        if (!remainder.isBlank()) {
            try {
                companion.getBrainV2().dialogueGenerator().enqueueSpeech(remainder, companion);
            } catch (Exception e) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[SPEECH-FALLBACK] agent remainder dropped: {}", remainder);
            }
        }
    }

    private static String leadingPreview(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String normalized = text.trim();
        int upperBound = Math.min(normalized.length(), STREAM_PREVIEW_MAX_LENGTH);
        for (int i = 0; i < upperBound; i++) {
            char current = normalized.charAt(i);
            if (current == '.' || current == '!' || current == '?' || current == '\u3002' || current == '\uff01' || current == '\uff1f') {
                return normalized.substring(0, i + 1).trim();
            }
        }
        if (normalized.length() <= STREAM_PREVIEW_MAX_LENGTH) {
            return normalized;
        }
        int whitespace = normalized.lastIndexOf(' ', STREAM_PREVIEW_MAX_LENGTH);
        if (whitespace > 0) {
            return normalized.substring(0, whitespace).trim();
        }
        return normalized.substring(0, STREAM_PREVIEW_MAX_LENGTH).trim();
    }

    // -----------------------------------------------------------------------
    // HTTP 요청 빌더
    // -----------------------------------------------------------------------

    private HttpRequest buildLlmRequest(AgentSession session) {
        if (LlmProviderConfig.load().isClaude()) {
            return buildClaudeRequest(session);
        } else {
            return buildOpenAiRequest(session);
        }
    }

    private HttpRequest buildClaudeRequest(AgentSession session) {
        ClaudeRuntimeConfig config = ClaudeRuntimeConfig.load();
        if (config.apiKey().isEmpty()) {
            AiCompanionMod.LOGGER.warn("AgentLoop: ANTHROPIC_API_KEY 없음");
            return null;
        }

        JsonObject body = new JsonObject();
        body.addProperty("model", config.model());
        body.addProperty("max_tokens", MAX_TOKENS);
        body.addProperty("system", buildSystemPrompt());
        body.add("tools", this.toolRegistry.buildClaudeToolsSchema());
        body.add("messages", session.conversationHistory());

        return HttpRequest.newBuilder()
            .uri(URI.create(CLAUDE_API_URL))
            .timeout(config.requestTimeout())
            .header("x-api-key", config.apiKey().orElseThrow())
            .header("anthropic-version", ANTHROPIC_VERSION)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();
    }

    private HttpRequest buildOpenAiRequest(AgentSession session) {
        OpenAiRuntimeConfig config = OpenAiRuntimeConfig.load();
        if (config.apiKey().isEmpty()) {
            AiCompanionMod.LOGGER.warn("AgentLoop: OPENAI_API_KEY 없음");
            return null;
        }

        JsonObject body = new JsonObject();
        body.addProperty("model", config.model().orElse("gpt-4o-mini"));
        body.addProperty("max_tokens", MAX_TOKENS);

        // system 메시지를 messages 배열 첫 번째로 추가
        JsonArray messages = new JsonArray();
        JsonObject sysMsg = new JsonObject();
        sysMsg.addProperty("role", "system");
        sysMsg.addProperty("content", buildSystemPrompt());
        messages.add(sysMsg);
        for (var elem : session.conversationHistory()) {
            messages.add(elem);
        }

        body.add("messages", messages);
        body.add("tools", this.toolRegistry.buildOpenAiToolsSchema());
        body.addProperty("tool_choice", "auto");

        String baseUrl = config.baseUrl().orElse("https://api.openai.com/v1");
        return HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/chat/completions"))
            .timeout(config.requestTimeout())
            .header("Authorization", "Bearer " + config.apiKey().orElseThrow())
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();
    }

    // -----------------------------------------------------------------------
    // 응답 파서
    // -----------------------------------------------------------------------

    /** Claude 응답에서 tool_use 블록들을 파싱합니다 */
    private static List<ToolCall> parseClaudeToolCalls(JsonObject body, AgentSession session) {
        List<ToolCall> calls = new ArrayList<>();
        JsonArray content = body.getAsJsonArray("content");
        if (content == null) return calls;

        JsonObject assistantMsg = new JsonObject();
        assistantMsg.addProperty("role", "assistant");
        assistantMsg.add("content", content);
        session.addAssistantMessage(assistantMsg);

        for (var elem : content) {
            if (!elem.isJsonObject()) continue;
            JsonObject block = elem.getAsJsonObject();
            if (!"tool_use".equals(getString(block, "type"))) continue;

            String id = getString(block, "id");
            String name = getString(block, "name");
            JsonObject input = block.has("input") && block.get("input").isJsonObject()
                ? block.getAsJsonObject("input")
                : new JsonObject();
            calls.add(new ToolCall(id, name, input));
        }
        return calls;
    }

    /** OpenAI 응답에서 tool_calls 를 파싱합니다 */
    private static List<ToolCall> parseOpenAiToolCalls(JsonObject body, AgentSession session) {
        List<ToolCall> calls = new ArrayList<>();
        JsonArray choices = body.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) return calls;

        JsonObject choice = choices.get(0).getAsJsonObject();
        JsonObject message = choice.getAsJsonObject("message");
        if (message == null) return calls;

        session.addAssistantMessage(message);

        JsonArray toolCalls = message.getAsJsonArray("tool_calls");
        if (toolCalls == null) return calls;

        for (var elem : toolCalls) {
            if (!elem.isJsonObject()) continue;
            JsonObject tc = elem.getAsJsonObject();
            String id = getString(tc, "id");
            JsonObject fn = tc.getAsJsonObject("function");
            if (fn == null) continue;
            String name = getString(fn, "name");
            String argsStr = getString(fn, "arguments");
            JsonObject params;
            try {
                params = JsonParser.parseString(argsStr).getAsJsonObject();
            } catch (Exception e) {
                params = new JsonObject();
            }
            calls.add(new ToolCall(id, name, params));
        }
        return calls;
    }

    private static String extractClaudeText(JsonObject body) {
        JsonArray content = body.getAsJsonArray("content");
        if (content == null) return null;
        for (var elem : content) {
            if (!elem.isJsonObject()) continue;
            JsonObject block = elem.getAsJsonObject();
            if ("text".equals(getString(block, "type"))) {
                return getString(block, "text");
            }
        }
        return null;
    }

    private static String extractOpenAiText(JsonObject body) {
        JsonArray choices = body.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) return null;
        JsonObject message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
        if (message == null) return null;
        return getString(message, "content");
    }

    // -----------------------------------------------------------------------
    // EVENT-BASED: Emotion + Confidence + Personality integration
    // Only fires on tool completion (NOT per-tick) to update companion state.
    // -----------------------------------------------------------------------

    private final EmotionParticleSpawner emotionParticleSpawner = new EmotionParticleSpawner();
    private final PersonalityRiskThreshold personalityRiskThreshold = new PersonalityRiskThreshold();

    /**
     * Called once per tool result (event-based, NOT per-tick).
     * Updates emotion, confidence, and personality-influenced behavior.
     */
    private void onToolResultEvent(CompanionEntity companion, String toolName, ToolResult result) {
        if (companion == null) {
            return;
        }
        EmotionController emotion = companion.getEmotionController();
        ConfidenceTracker confidence = companion.getConfidenceTracker();
        long gameTick = companion.getWorld() != null ? companion.getWorld().getTime() : 0L;

        if (result.success()) {
            // ── Success path ──
            confidence.recordSuccess();

            // Check if consecutive successes should trigger EXCITED emotion
            EmotionState successEmotion = confidence.checkConsecutiveSuccesses();
            if (successEmotion == EmotionState.EXCITED) {
                emotion.requestTransition(EmotionState.EXCITED, "consecutive_success:" + toolName, gameTick);
            } else if ("attack".equals(toolName)) {
                emotion.requestTransition(EmotionState.ALERT, "combat_hit:" + toolName, gameTick);
            }

            // Spawn particle on task success (event-based, not per-tick)
            if (companion.getWorld() instanceof ServerWorld serverWorld) {
                this.emotionParticleSpawner.spawnParticle(serverWorld, companion, emotion.getCurrent());
            }
        } else {
            // ── Failure path ──
            confidence.recordFailure();

            // Personality-influenced failure response
            boolean shouldAfraid = !this.personalityRiskThreshold.shouldEngage(
                companion.getPersonalityType(),
                2, // assume moderate threat on failure
                companion.getOwnerPlayer() != null
            );

            if (shouldAfraid && ("attack".equals(toolName) || "flee".equals(toolName))) {
                emotion.requestTransition(EmotionState.AFRAID, "failure_danger:" + toolName, gameTick);
            } else if (confidence.getConfidence() <= 0.3D) {
                emotion.requestTransition(EmotionState.SAD, "low_confidence:" + toolName, gameTick);
            }
        }
    }

    /**
     * Called once when an agent session finishes (event-based).
     * Triggers emotion transition based on final confidence state.
     */
    private void onSessionComplete(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        ConfidenceTracker confidence = companion.getConfidenceTracker();
        EmotionController emotion = companion.getEmotionController();
        long gameTick = companion.getWorld() != null ? companion.getWorld().getTime() : 0L;

        if (confidence.getConfidence() >= 0.8D) {
            emotion.requestTransition(EmotionState.HAPPY, "session_complete_high_confidence", gameTick);
        }

        // Spawn celebration particle on session success
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            this.emotionParticleSpawner.spawnParticle(serverWorld, companion, emotion.getCurrent());
        }
    }

    // -----------------------------------------------------------------------
    // 유틸
    // -----------------------------------------------------------------------

    private static final String SYSTEM_PROMPT = PromptAssetLoader.loadText(
        "prompts/agent_system_prompt.txt",
        "당신은 마인크래프트 세계에서 살아가는 AI 동료입니다. " +
        "플레이어의 요청에 따라 제공된 도구들을 사용하여 자유롭게 행동합니다. " +
        "한 번에 하나의 도구를 호출하고, 결과를 보고 다음 행동을 결정하세요. " +
        "목표가 완료되면 speak 도구로 완료를 알려주세요. " +
        "응답은 항상 한국어로 해주세요."
    );

    private static String buildSystemPrompt() {
        return SYSTEM_PROMPT;
    }

    private static String getString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        return obj.get(key).getAsString();
    }

    public ToolRegistry toolRegistry() {
        return this.toolRegistry;
    }
}
