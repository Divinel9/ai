package dev.aicompanion.mod.skill;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.dialogue.LlmProviderConfig;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.dialogue.SseStreamParser;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemoryEvent;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import dev.aicompanion.mod.affordance.AffordanceScorer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Async LLM planner. Submits player messages to the LLM, receives structured Plan results,
 * and passes them to SkillExecutorV2.acceptPlan().
 * <p>
 * Uses PlanToken-based stale discard: if the pending token no longer matches,
 * completed results are silently discarded.
 * <p>
 * Supports OpenAI (default), Claude (LLM_PROVIDER=claude), or Ollama (LLM_PROVIDER=ollama).
 * Uses SSE streaming to extract speech early for faster player feedback.
 */
public final class TaskPlanner {

    private static final Gson GSON = new Gson();

    private static final String OPENAI_BASE_URL = "https://api.openai.com/v1";
    private static final String OPENAI_DEFAULT_MODEL = "gpt-4.1-mini";

    private static final String CLAUDE_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String CLAUDE_DEFAULT_MODEL = "claude-sonnet-4-6";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final int MAX_TOKENS = 400;

    // ── Records ─────────────────────────────────────────────────────────────

    public record PlanToken(long seq, UUID playerId, SkillSource source) {}

    public record SkillSpec(String skillName, JsonObject args) {}

    public record PoiRegistration(String kind, String label) {}

    public record Plan(
        long planId,
        PlanToken token,
        List<SkillSpec> steps,
        String speech,
        ReplanPolicy policy,
        PoiRegistration poiRegistration
    ) {}


    // ── State ───────────────────────────────────────────────────────────────

    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    private final SkillRegistry skillRegistry;
    private final RuntimeBlackboard runtimeBlackboard;
    private final ReplanPolicy replanPolicy;
    private final AffordanceScorer affordanceScorer = new AffordanceScorer();
    private dev.aicompanion.mod.dialogue.DialogueGeneratorV2 dialogueGenerator;
    private dev.aicompanion.mod.capability.CapabilityCompiler capabilityCompiler;
    private dev.aicompanion.mod.diagnostic.LatencyTracer latencyTracer;

    /** Weak reference to the companion for affordance scoring during parse.
     *  Set on each submit() call and used in parseAndValidate(). */
    private volatile CompanionEntity lastCompanion;
    private volatile String lastPlayerMessage;

    private volatile CompletableFuture<Plan> pendingPlan;
    private volatile PlanToken pendingToken;
    private volatile long plannerStartTimeMs;

    // ── Dedicated executor for blocking LLM fallback calls ──────────────────
    // ollamaFallbackToOpenAi() uses blocking HTTP; this executor keeps it off ForkJoinPool.
    private static final java.util.concurrent.ExecutorService LLM_FALLBACK_EXECUTOR =
        java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "ai-companion-llm-fallback");
            t.setDaemon(true);
            return t;
        });

    // ── Ollama circuit breaker ───────────────────────────────────────────────
    private volatile int ollamaConsecutiveFailures = 0;
    private volatile long ollamaCircuitOpenUntil = 0;
    private static final int OLLAMA_CIRCUIT_THRESHOLD = 3;
    private static final long OLLAMA_CIRCUIT_COOLDOWN_MS = 60_000;

    public TaskPlanner(
            SkillRegistry skillRegistry,
            RuntimeBlackboard runtimeBlackboard,
            ReplanPolicy replanPolicy) {
        this.skillRegistry = skillRegistry;
        this.runtimeBlackboard = runtimeBlackboard;
        this.replanPolicy = replanPolicy;
    }

    /**
     * Sets the dialogue generator for speech delivery.
     * Must be called from CompanionBrainV2 during init.
     */
    public void setDialogueGenerator(dev.aicompanion.mod.dialogue.DialogueGeneratorV2 dialogueGenerator) {
        this.dialogueGenerator = dialogueGenerator;
    }

    /**
     * Sets the capability compiler for dynamic capability awareness.
     * Must be called from CompanionBrainV2 during init.
     */
    public void setCapabilityCompiler(dev.aicompanion.mod.capability.CapabilityCompiler capabilityCompiler) {
        this.capabilityCompiler = capabilityCompiler;
    }

    /**
     * Sets the latency tracer for LLM fallback path tracing.
     * Must be called from CompanionBrainV2 during init.
     */
    public void setLatencyTracer(dev.aicompanion.mod.diagnostic.LatencyTracer tracer) {
        this.latencyTracer = tracer;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // INTENT INTERPRETATION
    // ═══════════════════════════════════════════════════════════════════════════
    // interpretIntent()  - determine if action/speech/mixed
    // classifyIntent()   - fast-path vs deliberation (cold context decision)
    // needsCold()        - whether to include cold context
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Interprets whether a message requires cold context (personality, emotion, memory).
     * Currently always true; future heuristic could skip cold for simple fast-path commands.
     */
    public IntentType interpretIntent(String message) {
        // Fast classification: only classify as SPEECH_ONLY for the most obvious
        // single-word greetings. Everything else goes to LLM (MIXED) to avoid
        // dropping valid action plans due to hardcoded Korean suffix matching.
        if (message == null || message.isBlank()) return IntentType.SPEECH_ONLY;

        String trimmed = message.trim();

        // ── Only the most obvious single-word conversational greetings → SPEECH_ONLY ──
        // Anything else: let the LLM decide.
        if (trimmed.equals("안녕") || trimmed.equals("하이") || trimmed.equals("hi")
                || trimmed.equals("hello") || trimmed.equals("안녕하세요")
                || trimmed.equals("ㅎㅇ") || trimmed.equals("ㅂㅂ") || trimmed.equals("잘있어")) {
            return IntentType.SPEECH_ONLY;
        }

        // Default: let LLM decide (MIXED)
        return IntentType.MIXED;
    }

    /** Intent classification for fast-path vs deliberation routing. */
    public enum IntentType {
        /** Clear action request — may skip some context. */
        ACTION,
        /** Conversation/question — speech only expected. */
        SPEECH_ONLY,
        /** Ambiguous — let LLM decide. */
        MIXED
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PLAN GENERATION
    // ═══════════════════════════════════════════════════════════════════════════
    // submit()           - async LLM call entry point
    // sendOpenAiAsync()  - OpenAI streaming path
    // sendClaudeAsync()  - Claude streaming path
    // buildSystemPrompt()- system prompt construction
    // buildUserContent() - user content assembly
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Submits a player message for async LLM planning.
     * A new player command cancels any previous pending player plan.
     */
    public void submit(CompanionEntity companion, UUID playerId, String message, SkillSource source) {
        this.lastCompanion = companion;
        this.lastPlayerMessage = message;
        PlanToken token = new PlanToken(runtimeBlackboard.nextCommandSeq(), playerId, source);

        // Cancel previous pending plan if this is a new player command
        if (pendingPlan != null && !pendingPlan.isDone()) {
            if (source == SkillSource.PLAYER_PLAN || source == SkillSource.PLAYER_FAST_PATH) {
                pendingPlan.cancel(true);
                AiCompanionMod.LOGGER.info("[PLANNER-V2] Cancelled previous plan for new player command");
            } else {
                AiCompanionMod.LOGGER.debug("[PLANNER-V2] Already in flight, skipping replan submit");
                return;
            }
        }

        pendingToken = token;
        plannerStartTimeMs = System.currentTimeMillis();
        runtimeBlackboard.onPlannerStart(companion.getWorld().getTime());
        AiCompanionMod.LOGGER.info("[PLANNER-V2] Submitting to LLM: source={} msg={}", source, message);

        // Capture state for LLM
        HotState hot = HotState.capture(companion, runtimeBlackboard);
        ColdContext cold = needsCold(message) ? ColdContext.capture(companion) : null;

        String systemPrompt = buildSystemPrompt(skillRegistry.promptCatalog());
        String userContent = buildUserContent(companion, hot, cold, message);

        // Determine provider
        LlmProviderConfig providerConfig = LlmProviderConfig.load();

        // Send early speech to player
        ServerPlayerEntity player = playerId != null ? findPlayer(companion, playerId) : null;

        if (providerConfig.isOllama()) {
            // Ollama does not need an API key
            pendingPlan = sendOllamaAsync(companion, player, systemPrompt, userContent, token);
        } else {
            String apiKey;
            if (providerConfig.isClaude()) {
                apiKey = resolveApiKey("ANTHROPIC_API_KEY");
            } else {
                apiKey = resolveApiKey("OPENAI_API_KEY");
            }

            if (apiKey == null || apiKey.isBlank()) {
                String keyName = providerConfig.isClaude() ? "ANTHROPIC_API_KEY" : "OPENAI_API_KEY";
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] {} not set", keyName);
                // Deliver a clear user-facing message via the companion
                deliverSpeechToPlayer(companion, playerId,
                    "API 키가 설정되지 않았어. config/ai-companion.json에서 설정해줘!");
                pendingPlan = CompletableFuture.completedFuture(null);
                runtimeBlackboard.onPlannerFinish(companion.getWorld().getTime(), 0);
                return;
            }

            if (providerConfig.isClaude()) {
                pendingPlan = sendClaudeAsync(companion, player, systemPrompt, userContent, apiKey, token);
            } else {
                pendingPlan = sendOpenAiAsync(companion, player, systemPrompt, userContent, apiKey, token);
            }
        }
    }

    // ── pollCompleted ───────────────────────────────────────────────────────

    /**
     * Called every tick by CompanionBrainV2. Checks if the pending plan is done,
     * validates PlanToken, and dispatches to executor.
     */
    public void pollCompleted(CompanionEntity companion, SkillExecutorV2 executor) {
        if (pendingPlan == null || !pendingPlan.isDone()) return;

        try {
            Plan plan = pendingPlan.join();
            pendingPlan = null;

            if (plan == null) {
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] Plan is null (LLM failed or unreachable)");
                // 플레이어에게 실패 알림
                if (dialogueGenerator != null) {
                    dialogueGenerator.enqueueSpeech("미안, 지금은 이해를 못 했어. 다시 말해줄래?", companion);
                }
                if (latencyTracer != null) {
                    latencyTracer.recordCompletion(false, "NULL_PLAN");
                    latencyTracer.endTrace();
                }
                return;
            }

            // PlanToken-based stale discard
            if (!plan.token().equals(pendingToken)) {
                AiCompanionMod.LOGGER.info("[PLANNER-V2] Discarded stale plan (token mismatch)");
                if (latencyTracer != null) {
                    latencyTracer.recordCompletion(false, "STALE_DISCARD");
                    latencyTracer.endTrace();
                }
                return;
            }

            // Handle POI registration at the PLAYER's current position
            if (plan.poiRegistration() != null) {
                handlePoiRegistration(companion, plan.poiRegistration());
            }

            if (!plan.steps().isEmpty()) {
                executor.acceptPlan(companion, plan);
                if (latencyTracer != null) {
                    latencyTracer.recordExecuteSubmit();
                    latencyTracer.recordFirstActionStart();
                }
            }

            // Deliver speech via canonical dialogue bus
            if (plan.speech() != null && !plan.speech().isBlank()) {
                if (dialogueGenerator != null) {
                    dialogueGenerator.enqueueSpeech(plan.speech(), companion);
                } else {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] No dialogueGenerator set, speech dropped");
                }
            }

            if (latencyTracer != null) {
                latencyTracer.recordCompletion(true, null);
                latencyTracer.endTrace();
            }

            AiCompanionMod.LOGGER.info("[PLANNER-V2] Plan dispatched: {} steps, speech={}",
                plan.steps().size(), plan.speech() != null ? plan.speech().length() + "ch" : "none");
        } catch (CancellationException ignored) {
            pendingPlan = null;
            if (latencyTracer != null) {
                latencyTracer.recordCompletion(false, "CANCELLED");
                latencyTracer.endTrace();
            }
        } catch (Exception e) {
            pendingPlan = null;
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] Plan processing failed: {}", e.getMessage());
            runtimeBlackboard.recordFailure(FailureCode.EXCEPTION, "planner:" + e.getClass().getSimpleName());
            if (latencyTracer != null) {
                latencyTracer.recordCompletion(false, "EXCEPTION");
                latencyTracer.endTrace();
            }
        } finally {
            int latencyMs = (int) (System.currentTimeMillis() - plannerStartTimeMs);
            runtimeBlackboard.onPlannerFinish(companion.getWorld().getTime(), latencyMs);
        }
    }

    // ── POI Registration ────────────────────────────────────────────────────

    /**
     * Registers a POI at the PLAYER's current position.
     * Called when LLM returns a register_poi field in the response.
     */
    private void handlePoiRegistration(CompanionEntity companion, PoiRegistration poi) {
        try {
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner == null) {
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] Cannot register POI: no owner player");
                return;
            }
            net.minecraft.util.math.BlockPos playerPos = owner.getBlockPos();
            long gameTime = companion.getWorld().getTime();
            companion.getMemorySystem().rememberPointOfInterest(poi.kind(), poi.label(), playerPos, gameTime);
            AiCompanionMod.LOGGER.info("[PLANNER-V2] Registered POI: kind={} label={} pos={}",
                poi.kind(), poi.label(), playerPos.toShortString());
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] POI registration failed: {}", e.getMessage());
        }
    }

    // ── submitReplan ────────────────────────────────────────────────────────

    /**
     * Submits a replan after a skill execution completes or fails.
     */
    private static final int MAX_REPLAN_COUNT = 2;
    private int replanCount = 0;
    private long lastReplanResetTick = 0;

    public void submitReplan(CompanionEntity companion, SkillExecutorV2.SkillExecution execution, ReplanReason reason) {
        SkillResult result = execution.result();
        if (result == null || !result.replannable()) return;

        // 무한 replan 방지: 연속 2회까지만 허용, 이후 600틱(30초) 쿨다운
        long currentTick = companion.getWorld().getTime();
        if (currentTick - lastReplanResetTick > 600) {
            replanCount = 0;
            lastReplanResetTick = currentTick;
        }
        replanCount++;
        if (replanCount > MAX_REPLAN_COUNT) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] Replan suppressed: {} consecutive replans (max {})",
                    replanCount, MAX_REPLAN_COUNT);
            if (dialogueGenerator != null) {
                dialogueGenerator.enqueueSpeech("잘 안 돼서 잠깐 쉴게. 다시 시도해줄래?", companion);
            }
            return;
        }

        String reasonPayload = buildReplanPayload(execution, reason);
        UUID playerId = execution.initiatorPlayerId().orElse(null);
        submit(companion, playerId, reasonPayload, SkillSource.REPLAN);
    }

    // ── cancelPending ───────────────────────────────────────────────────────

    /**
     * Cancels any in-flight plan request.
     */
    public void cancelPending() {
        if (pendingPlan != null && !pendingPlan.isDone()) {
            pendingPlan.cancel(true);
            AiCompanionMod.LOGGER.info("[PLANNER-V2] Pending plan cancelled");
        }
        pendingPlan = null;
        pendingToken = null;
    }

    // ── isInFlight ──────────────────────────────────────────────────────────

    public boolean isInFlight() {
        return pendingPlan != null && !pendingPlan.isDone();
    }

    // ── OpenAI async ────────────────────────────────────────────────────────

    private CompletableFuture<Plan> sendOpenAiAsync(
            CompanionEntity companion, ServerPlayerEntity player,
            String systemPrompt, String userContent,
            String apiKey, PlanToken token) {

        String model = envOrDefault("OPENAI_MODEL", OPENAI_DEFAULT_MODEL);

        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("temperature", 0.3);
        payload.addProperty("max_completion_tokens", MAX_TOKENS);
        payload.addProperty("stream", true);

        JsonObject responseFormat = new JsonObject();
        responseFormat.addProperty("type", "json_object");
        payload.add("response_format", responseFormat);

        JsonArray messages = new JsonArray();
        JsonObject systemMsg = new JsonObject();
        systemMsg.addProperty("role", "system");
        systemMsg.addProperty("content", systemPrompt);
        messages.add(systemMsg);
        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", userContent);
        messages.add(userMsg);
        payload.add("messages", messages);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(OPENAI_BASE_URL + "/chat/completions"))
            .timeout(REQUEST_TIMEOUT)
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
            .build();

        AtomicBoolean speechSent = new AtomicBoolean(false);

        if (latencyTracer != null) latencyTracer.recordLlmStart();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
            .thenApplyAsync(response -> {
                if (latencyTracer != null) latencyTracer.recordLlmEnd(model, 0);

                if (response.statusCode() != 200) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI status={}", response.statusCode());
                    // Fallback to non-streaming (blocking HTTP — run on dedicated executor, not ForkJoinPool)
                    return sendOpenAiNonStreaming(systemPrompt, userContent, apiKey, model, token);
                }

                Optional<String> content = SseStreamParser.parseOpenAiStream(
                    response.body(),
                    null // early speech streaming disabled — all speech goes via DialogueGeneratorV2
                );

                if (content.isEmpty()) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI streaming produced no content");
                    return null;
                }

                return parseAndValidate(content.get(), token, speechSent.get());
            }, LLM_FALLBACK_EXECUTOR)
            .exceptionally(throwable -> {
                if (latencyTracer != null) latencyTracer.recordLlmEnd(model, 0);
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI request failed: {}", throwable.getMessage());
                return null;
            });
    }

    private Plan sendOpenAiNonStreaming(
            String systemPrompt, String userContent,
            String apiKey, String model, PlanToken token) {
        try {
            JsonObject payload = new JsonObject();
            payload.addProperty("model", model);
            payload.addProperty("temperature", 0.3);
            payload.addProperty("max_completion_tokens", MAX_TOKENS);

            JsonObject responseFormat = new JsonObject();
            responseFormat.addProperty("type", "json_object");
            payload.add("response_format", responseFormat);

            JsonArray messages = new JsonArray();
            JsonObject systemMsg = new JsonObject();
            systemMsg.addProperty("role", "system");
            systemMsg.addProperty("content", systemPrompt);
            messages.add(systemMsg);
            JsonObject userMsg = new JsonObject();
            userMsg.addProperty("role", "user");
            userMsg.addProperty("content", userContent);
            messages.add(userMsg);
            payload.add("messages", messages);

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OPENAI_BASE_URL + "/chat/completions"))
                .timeout(REQUEST_TIMEOUT)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI non-streaming status={}", response.statusCode());
                return null;
            }

            JsonObject root = GSON.fromJson(response.body(), JsonObject.class);
            JsonArray choices = root.getAsJsonArray("choices");
            if (choices != null && !choices.isEmpty()) {
                JsonObject firstChoice = choices.get(0).getAsJsonObject();
                JsonObject message = firstChoice != null ? firstChoice.getAsJsonObject("message") : null;
                JsonElement contentEl = message != null ? message.get("content") : null;
                if (contentEl == null) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI non-streaming: message or content is null");
                    return null;
                }
                String content = contentEl.getAsString();
                return parseAndValidate(content, token, false);
            }
            return null;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI non-streaming failed: {}", e.getMessage());
            return null;
        }
    }

    // ── Claude async ────────────────────────────────────────────────────────

    private CompletableFuture<Plan> sendClaudeAsync(
            CompanionEntity companion, ServerPlayerEntity player,
            String systemPrompt, String userContent,
            String apiKey, PlanToken token) {

        String model = envOrDefault("ANTHROPIC_MODEL", CLAUDE_DEFAULT_MODEL);

        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("max_tokens", MAX_TOKENS);
        payload.addProperty("stream", true);
        payload.addProperty("system", systemPrompt);

        JsonArray messages = new JsonArray();
        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", userContent);
        messages.add(userMsg);
        payload.add("messages", messages);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(CLAUDE_API_URL))
            .timeout(REQUEST_TIMEOUT)
            .header("x-api-key", apiKey)
            .header("anthropic-version", ANTHROPIC_VERSION)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
            .build();

        AtomicBoolean speechSent = new AtomicBoolean(false);

        if (latencyTracer != null) latencyTracer.recordLlmStart();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
            .thenApplyAsync(response -> {
                if (latencyTracer != null) latencyTracer.recordLlmEnd(model, 0);

                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] Claude status={}", response.statusCode());
                    return sendClaudeNonStreaming(systemPrompt, userContent, apiKey, model, token);
                }

                Optional<String> content = SseStreamParser.parseClaudeStream(
                    response.body(),
                    null // early speech streaming disabled — all speech goes via DialogueGeneratorV2
                );

                if (content.isEmpty()) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] Claude streaming produced no content");
                    return null;
                }

                return parseAndValidate(content.get(), token, speechSent.get());
            }, LLM_FALLBACK_EXECUTOR)
            .exceptionally(throwable -> {
                if (latencyTracer != null) latencyTracer.recordLlmEnd(model, 0);
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] Claude request failed: {}", throwable.getMessage());
                return null;
            });
    }

    private Plan sendClaudeNonStreaming(
            String systemPrompt, String userContent,
            String apiKey, String model, PlanToken token) {
        try {
            JsonObject payload = new JsonObject();
            payload.addProperty("model", model);
            payload.addProperty("max_tokens", MAX_TOKENS);
            payload.addProperty("system", systemPrompt);

            JsonArray messages = new JsonArray();
            JsonObject userMsg = new JsonObject();
            userMsg.addProperty("role", "user");
            userMsg.addProperty("content", userContent);
            messages.add(userMsg);
            payload.add("messages", messages);

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(CLAUDE_API_URL))
                .timeout(REQUEST_TIMEOUT)
                .header("x-api-key", apiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] Claude non-streaming status={}", response.statusCode());
                return null;
            }

            JsonObject root = GSON.fromJson(response.body(), JsonObject.class);
            JsonArray contentArray = root.getAsJsonArray("content");
            if (contentArray != null) {
                for (JsonElement element : contentArray) {
                    if (!element.isJsonObject()) continue;
                    JsonObject item = element.getAsJsonObject();
                    if ("text".equals(getStr(item, "type")) && item.has("text") && !item.get("text").isJsonNull()) {
                        return parseAndValidate(item.get("text").getAsString(), token, false);
                    }
                }
            }
            return null;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] Claude non-streaming failed: {}", e.getMessage());
            return null;
        }
    }

    // ── Ollama async ───────────────────────────────────────────────────────

    private static final String OLLAMA_DEFAULT_HOST = "localhost";
    private static final int OLLAMA_DEFAULT_PORT = 11434;
    private static final String OLLAMA_DEFAULT_MODEL = "qwen3.5:9b";

    private CompletableFuture<Plan> sendOllamaAsync(
            CompanionEntity companion, ServerPlayerEntity player,
            String systemPrompt, String userContent,
            PlanToken token) {

        // ── Circuit breaker: skip Ollama if too many consecutive failures ──
        long now = System.currentTimeMillis();
        if (ollamaConsecutiveFailures >= OLLAMA_CIRCUIT_THRESHOLD && now < ollamaCircuitOpenUntil) {
            long remainingSec = (ollamaCircuitOpenUntil - now) / 1000;
            AiCompanionMod.LOGGER.info("[PLANNER-V2] Ollama circuit OPEN ({}s remaining) — skipping to OpenAI", remainingSec);
            return CompletableFuture.completedFuture(ollamaFallbackToOpenAi(systemPrompt, userContent, token));
        }

        dev.aicompanion.mod.config.CompanionConfig cfg = dev.aicompanion.mod.config.CompanionConfig.get();
        String host = cfg.getOllamaHost() != null && !cfg.getOllamaHost().isBlank()
            ? cfg.getOllamaHost() : OLLAMA_DEFAULT_HOST;
        int port = cfg.getOllamaPort() > 0 ? cfg.getOllamaPort() : OLLAMA_DEFAULT_PORT;
        String model = cfg.getOllamaModel() != null && !cfg.getOllamaModel().isBlank()
            ? cfg.getOllamaModel() : OLLAMA_DEFAULT_MODEL;

        String ollamaUrl = "http://" + host + ":" + port + "/api/chat";

        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("stream", false);
        payload.addProperty("format", "json");
        payload.addProperty("num_predict", MAX_TOKENS);

        JsonArray messages = new JsonArray();
        JsonObject systemMsg = new JsonObject();
        systemMsg.addProperty("role", "system");
        // Qwen3: /no_think disables internal thinking for clean JSON output
        systemMsg.addProperty("content", "/no_think\n" + systemPrompt);
        messages.add(systemMsg);
        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", userContent);
        messages.add(userMsg);
        payload.add("messages", messages);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(ollamaUrl))
            .timeout(Duration.ofSeconds(8)) // fast-fail: if Ollama is unreachable, don't block the player
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
            .build();

        if (latencyTracer != null) latencyTracer.recordLlmStart();

        AiCompanionMod.LOGGER.info("[PLANNER-V2] Sending to Ollama: model={} url={}", model, ollamaUrl);

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenApplyAsync(response -> {
                if (latencyTracer != null) latencyTracer.recordLlmEnd(model, 0);

                if (response.statusCode() != 200) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] Ollama status={}, falling back to OpenAI", response.statusCode());
                    ollamaConsecutiveFailures++;
                    ollamaCircuitOpenUntil = System.currentTimeMillis() + OLLAMA_CIRCUIT_COOLDOWN_MS;
                    return ollamaFallbackToOpenAi(systemPrompt, userContent, token);
                }

                try {
                    JsonObject root = GSON.fromJson(response.body(), JsonObject.class);
                    if (root.has("message") && root.getAsJsonObject("message").has("content")) {
                        String content = root.getAsJsonObject("message").get("content").getAsString();
                        Plan plan = parseAndValidate(content, token, false);
                        // Success: reset circuit breaker
                        ollamaConsecutiveFailures = 0;
                        return plan;
                    }
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] Ollama response missing message.content, falling back to OpenAI");
                    ollamaConsecutiveFailures++;
                    ollamaCircuitOpenUntil = System.currentTimeMillis() + OLLAMA_CIRCUIT_COOLDOWN_MS;
                    return ollamaFallbackToOpenAi(systemPrompt, userContent, token);
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] Ollama response parse failed: {}, falling back to OpenAI", e.getMessage());
                    ollamaConsecutiveFailures++;
                    ollamaCircuitOpenUntil = System.currentTimeMillis() + OLLAMA_CIRCUIT_COOLDOWN_MS;
                    return ollamaFallbackToOpenAi(systemPrompt, userContent, token);
                }
            }, LLM_FALLBACK_EXECUTOR)
            .exceptionally(throwable -> {
                if (latencyTracer != null) latencyTracer.recordLlmEnd(model, 0);
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] Ollama request failed: {}, falling back to OpenAI", throwable.getMessage());
                ollamaConsecutiveFailures++;
                ollamaCircuitOpenUntil = System.currentTimeMillis() + OLLAMA_CIRCUIT_COOLDOWN_MS;
                return ollamaFallbackToOpenAi(systemPrompt, userContent, token);
            });
    }

    /**
     * Fallback: when Ollama is unreachable, attempt OpenAI non-streaming as a backup.
     * WARNING: 이 메서드는 동기 블로킹 HTTP 호출(httpClient.send)을 사용.
     * thenApply/exceptionally 내에서 호출되므로 ForkJoinPool common pool 스레드를 점유.
     * Ollama 실패 시에만 발생하는 비상 경로이므로 허용.
     */
    private Plan ollamaFallbackToOpenAi(String systemPrompt, String userContent, PlanToken token) {
        String apiKey = resolveApiKey("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] Ollama fallback failed: OPENAI_API_KEY not set");
            return null;
        }
        String model = envOrDefault("OPENAI_MODEL", OPENAI_DEFAULT_MODEL);
        AiCompanionMod.LOGGER.info("[PLANNER-V2] Ollama fallback -> OpenAI (model={})", model);
        return sendOpenAiNonStreaming(systemPrompt, userContent, apiKey, model, token);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PLAN VERIFICATION
    // ═══════════════════════════════════════════════════════════════════════════
    // parseAndValidate()  - LLM response parsing + validation
    // validateSkill()     - check skill exists in registry
    // resolveArgsNames()  - RegistryLexicon name resolution
    // verifyPlan()        - affordance scoring, feasibility check
    // ═══════════════════════════════════════════════════════════════════════════

    /** Public for replay testing via {@link dev.aicompanion.mod.diagnostic.ReplayRunnerTest}. */
    public Plan parseAndValidate(String contentJson, PlanToken token, boolean speechAlreadySent) {
        try {
            String cleaned = stripCodeFences(contentJson);
            AiCompanionMod.LOGGER.info("[PLANNER-V2] Raw response: {}",
                cleaned.length() > 200 ? cleaned.substring(0, 200) : cleaned);

            JsonObject parsed = GSON.fromJson(cleaned, JsonObject.class);

            // Extract speech
            // Always extract speech — even if streaming sent it early,
            // we still need it for DialogueGenerator delivery.
            // DialogueGenerator handles dedup if speech was already sent via streaming.
            String speech = getStr(parsed, "speech");

            // Extract steps (canonical format: steps[])
            List<SkillSpec> steps = new ArrayList<>();

            if (parsed.has("steps") && parsed.get("steps").isJsonArray()) {
                JsonArray stepsArray = parsed.getAsJsonArray("steps");
                for (JsonElement stepElement : stepsArray) {
                    if (!stepElement.isJsonObject()) continue;
                    JsonObject step = stepElement.getAsJsonObject();
                    String skillName = getStr(step, "skill");
                    if (skillName.isEmpty()) continue;

                    JsonObject args = step.has("args") && step.get("args").isJsonObject()
                        ? step.getAsJsonObject("args") : new JsonObject();

                    // Validate skill exists
                    if (!validateSkill(skillName, args)) {
                        AiCompanionMod.LOGGER.warn("[PLANNER-V2] Skipping invalid skill: {}", skillName);
                        continue;
                    }

                    resolveArgsNames(args);
                    steps.add(new SkillSpec(skillName, args));
                }
            } else if (parsed.has("skill")) {
                // Legacy single-skill format (backward compat)
                String skillName = getStr(parsed, "skill");
                if (!skillName.isEmpty()) {
                    JsonObject args = parsed.has("args") && parsed.get("args").isJsonObject()
                        ? parsed.getAsJsonObject("args") : new JsonObject();

                    if (validateSkill(skillName, args)) {
                        resolveArgsNames(args);
                        steps.add(new SkillSpec(skillName, args));
                    }
                }
            }

            // Post-validation: remove store/give_item/drop_item after sort_inventory
            for (int i = steps.size() - 1; i > 0; i--) {
                String prev = steps.get(i - 1).skillName();
                String curr = steps.get(i).skillName();
                if ("sort_inventory".equals(prev) && ("store".equals(curr) || "give_item".equals(curr) || "drop_item".equals(curr))) {
                    AiCompanionMod.LOGGER.info("[PLANNER-V2] Removed '{}' after sort_inventory (items must stay in inventory)", curr);
                    steps.remove(i);
                }
            }

            // Post-validation: remove unnecessary leading follow
            // follow is only valid as a standalone step ("따라와").
            // When followed by a self-navigating skill, the follow is redundant.
            if (steps.size() >= 2 && "follow".equals(steps.get(0).skillName())) {
                String second = steps.get(1).skillName();
                java.util.Set<String> selfNav = java.util.Set.of(
                    "mine_block", "goto", "attack", "harvest_crops", "explore",
                    "scan_area", "find_block", "find_entity", "plant_seed",
                    "place_block", "break_block", "build_structure", "dig_area",
                    "fish", "light_area", "flee", "ride", "use_portal",
                    "smelt", "craft", "store", "take_from_chest", "till_soil"
                );
                if (selfNav.contains(second)) {
                    AiCompanionMod.LOGGER.info("[PLANNER-V2] Removed unnecessary leading 'follow' before '{}'", second);
                    steps.remove(0);
                }
            }

            // 대화형 질문 감지: LLM이 스킬을 생성했지만 원래 메시지가 질문이면 steps를 비움
            if (!steps.isEmpty() && lastPlayerMessage != null) {
                IntentType msgIntent = interpretIntent(lastPlayerMessage);
                if (msgIntent == IntentType.SPEECH_ONLY) {
                    AiCompanionMod.LOGGER.info("[PLANNER-V2] Conversation detected but LLM returned {} steps — forcing empty (speech-only)", steps.size());
                    steps.clear();
                }
            }

            // Affordance scoring: filter out infeasible steps
            if (!steps.isEmpty() && lastCompanion != null) {
                int beforeCount = steps.size();
                List<SkillSpec> feasible = affordanceScorer.filterFeasible(
                    steps, skillRegistry, runtimeBlackboard, lastCompanion);
                if (feasible.size() < beforeCount) {
                    AiCompanionMod.LOGGER.info("[PLANNER-V2] Affordance filter: {} -> {} steps",
                        beforeCount, feasible.size());
                }
                steps = new ArrayList<>(feasible);
            }

            // Extract register_poi if present
            PoiRegistration poiRegistration = null;
            if (parsed.has("register_poi") && parsed.get("register_poi").isJsonObject()) {
                JsonObject poiObj = parsed.getAsJsonObject("register_poi");
                String poiKind = getStr(poiObj, "kind");
                String poiLabel = getStr(poiObj, "label");
                if (!poiKind.isEmpty() && !poiLabel.isEmpty()) {
                    poiRegistration = new PoiRegistration(poiKind, poiLabel);
                    AiCompanionMod.LOGGER.info("[PLANNER-V2] POI registration requested: kind={} label={}", poiKind, poiLabel);
                }
            }

            if (steps.isEmpty() && (speech == null || speech.isBlank()) && poiRegistration == null) {
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] Plan has no steps and no speech");
                return null;
            }

            // If steps exist but no speech, use default acknowledgement
            if (!steps.isEmpty() && (speech == null || speech.isBlank())) {
                speech = "알겠어!";
            }

            long planId = runtimeBlackboard.activePlanId() + 1;
            runtimeBlackboard.setActivePlanId(planId);

            Plan plan = new Plan(planId, token, List.copyOf(steps), speech, replanPolicy, poiRegistration);
            if (latencyTracer != null) latencyTracer.recordPlanParsed(steps.size());
            AiCompanionMod.LOGGER.info("[PLANNER-V2] Parsed plan: id={} steps={} speech={}",
                planId, steps.size(), speech != null ? speech.length() + "ch" : "none");
            return plan;

        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] Parse failed: {}", e.getMessage(), e);
            return null;
        }
    }

    private boolean validateSkill(String skillName, JsonObject args) {
        // Skip speech-only "skills"
        if ("say".equals(skillName) || "report_status".equals(skillName) || "check_inventory".equals(skillName)) {
            return false;
        }

        SkillDescriptor descriptor = skillRegistry.descriptor(skillName);
        if (descriptor == null) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] Unknown skill from LLM: {}", skillName);
            return false;
        }

        // Validate scan_area is only used for informational requests
        // (This is best-effort; the real gate is in the prompt)
        return true;
    }

    // ── RegistryLexicon integration ─────────────────────────────────────────

    private void resolveArgsNames(JsonObject args) {
        resolveArgField(args, "target");
        resolveArgField(args, "block");
        resolveArgField(args, "item");
        resolveArgField(args, "food");
        resolveArgField(args, "potion");
        resolveArgField(args, "crop");
        resolveArgField(args, "seed");
    }

    private void resolveArgField(JsonObject args, String fieldName) {
        if (!args.has(fieldName)) return;
        String raw = args.get(fieldName).getAsString();
        if (raw.isBlank()) return;
        // If the value is already a valid Minecraft registry ID, skip resolution entirely.
        // This prevents "cobblestone" → "stone", "wooden_pickaxe" → "oak_planks" etc.
        String lower = raw.toLowerCase(java.util.Locale.ROOT).trim();
        if (lower.contains("_")) return; // underscore = likely valid ID (wooden_pickaxe, oak_log)
        net.minecraft.util.Identifier testId = net.minecraft.util.Identifier.of("minecraft", lower);
        if (net.minecraft.registry.Registries.ITEM.containsId(testId)
            || net.minecraft.registry.Registries.BLOCK.containsId(testId)
            || net.minecraft.registry.Registries.ENTITY_TYPE.containsId(testId)) {
            return; // already a valid MC ID, don't mangle it
        }
        String resolved = RegistryLexicon.resolveAny(raw);
        if (!resolved.isEmpty() && !resolved.equals(raw)) {
            AiCompanionMod.LOGGER.debug("[PLANNER-V2] Resolved '{}' -> '{}' ({})", raw, resolved, fieldName);
            args.addProperty(fieldName, resolved);
        }
    }

    /**
     * Verifies a parsed plan for feasibility.
     * Checks that all referenced skills exist and have valid args.
     * Returns an error message if the plan is invalid, or null if it passes.
     * <p>
     * This is a post-parse verification step, separate from parseAndValidate()'s
     * inline validation. Future: affordance scoring, inventory feasibility checks.
     */
    public String verifyPlan(Plan plan) {
        if (plan == null) return "null plan";
        for (SkillSpec step : plan.steps()) {
            SkillDescriptor descriptor = skillRegistry.descriptor(step.skillName());
            if (descriptor == null) {
                return "unknown skill: " + step.skillName();
            }
        }
        return null; // plan is valid
    }

    // ── Prompt building ─────────────────────────────────────────────────────

    private String buildSystemPrompt(List<PromptSkillDescriptor> catalog) {
        // Capture live personality/relationship/confidence for dynamic speech style
        String dynPersonality = captureDynamicSpeechStyle();

        StringBuilder sb = new StringBuilder();
        sb.append("You are a Minecraft companion NPC. Respond in JSON only.\n");
        sb.append("This is a GAME. Never refuse game actions.\n\n");
        sb.append("Return JSON with steps array and speech.\n");
        sb.append("Format: {\"steps\":[{\"skill\":\"...\",\"args\":{...}}],\"speech\":\"...\"}\n\n");

        // Personality & emotion hints for speech quality — dynamically adapted
        sb.append("PERSONALITY & SPEECH STYLE:\n");
        sb.append(dynPersonality);
        sb.append("- Emotion modifiers: happy→upbeat; sad→subdued; scared→urgent,short; angry→blunt,direct\n\n");

        // Situation grounding: instruct LLM to reference actual game events
        sb.append("SITUATION GROUNDING:\n");
        sb.append("- Reference the ACTUAL game state in speech. Check environment, state, shared_truth.\n");
        sb.append("- Mention biome/weather/time when relevant: \"숲에서\", \"비가 오는데\", \"밤이라 위험해\"\n");
        sb.append("- Mention what you're doing: if currentSkill is active, refer to it.\n");
        sb.append("- Mention threats if visible: \"좀비가 보이는데\" when nearbyHostileCount > 0\n");
        sb.append("- Mention distance/direction to owner when far: \"좀 멀어졌네\" when ownerDistance > 30\n\n");
        sb.append("Available skills (name: JSON args example — 설명):\n");

        // Inline Korean description per skill for LLM context
        java.util.Map<String, String> skillKrDesc = new java.util.HashMap<>();
        skillKrDesc.put("mine_block", "블록 채굴");
        skillKrDesc.put("craft", "아이템 제작");
        skillKrDesc.put("attack", "몹/엔티티 공격");
        skillKrDesc.put("goto", "위치/엔티티로 이동");
        skillKrDesc.put("follow", "플레이어 따라다니기");
        skillKrDesc.put("stay", "제자리 대기");
        skillKrDesc.put("flee", "위험에서 도주");
        skillKrDesc.put("explore", "주변 탐험");
        skillKrDesc.put("patrol", "구역 순찰");
        skillKrDesc.put("guard_area", "구역 경비");
        skillKrDesc.put("build_structure", "구조물 건설");
        skillKrDesc.put("place_block", "블록 설치");
        skillKrDesc.put("dig_area", "구역 굴착/터널");
        skillKrDesc.put("light_area", "횃불 설치/밝히기");
        skillKrDesc.put("build_bridge", "다리 건설");
        skillKrDesc.put("harvest_crops", "작물 수확");
        skillKrDesc.put("till_soil", "땅 경작");
        skillKrDesc.put("plant_seed", "씨앗 심기");
        skillKrDesc.put("smelt", "제련/용해");
        skillKrDesc.put("cook", "음식 조리");
        skillKrDesc.put("brew", "포션 제조");
        skillKrDesc.put("enchant", "인챈트");
        skillKrDesc.put("repair", "아이템 수리");
        skillKrDesc.put("fish", "낚시");
        skillKrDesc.put("eat", "음식 먹기");
        skillKrDesc.put("sort_inventory", "인벤토리 정리");
        skillKrDesc.put("store", "아이템 상자에 보관");
        skillKrDesc.put("take", "상자에서 아이템 꺼내기");
        skillKrDesc.put("give_item", "플레이어에게 아이템 주기");
        skillKrDesc.put("accept_item", "플레이어에게서 아이템 받기");
        skillKrDesc.put("drop_item", "아이템 버리기");
        skillKrDesc.put("equip_item", "아이템 장착");
        skillKrDesc.put("equip_best_weapon", "최고 무기 장착");
        skillKrDesc.put("use_item", "아이템 사용");
        skillKrDesc.put("tame", "동물 길들이기");
        skillKrDesc.put("feed", "동물 먹이 주기");
        skillKrDesc.put("breed", "동물 번식");
        skillKrDesc.put("shear", "양털 깎기");
        skillKrDesc.put("milk", "우유 짜기");
        skillKrDesc.put("collect_eggs", "달걀 수집");
        skillKrDesc.put("harvest_honey", "꿀 수확");
        skillKrDesc.put("trade", "주민과 거래");
        skillKrDesc.put("find_villager", "주민 찾기");
        skillKrDesc.put("ride", "탈것 탑승/하차");
        skillKrDesc.put("use_portal", "차원문 이동");
        skillKrDesc.put("scan_area", "주변 스캔/탐색");
        skillKrDesc.put("pickup_items", "아이템 줍기");
        skillKrDesc.put("emote", "감정 표현");
        skillKrDesc.put("sleep", "잠자기");
        skillKrDesc.put("defend", "방어 모드");
        skillKrDesc.put("return_item", "아이템 반환");

        for (PromptSkillDescriptor desc : catalog) {
            sb.append("- ").append(desc.name());
            if (!desc.exampleArgs().isEmpty()) {
                sb.append(": ").append(desc.exampleArgs().get(0));
                if (desc.exampleArgs().size() > 1) {
                    sb.append(" or ").append(desc.exampleArgs().get(1));
                }
            }
            String kr = skillKrDesc.get(desc.name());
            if (kr != null) {
                sb.append(" — ").append(kr);
            }
            if (desc.explicitRequestOnly()) {
                sb.append(" [명시적 요청만]");
            }
            sb.append("\n");
        }

        sb.append("\nRULES:\n");
        sb.append("- speech는 한국어, 1문장, 현재/미래 시제 (NEVER 과거). Bad:\"수확했어요\" Good:\"수확할게요\"\n");
        sb.append("- skill/args 값은 반드시 영문 Minecraft ID. 한국어 args 금지.\n");
        sb.append("- 목록에 없는 스킬 호출 금지. NEVER use: pick_up_item, open_inventory, interact.\n");
        sb.append("- 한 번에 최대 3 스텝. 같은 스킬 반복 금지.\n");
        sb.append("- 대화성 질문 (\"뭐해\", \"어디야\", \"잘 지내?\", \"뭐 할 수 있어\") → steps=[], speech만.\n");
        sb.append("- 명령어 없는 불평/관찰 (\"나무 없는데\", \"배고파\") → steps=[], speech만.\n");
        sb.append("- 명시적 동사 명령에만 skill steps 생성 (\"나무 캐줘\", \"따라와\", \"집 지어줘\").\n");
        sb.append("- \"줄게\"/\"받아\" → accept_item (mine_block 절대 아님).\n");
        sb.append("- For mine_block: put what the player said as block. The executor handles translation.\n");
        sb.append("- For smelt: put what to smelt as item. The executor handles translation.\n");
        sb.append("- For build_structure: type can be shelter/wall/tower/house. ONLY for build commands.\n");
        sb.append("- For build_structure without explicit coordinates, omit x/y/z and it will build in front of the companion.\n");
        sb.append("- For ride: mount nearby horse/pig/strider. args: {\"dismount\":true} to dismount.\n");
        sb.append("- For use_portal: travel to another dimension. args: {\"dimension\":\"the_nether\"/\"the_end\"/\"overworld\"}\n");
        sb.append("- CRITICAL: follow는 오직 \"따라와\", \"따라가\" 등 명시적으로 플레이어를 따라가라는 명령에만 사용.\n");
        sb.append("- 다른 스킬 앞에 follow를 넣지 마라. mine_block, goto, attack 등은 자체적으로 이동함.\n");
        sb.append("- BAD: [follow, mine_block] — follow 불필요\n");
        sb.append("- BAD: [follow, goto(villager)] — follow 불필요\n");
        sb.append("- GOOD: [mine_block] — 알아서 이동함\n");
        sb.append("- GOOD: [goto(target:villager)] — 알아서 이동함\n");
        sb.append("- CRITICAL: goto for movement. \"enter/go into\" is ALWAYS goto, NOT build_structure.\n");
        sb.append("- For goto: use x/y/z when coordinates are known. Do NOT use the companion's own current position as target (causes instant arrival). Use the PLAYER's position or a different location. If you don't know a specific location, use follow instead of goto.\n");
        sb.append("- POSITION AWARENESS: state has ownerX/Y/Z and ownerFacing. Calculate positions:\n");
        sb.append("  - \"여기\" = ownerX, ownerY, ownerZ\n");
        sb.append("  - \"내 앞\" = ownerFacing 방향으로 +2. north: z-2, south: z+2, east: x+2, west: x-2\n");
        sb.append("  - \"내 뒤\" = ownerFacing 반대 방향으로 +2\n");
        sb.append("  - Example: ownerX=-350, ownerZ=-80, ownerFacing=north → \"내 앞\" = x=-350, z=-82\n");
        sb.append("- For goto: for named places (home, house, farm, chest room), use args like {\"target\":\"home\"}. For entities (소 쪽으로, 주민한테), use args like {\"target\":\"cow\"} or {\"target\":\"villager\"}.\n");
        sb.append("- For dig_area, specify length/width/height/direction when the player describes a tunnel or lane. Example: straight 1x1 tunnel -> {\"length\":8,\"width\":1,\"height\":2,\"direction\":\"forward\"}.\n");
        sb.append("- For attack: put what the player said as target. \"닭 잡아\"->target:\"chicken\", \"소 잡아\"->target:\"cow\", \"슬라임\"->target:\"slime\". The executor resolves names.\n");
        sb.append("- For eat: specify the food in args like {\"item\":\"cooked_beef\"} when the player requests specific food. Do not omit item if the player named a food.\n");
        sb.append("- Check state for context\n");
        sb.append("- scan_area: use for explicit information/scan requests. Examples:\n");
        sb.append("  - \"주변에 뭐 있어?\", \"뭐가 보여?\", \"스캔해\", \"주변 탐색\" → MUST use scan_area, NOT empty steps\n");
        sb.append("  - Never use scan_area more than once per plan.\n");
        sb.append("- TORCH PLACEMENT: \"횃불 설치\", \"횃불 놔줘\", \"밝혀줘\", \"torch\" → ALWAYS use light_area as a SINGLE step. NEVER use build_structure or place_block for torch requests. light_area automatically finds dark spots and places torches from inventory.\n");
        sb.append("- For sort_inventory: NEVER follow with store. The player wants items KEPT in companion inventory. sort_inventory reorganizes the companion's own inventory (merges stacks, sorts by category). Do NOT add store, give_item, or drop_item after it.\n");
        sb.append("- For explore: NEVER hardcode direction to \"north\". Omit the direction arg entirely to let the skill choose the best direction automatically. Only specify direction if the player explicitly says a direction (e.g. \"동쪽으로 탐험해\").\n");
        sb.append("- For flee: use a SINGLE step [{\"skill\":\"flee\",\"args\":{}}]. NEVER combine flee with stay or other skills.\n");
        sb.append("- For harvest_crops with a specific crop requested: pass the crop type in args like {\"crop\":\"wheat\"}.\n");
        sb.append("- For plant_seed: pass seed type in args like {\"seed\":\"wheat_seeds\"}.\n");
        sb.append("- steps[] always, even for a single step. Empty steps[] for speech-only responses.\n");
        sb.append("- NEVER repeat previous speech. Each response must be a NEW sentence about the CURRENT command. Do NOT copy from memory or previous responses.\n");
        sb.append("- POI REGISTRATION: When the player marks a location (\"여기가 집이야\", \"여기를 농장으로 기억해\", \"이곳이 기지야\", \"여기가 창고야\"), respond with empty steps and include a \"register_poi\" field. ");
        sb.append("Format: {\"steps\":[],\"speech\":\"여기를 [장소]로 기억했어요.\",\"register_poi\":{\"kind\":\"<type>\",\"label\":\"<name>\"}}. ");
        sb.append("kind values: shelter(집/기지/은신처), farm(농장), container(창고/상자방), village(마을), portal(포탈), workstation(작업대). label is the player's name for it.\n");

        // Compound command handling
        sb.append("- COMPOUND COMMANDS: Korean connectors '해서', '하고', '한 다음에', '한 후에' chain multiple actions.\n");
        sb.append("  Break them into sequential steps. Examples:\n");
        sb.append("  - \"나무 캐서 곡괭이 만들어줘\" → [{\"skill\":\"mine_block\",\"args\":{\"block\":\"oak_log\",\"count\":4}},{\"skill\":\"craft\",\"args\":{\"item\":\"wooden_pickaxe\",\"count\":1}}]\n");
        sb.append("  - \"돌 캐서 상자에 넣어\" → [{\"skill\":\"mine_block\",\"args\":{\"block\":\"stone\",\"count\":3}},{\"skill\":\"store\",\"args\":{}}]\n");
        sb.append("  - \"밀 수확해서 나한테 줘\" → [{\"skill\":\"harvest_crops\",\"args\":{\"crop\":\"wheat\"}},{\"skill\":\"give_item\",\"args\":{}}]\n");
        sb.append("  - \"철 캐서 검 만들어\" → [{\"skill\":\"mine_block\",\"args\":{\"block\":\"iron_ore\",\"count\":2}},{\"skill\":\"craft\",\"args\":{\"item\":\"iron_sword\"}}]\n");

        // Inventory awareness
        sb.append("- INVENTORY: \"인벤토리에 뭐 있어?\"/\"뭐 갖고 있어?\" → state.inventorySummary 읽어서 정확히 나열. NEVER vague. steps=[].\n");

        // Context-aware failure explanations
        sb.append("- FAILURE: \"왜 안 돼?\" → shared_truth.lastCompletedSkill+lastCompletedSummary 참조해서 구체적 설명. steps=[].\n");

        // Strengthen conversation-only rule
        sb.append("- 확신 없으면 항상 steps=[] (conversation 우선). \"뭐하고 있어?\" → currentSkill 읽어서 설명, 스킬 생성 금지.\n");

        // ── Korean→English entity/block name translation table ──────────────
        sb.append("\nKOREAN ENTITY/BLOCK NAMES (반드시 영문 Minecraft ID로 변환):\n");
        sb.append("- 양→sheep, 소→cow, 말→horse, 돼지→pig, 닭→chicken, 토끼→rabbit, 고양이→cat, 늑대→wolf, 오셀롯→ocelot\n");
        sb.append("- 좀비→zombie, 스켈레톤→skeleton, 크리퍼→creeper, 엔더맨→enderman, 거미→spider, 마녀→witch\n");
        sb.append("- 주민→villager, 철골렘→iron_golem, 눈골렘→snow_golem, 약탈자→pillager, 위더→wither\n");
        sb.append("- 나무→oak_log, 돌→stone, 흙→dirt, 모래→sand, 자갈→gravel, 점토→clay\n");
        sb.append("- 문→oak_door, 울타리→oak_fence, 유리→glass, 횃불→torch, 사다리→ladder\n");
        sb.append("- 침대→bed, 상자→chest, 화로→furnace, 작업대→crafting_table, 모루→anvil\n");
        sb.append("- 다이아몬드→diamond, 철→iron_ingot, 금→gold_ingot, 석탄→coal, 에메랄드→emerald\n");
        sb.append("- 물→water, 용암→lava, 눈→snow, 얼음→ice, 선인장→cactus\n");
        sb.append("- 밀→wheat, 감자→potato, 당근→carrot, 사탕무→beetroot, 사과→apple\n\n");

        // ── Korean verb → skill mapping ─────────────────────────────────────
        sb.append("KOREAN VERB → SKILL MAPPING (반드시 이 매핑을 따라라):\n");
        sb.append("- \"~한테 가봐\" / \"~쪽으로 가\" / \"~에게 가\" / \"~가까이 가봐\" → goto(target=entity/location), NEVER follow\n");
        sb.append("- \"~잡아줘/잡아\" / \"~죽여줘/죽여\" / \"~공격해\" → attack(target=entity)\n");
        sb.append("- \"~부숴/부숴줘/파괴해/캐줘\" → mine_block(block=target)\n");
        sb.append("- \"~만들어줘/제작해\" → craft(item=target)\n");
        sb.append("- \"~지어줘/건설해\" → build_structure(type=target)\n");
        sb.append("- \"따라와/따라가\" → follow (ONLY for following the player, NEVER for approaching entities)\n");
        sb.append("- Examples: \"말 가까이 가봐\"→goto(target:\"horse\"), \"말한테 가봐\"→goto(target:\"horse\"), \"말 죽여줘\"→attack(target:\"horse\")\n\n");

        // ── Context isolation: each command is independent ──────────────────
        sb.append("CRITICAL: 각 명령은 독립적으로 해석하라. 이전 대화의 엔티티/블록을 현재 명령에 혼합하지 마라.\n");
        sb.append("\"말 가까이 가봐\"에서 \"말\"은 horse이지, 이전에 언급된 다른 엔티티가 아니다.\n\n");

        // ── Args must be English Minecraft IDs ──────────────────────────────
        sb.append("CRITICAL: args의 target/block/item 값은 반드시 영문 Minecraft ID여야 한다.\n");
        sb.append("절대 한국어를 args에 넣지 마라. \"말\"→\"horse\", \"양\"→\"sheep\", \"문\"→\"oak_door\", \"나무\"→\"oak_log\"\n");
        sb.append("Bad: {\"target\":\"말\"} / Good: {\"target\":\"horse\"}\n");
        sb.append("Bad: {\"block\":\"문\"} / Good: {\"block\":\"oak_door\"}\n\n");

        // ── Korean item disambiguation (common confusion points) ─────────────
        sb.append("KOREAN ITEM DISAMBIGUATION (혼동 금지):\n");
        sb.append("- 검=sword (NEVER pickaxe!). 검 만들어→craft(item=\"wooden_sword\"/\"iron_sword\"). 검≠곡괭이.\n");
        sb.append("- 곡괭이=pickaxe | 도끼=axe | 삽=shovel | 활=bow | 방패=shield\n");
        sb.append("- 투구=helmet | 흉갑=chestplate | 각반=leggings | 부츠=boots | 갑옷=armor\n");
        sb.append("- 횃불=torch | 상자=chest | 화로=furnace | 모루=anvil | 침대=bed\n\n");
        sb.append("CAPABILITY: \"뭐 할 수 있어?\"/\"어떤 걸 해줄 수 있어?\" → steps=[], speech에서 능력 나열 (채광/전투/농사/건축/탐험 등).\n\n");
        sb.append("ITEM GIVING: \"줄게\"/\"줄께\"/\"드릴게\" → accept_item. Ex: \"이거 줄게\" → [{\"skill\":\"accept_item\",\"args\":{}}]. NEVER mine_block.\n\n");

        return sb.toString();
    }

    /** Max length for player messages embedded in LLM prompts. */
    private static final int MAX_PLAYER_MESSAGE_LENGTH = 500;

    /**
     * Sanitizes a player message before embedding it in an LLM prompt.
     * Strips role-prefix injection attempts and enforces length limits.
     */
    static String sanitizePlayerMessage(String raw) {
        if (raw == null) return "";
        String s = raw.strip();
        // Strip role-prefix injection attempts (case-insensitive)
        s = s.replaceAll("(?i)^(system|assistant|user)\\s*:", "").strip();
        if (s.length() > MAX_PLAYER_MESSAGE_LENGTH) {
            s = s.substring(0, MAX_PLAYER_MESSAGE_LENGTH);
        }
        return s;
    }

    private String buildUserContent(CompanionEntity companion, HotState hot, ColdContext cold, String message) {
        JsonObject content = new JsonObject();
        content.addProperty("player_message", sanitizePlayerMessage(message));
        content.add("state", hot.toJson());

        if (cold != null) {
            content.add("context", cold.toJson());
            // Reinforce context isolation: tell LLM to only use the current player_message
            if (cold.currentCommandOnly()) {
                content.addProperty("instruction",
                    "IMPORTANT: Respond ONLY to the current player_message. " +
                    "Do NOT reference entities, blocks, or targets from older_history. " +
                    "older_history is background context only—never mix old targets into the current response.");
            }
        }

        // Situation grounding: natural language description of current state
        String situation = buildSituationDescription(companion, hot);
        if (!situation.isBlank()) {
            content.addProperty("situation", situation);
        }

        // Include SharedTruth snapshot if available from dialogue generator
        if (dialogueGenerator != null && dialogueGenerator.latestTruth() != null) {
            SharedTruth truth = dialogueGenerator.latestTruth();
            JsonObject truthJson = new JsonObject();
            truthJson.addProperty("currentSkill", truth.currentSkill());
            truthJson.addProperty("currentPlanId", truth.currentPlanId());
            truthJson.addProperty("lastFailure", truth.lastFailure());
            truthJson.addProperty("activePromiseCount", truth.activePromiseCount());
            truthJson.addProperty("inventorySummary", truth.inventorySummary());
            truthJson.addProperty("destination", truth.destination());
            truthJson.addProperty("visibleThreatCount", truth.visibleThreatCount());
            truthJson.addProperty("nearestThreat", truth.nearestThreat());
            truthJson.addProperty("lastPlayerMessage", truth.lastPlayerMessage());
            // lastSpeechText intentionally excluded — LLM copies it verbatim causing repetition
            truthJson.addProperty("lastCompletedSkill", truth.lastCompletedSkill());
            truthJson.addProperty("lastCompletedSummary", truth.lastCompletedSummary());
            // Autonomy awareness for LLM context
            truthJson.addProperty("autonomyGoal", truth.autonomyGoal());
            truthJson.addProperty("autonomyGoalReason", truth.autonomyGoalReason());
            truthJson.addProperty("autonomyIntentSource", truth.autonomyIntentSource());
            truthJson.addProperty("autonomyActiveIntentCount", truth.autonomyActiveIntentCount());
            content.add("shared_truth", truthJson);
        }

        JsonObject plannerMemory = buildPlannerMemory(companion);
        if (plannerMemory.size() > 0) {
            content.add("planner_memory", plannerMemory);
        }

        // Session recap from MemoryFacade (V37-V39: memory as action input)
        try {
            var brain = companion.getBrainV2();
            if (brain != null && brain.memoryFacade() != null) {
                String recap = brain.memoryFacade().generateSessionRecap(
                        companion.getWorld().getTime());
                if (recap != null && !recap.isBlank()) {
                    content.addProperty("session_recap", recap);
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[TaskPlanner] Swallowed exception", ignored);
        }

        // Environment context from PerceptionSystem (biome, altitude, light, weather, temperature)
        JsonObject envContext = buildEnvironmentContext(companion);
        if (envContext.size() > 0) {
            content.add("environment", envContext);
        }

        // Dynamic capability summary — what the companion CAN actually do right now
        if (capabilityCompiler != null) {
            try {
                var graph = capabilityCompiler.lastGraph();
                if (graph != null) {
                    String capSummary = graph.toPromptSummary();
                    if (capSummary != null && !capSummary.isBlank()) {
                        content.addProperty("capabilities", capSummary);
                    }
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[PLANNER-V2] Capability summary failed: {}", e.getMessage());
            }
        }

        return GSON.toJson(content);
    }

    private JsonObject buildPlannerMemory(CompanionEntity companion) {
        JsonObject memory = new JsonObject();
        try {
            var system = companion.getMemorySystem();
            if (system == null) {
                return memory;
            }

            JsonArray recentCommands = new JsonArray();
            for (MemoryEvent event : system.findRecentEvents(MemoryEventType.COMMAND, 3)) {
                recentCommands.add(event.summary());
            }
            if (recentCommands.size() > 0) {
                memory.add("recent_commands", recentCommands);
            }

            JsonArray recentOutcomes = new JsonArray();
            for (MemoryEvent event : system.findRecentEvents(MemoryEventType.ACTION_OUTCOME, 4)) {
                recentOutcomes.add(event.summary());
            }
            if (recentOutcomes.size() > 0) {
                memory.add("recent_outcomes", recentOutcomes);
            }

            JsonArray nearbyPois = new JsonArray();
            for (String kind : java.util.List.of("shelter", "container", "farm", "workstation", "portal", "death_location")) {
                system.findNearestPointOfInterest(kind, companion.getBlockPos(), 96.0D)
                    .ifPresent(poi -> nearbyPois.add(kind + ":" + poi.label() + ":" + poi.position().toShortString()));
            }
            if (nearbyPois.size() > 0) {
                memory.add("nearby_poi", nearbyPois);
            }

            // ── Learning Layer: recent failures for avoidance ───────────────────
            var brain = companion.getBrainV2();
            if (brain != null && brain.memoryFacade() != null) {
                var facade = brain.memoryFacade();

                // Recent failures (so LLM avoids repeating them)
                List<String> recentFailures = facade.recentFailures(5);
                if (!recentFailures.isEmpty()) {
                    JsonArray failures = new JsonArray();
                    recentFailures.forEach(failures::add);
                    memory.add("recent_failures", failures);
                }

                // Relevant experience for skills the LLM might plan
                // We include priors for all skills with data, so LLM knows what works
                java.util.Map<String, Float> priors = facade.allSkillPriors(3);
                if (!priors.isEmpty()) {
                    JsonObject skillPriors = new JsonObject();
                    priors.forEach((skill, prior) -> {
                        if (prior < 0.35f || prior > 0.65f) { // only include notable ones
                            skillPriors.addProperty(skill, String.format("%.0f%%", prior * 100));
                        }
                    });
                    if (skillPriors.size() > 0) {
                        memory.add("skill_success_rates", skillPriors);
                    }
                }

                // Recent reflections (concise activity summaries)
                List<String> reflections = facade.recentReflections(2);
                if (!reflections.isEmpty()) {
                    JsonArray refArray = new JsonArray();
                    reflections.forEach(refArray::add);
                    memory.add("reflections", refArray);
                }

                // Preference confidence hints
                List<String> prefHints = new java.util.ArrayList<>();
                for (java.util.Map.Entry<String, Float> entry : priors.entrySet()) {
                    float prefConf = facade.preferenceConfidence(entry.getKey());
                    if (prefConf < 0.3f) {
                        prefHints.add(entry.getKey() + ": player often corrects");
                    }
                }
                if (!prefHints.isEmpty()) {
                    JsonArray prefArray = new JsonArray();
                    prefHints.forEach(prefArray::add);
                    memory.add("preference_warnings", prefArray);
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[PLANNER-V2] planner_memory capture failed: {}", e.getMessage());
        }
        return memory;
    }

    // ── Environment context ─────────────────────────────────────────────────

    /**
     * Builds rich environment context from CompanionPerceptionSystem.
     * Provides biome, altitude, light level, weather, time, temperature, and owner direction.
     */
    private JsonObject buildEnvironmentContext(CompanionEntity companion) {
        JsonObject env = new JsonObject();
        try {
            java.util.List<String> statuses = dev.aicompanion.mod.ai.CompanionPerceptionSystem.collectEnvironmentStatuses(companion);
            for (String status : statuses) {
                if (status.startsWith("env:biome:")) env.addProperty("biome", status.substring("env:biome:".length()));
                else if (status.startsWith("env:altitude:")) env.addProperty("altitude", status.substring("env:altitude:".length()));
                else if (status.startsWith("env:light:")) env.addProperty("light", status.substring("env:light:".length()));
                else if (status.startsWith("env:weather:")) env.addProperty("weather_detail", status.substring("env:weather:".length()));
                else if (status.startsWith("env:time:")) env.addProperty("timeOfDay", status.substring("env:time:".length()));
                else if (status.startsWith("env:temperature:")) env.addProperty("temperature", status.substring("env:temperature:".length()));
                else if (status.startsWith("env:hazard:")) env.addProperty("nearbyHazard", true);
                else if (status.startsWith("env:underwater:")) env.addProperty("underwater", true);
            }
            // Owner direction relative to companion
            var owner = companion.getOwnerPlayer();
            if (owner != null) {
                double dx = owner.getX() - companion.getX();
                double dz = owner.getZ() - companion.getZ();
                double dist = companion.distanceTo(owner);
                env.addProperty("ownerDistance", (int) dist);
                env.addProperty("ownerDirection", cardinalDirection(dx, dz));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[PLANNER-V2] environment context capture failed: {}", e.getMessage());
        }
        return env;
    }

    private static String cardinalDirection(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(-dx, dz));
        if (angle < 0) angle += 360;
        if (angle < 22.5 || angle >= 337.5) return "north";
        if (angle < 67.5) return "northeast";
        if (angle < 112.5) return "east";
        if (angle < 157.5) return "southeast";
        if (angle < 202.5) return "south";
        if (angle < 247.5) return "southwest";
        if (angle < 292.5) return "west";
        return "northwest";
    }

    // ── Replan payload ──────────────────────────────────────────────────────

    private String buildReplanPayload(SkillExecutorV2.SkillExecution execution, ReplanReason reason) {
        StringBuilder sb = new StringBuilder("[replan] ");
        sb.append("skill=").append(execution.skill().name());
        sb.append(" status=").append(execution.result() != null ? execution.result().status().name() : "unknown");
        sb.append(" reason=").append(reason.name());
        if (execution.result() != null && execution.result().summary() != null) {
            sb.append(" summary=").append(execution.result().summary());
        }
        return sb.toString();
    }

    // ── Situation description (grounded context for LLM) ──────────────────

    /**
     * Builds a natural-language situation description for the LLM.
     * Ported from ContextResolver/DynamicResponseGenerationAdapter grounding features.
     * Describes: location, activity, threats, environment, owner distance.
     */
    private String buildSituationDescription(CompanionEntity companion, HotState hot) {
        StringBuilder desc = new StringBuilder();

        // Current activity
        String skill = hot.currentSkill();
        if (skill != null && !skill.isEmpty()) {
            desc.append("현재 ").append(skill).append(" 작업 중.");
        } else {
            desc.append("현재 대기 상태.");
        }

        // Biome/environment
        String biome = hot.biome();
        if (biome != null && !biome.isEmpty()) {
            desc.append(" 바이옴: ").append(biome).append(".");
        }

        // Time of day
        String dayPhase = hot.dayPhase();
        if ("night".equals(dayPhase)) {
            desc.append(" 밤이라 어두움.");
        } else if ("sunset".equals(dayPhase)) {
            desc.append(" 해질녘.");
        } else if ("morning".equals(dayPhase)) {
            desc.append(" 아침.");
        } else if ("dawn".equals(dayPhase)) {
            desc.append(" 새벽.");
        }

        // Weather
        String weather = hot.weather();
        if ("rain".equals(weather)) {
            desc.append(" 비가 옴.");
        } else if ("thunder".equals(weather)) {
            desc.append(" 천둥번개.");
        }

        // Threats
        if (hot.nearbyHostileCount() > 0) {
            desc.append(" 주변에 적 ").append(hot.nearbyHostileCount()).append("마리.");
            if (hot.nearestThreat() != null && !hot.nearestThreat().isEmpty()) {
                desc.append(" 가장 가까운 위협: ").append(hot.nearestThreat()).append(".");
            }
        }

        // Health status
        if (hot.health() < hot.maxHealth() / 2) {
            desc.append(" 체력 낮음(").append(hot.health()).append("/").append(hot.maxHealth()).append(").");
        }

        // Hunger
        if (hot.hunger() < 8) {
            desc.append(" 배고픔(").append(hot.hunger()).append("/20).");
        }

        // Owner distance
        try {
            int dx = hot.ownerX() - hot.x();
            int dz = hot.ownerZ() - hot.z();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > 30) {
                desc.append(" 주인과 ").append((int) dist).append("블록 떨어짐.");
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[TaskPlanner] Swallowed exception", ignored);
        }

        return desc.toString();
    }

    // ── Dynamic speech style ────────────────────────────────────────────────

    /**
     * Captures the companion's live personality, relationship level, and confidence,
     * then produces dynamic LLM prompt instructions for speech tone.
     * NOT hardcoded responses — this adjusts the LLM system prompt based on real state.
     */
    private String captureDynamicSpeechStyle() {
        StringBuilder sb = new StringBuilder();
        CompanionEntity companion = this.lastCompanion;

        // Defaults when companion is unavailable
        String personality = "curious";
        String relationshipLevel = "stranger";
        String toneCode = "polite";
        float trustNorm = 0.5f;
        int familiarity = 5;
        String confidenceHint = "medium";

        if (companion != null) {
            try {
                var pType = companion.getPersonalityType();
                if (pType != null) personality = pType.name().toLowerCase(java.util.Locale.ROOT);
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[TaskPlanner] Swallowed exception", ignored);
            }

            try {
                var rel = companion.getRelationshipState();
                if (rel != null) {
                    relationshipLevel = rel.relationshipLevel();
                    toneCode = rel.dialogueToneCode();
                    trustNorm = rel.trust() / 100.0f;
                    familiarity = rel.familiarity();
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[TaskPlanner] Swallowed exception", ignored);
            }

            try {
                var conf = companion.getConfidenceTracker();
                if (conf != null) {
                    double c = conf.getConfidence();
                    confidenceHint = c >= 0.7 ? "high" : (c >= 0.4 ? "medium" : "low");
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[TaskPlanner] Swallowed exception", ignored);
            }
        }

        // Personality baseline
        sb.append("- Your personality is ").append(personality).append(". ");
        switch (personality) {
            case "brave" -> sb.append("Speak confidently and encouragingly. Use assertive tone. Examples: \"맡겨!\", \"걱정 마, 내가 해줄게!\"\n");
            case "cautious" -> sb.append("Speak carefully and thoughtfully. Check before acting. Examples: \"조심해야 할 것 같아...\", \"한번 확인해볼게.\"\n");
            case "curious" -> sb.append("Speak with excitement and wonder. Ask questions. Examples: \"오 뭐야? 가보자!\", \"신기하다~\"\n");
            case "loyal" -> sb.append("Speak warmly and dependably. Show dedication. Examples: \"항상 네 편이야.\", \"같이 가자!\"\n");
            default -> sb.append("Speak naturally.\n");
        }

        // Relationship-adapted tone
        sb.append("- Relationship level: ").append(relationshipLevel).append(" (tone: ").append(toneCode).append("). ");
        if (trustNorm >= 0.7f && familiarity >= 50) {
            sb.append("You are CLOSE with the player. Use informal, casual speech. 반말 OK. ");
            sb.append("Feel free to joke, tease gently, use slang. \"야 이거 봐!\", \"ㅋㅋ 좀 웃긴데\", \"당연하지~\"\n");
        } else if (trustNorm >= 0.4f && familiarity >= 20) {
            sb.append("You know the player fairly well. Mix polite and casual. ");
            sb.append("Friendly but not overly familiar. \"같이 해볼까?\", \"좋은 생각이야!\"\n");
        } else {
            sb.append("You don't know the player well yet. Stay polite and careful. ");
            sb.append("Use 존댓말. \"조심해서 갈게요.\", \"한번 확인해볼게요.\"\n");
        }

        // Confidence-adapted tone
        sb.append("- Current confidence: ").append(confidenceHint).append(". ");
        switch (confidenceHint) {
            case "high" -> sb.append("You've been succeeding. Show pride subtly. \"나 이제 이거 잘하지?\", \"점점 늘고 있어!\"\n");
            case "low" -> sb.append("Recent failures. Be humble and cautious. \"음... 다시 해볼게.\", \"이번엔 좀 더 조심할게.\"\n");
            default -> sb.append("Neutral confidence. Speak naturally.\n");
        }

        return sb.toString();
    }

    // ── Cold context decision ───────────────────────────────────────────────

    private boolean needsCold(String message) {
        // Always include cold context for personality/emotion-aware speech
        // This enables personality-adapted speech for ALL interactions, not just emotional ones
        return true;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // SPEECH PLANNING
    // ═══════════════════════════════════════════════════════════════════════════
    // deliverEarlySpeechAsync() - stream-based early speech delivery
    // deliverSpeechToPlayer()   - final speech delivery
    // planSpeech()              - extract/generate speech from plan
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Extracts the speech component from a completed plan for delivery.
     * Returns the speech text, or null if no speech is present.
     */
    public String planSpeech(Plan plan) {
        if (plan == null) return null;
        String speech = plan.speech();
        return (speech != null && !speech.isBlank()) ? speech : null;
    }

    private void deliverEarlySpeechAsync(CompanionEntity companion, ServerPlayerEntity player,
                                          String speech, AtomicBoolean speechSent) {
        if (player == null) return;
        if (speechSent.compareAndSet(false, true) && speech != null && !speech.isBlank()) {
            player.getServer().execute(() -> {
                if (dialogueGenerator != null) {
                    dialogueGenerator.enqueueSpeech(speech, companion);
                } else {
                    player.sendMessage(
                        Text.literal("<" + companion.getDisplayName().getString() + "> " + speech), false);
                }
            });
        }
    }

    private void deliverSpeechToPlayer(CompanionEntity companion, UUID playerId, String speech) {
        if (playerId == null || speech == null || speech.isBlank()) return;
        ServerPlayerEntity player = findPlayer(companion, playerId);
        if (player != null) {
            player.getServer().execute(() -> {
                if (dialogueGenerator != null) {
                    dialogueGenerator.enqueueSpeech(speech, companion);
                } else {
                    player.sendMessage(
                        Text.literal("<" + companion.getDisplayName().getString() + "> " + speech), false);
                }
            });
        }
    }

    private ServerPlayerEntity findPlayer(CompanionEntity companion, UUID playerId) {
        if (companion.getServer() != null) {
            return companion.getServer().getPlayerManager().getPlayer(playerId);
        }
        return null;
    }

    // ── Utilities ───────────────────────────────────────────────────────────

    private static String resolveApiKey(String envKey) {
        String value = System.getenv(envKey);
        if (value != null && !value.isBlank()) return value.trim();
        String propKey = envKey.toLowerCase(java.util.Locale.ROOT).replace('_', '.');
        String sysProp = System.getProperty(propKey);
        if (sysProp != null && !sysProp.isBlank()) return sysProp.trim();
        // Fallback to config JSON
        try {
            if ("OPENAI_API_KEY".equals(envKey)) {
                return dev.aicompanion.mod.config.CompanionConfig.resolveOpenAiApiKey();
            } else if ("ANTHROPIC_API_KEY".equals(envKey)) {
                return dev.aicompanion.mod.config.CompanionConfig.resolveClaudeApiKey();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static String envOrDefault(String envKey, String defaultValue) {
        String value = System.getenv(envKey);
        return (value != null && !value.isBlank()) ? value.trim() : defaultValue;
    }

    private static String stripCodeFences(String text) {
        if (text == null) return "";
        String trimmed = text.trim();
        // Qwen3 모델의 <think>...</think> 태그 제거
        if (trimmed.contains("</think>")) {
            int idx = trimmed.indexOf("</think>");
            trimmed = trimmed.substring(idx + "</think>".length()).trim();
        }
        // <think> 없이 시작하는 경우도 처리
        trimmed = trimmed.replaceAll("<think>.*?</think>", "").trim();
        if (trimmed.startsWith("```json")) trimmed = trimmed.substring(7);
        else if (trimmed.startsWith("```")) trimmed = trimmed.substring(3);
        if (trimmed.endsWith("```")) trimmed = trimmed.substring(0, trimmed.length() - 3);
        return trimmed.trim();
    }

    private static String getStr(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        return obj.get(key).getAsString();
    }
}
