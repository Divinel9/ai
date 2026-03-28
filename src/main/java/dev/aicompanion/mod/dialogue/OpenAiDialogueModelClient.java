package dev.aicompanion.mod.dialogue;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.PlayerStateSnapshot;
import dev.aicompanion.mod.ai.RecoveryTargeting;
import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.Talkativeness;
import dev.aicompanion.mod.combat.CombatTargeting;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class OpenAiDialogueModelClient implements DialogueModelClient {
    private static final Gson GSON = new Gson();
    private static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";
    private static final String DEFAULT_MODEL = "gpt-4.1-nano";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final String RESPONSE_SCHEMA_NAME = "companion_dialogue_intent";
    private static final Pattern SQUARE_AREA_PATTERN = Pattern.compile("(\\d{1,2})\\s*[xX×]\\s*(\\d{1,2})");
    private static final String FALLBACK_PROMPT = """
        You are an in-world Minecraft companion.
        Survival is the default assumption unless runtime explicitly says otherwise.
        Never claim world actions succeeded unless the executor confirms them.
        Only plan with actions that map to the existing runtime executors.
        Return JSON only.
        """;
    private static final String LEGACY_JSON_GUIDANCE = """
        Return JSON: {intent,intent_family,subaction,target,slots,speech,goal,parameters,clarification_required,unsupported_reason,canonical_actions,confidence,brief_reason,plan,memory_citations}.
        memory_citations=[]. intent=wait for stop-following. intent=follow for follow commands. intent=status for status queries.
        Include slots.item_count for quantities, slots.container_type for chest/barrel, slots.equipment_slot for equip.
        No action requested: intent=conversation with Korean speech. Speech: 1-2 Korean sentences.
        """;
    private static final String SYSTEM_PROMPT = PromptAssetLoader.loadText("prompts/companion_system_prompt.txt", FALLBACK_PROMPT);
    private static final String OUTPUT_SCHEMA = PromptAssetLoader.loadText("prompts/output_schema.json", "{}");
    private static final JsonObject OUTPUT_SCHEMA_JSON = parseSchema(OUTPUT_SCHEMA);

    private final HttpClient httpClient;
    private final LlmResponseCache responseCache = new LlmResponseCache();

    private static final AtomicReference<Boolean> WARMUP_DONE = new AtomicReference<>(false);

    public OpenAiDialogueModelClient() {
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .version(HttpClient.Version.HTTP_2)
            .build();
        // Fire warmup request on first construction to eliminate cold-start latency
        if (WARMUP_DONE.compareAndSet(false, true)) {
            sendWarmupRequest();
        }
    }

    /**
     * Sends a minimal dummy request to OpenAI on mod startup to warm up the HTTP connection
     * and reduce cold-start latency on the first real player request.
     */
    private void sendWarmupRequest() {
        OpenAiRuntimeConfig config = OpenAiRuntimeConfig.load();
        if (config.apiKey().isEmpty()) {
            return;
        }
        String baseUrl = config.baseUrl().orElse(DEFAULT_BASE_URL);
        String apiKey = config.apiKey().orElseThrow();
        String model = config.model().orElse(DEFAULT_MODEL);

        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("temperature", 0.0D);
        payload.addProperty("max_completion_tokens", 1);
        JsonArray messages = new JsonArray();
        JsonObject msg = new JsonObject();
        msg.addProperty("role", "user");
        msg.addProperty("content", "ping");
        messages.add(msg);
        payload.add("messages", messages);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/chat/completions"))
            .timeout(Duration.ofSeconds(10))
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
            .build();

        this.httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenAccept(response -> AiCompanionMod.LOGGER.info("LLM warmup complete: status={}", response.statusCode()))
            .exceptionally(ex -> {
                AiCompanionMod.LOGGER.debug("LLM warmup failed (non-critical)", ex);
                return null;
            });
        AiCompanionMod.LOGGER.info("LLM warmup request sent to {}", baseUrl);
    }

    @Override
    public Optional<DialogueIntent> interpret(DialogueContext context) {
        Optional<PreparedDialogueRequest> prepared = prepare(context);
        if (prepared.isEmpty()) {
            return Optional.empty();
        }

        try {
            PreparedDialogueRequest raw = prepared.get();
            if (raw instanceof CachedPreparedRequest cachedRequest) {
                return Optional.of(cachedRequest.cachedIntent());
            }
            return execute((PreparedRequest) raw);
        } catch (IOException | InterruptedException | RuntimeException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
            diagnostics.recordFallback("openai-request-failed");
            AiCompanionMod.LOGGER.warn("fallback used: OpenAI request failed", exception);
            return Optional.empty();
        }
    }

    @Override
    public Optional<PreparedDialogueRequest> prepare(DialogueContext context) {
        OpenAiRuntimeConfig config = OpenAiRuntimeConfig.load();
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
        diagnostics.recordApiKeyVisibility(config.apiKey().isPresent(), config.apiKeySource());

        if (config.apiKey().isEmpty()) {
            diagnostics.recordFallback("openai-api-key-missing");
            AiCompanionMod.LOGGER.warn("OPENAI_API_KEY not set");
            return Optional.empty();
        }

        String emotionState = context.emotionState() == null ? "calm" : context.emotionState().name().toLowerCase(Locale.ROOT);

        Optional<DialogueIntent> cached = responseCache.get(context.message(), emotionState);
        if (cached.isPresent()) {
            AiCompanionMod.LOGGER.info("LLM cache hit for player={}", context.player().getName().getString());
            diagnostics.recordInterpreterUsed("openai-cache");
            return Optional.of(new CachedPreparedRequest(cached.get()));
        }

        AiCompanionMod.LOGGER.info("LLM config debug: baseUrl={}, apiKeySource={}, model={}", config.baseUrl(), config.apiKeySource(), config.model());
        String baseUrl = config.baseUrl().orElse(DEFAULT_BASE_URL);
        String apiKey = config.apiKey().orElseThrow();
        String model = config.model().orElse(DEFAULT_MODEL);

        String requestUrl = baseUrl + "/chat/completions";
        AiCompanionMod.LOGGER.info("LLM prepare: url={}, model={}, source={}", requestUrl, model, config.apiKeySource());
        HttpRequest legacyRequest = HttpRequest.newBuilder()
            .uri(URI.create(requestUrl))
            .timeout(REQUEST_TIMEOUT)
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(buildLegacyRequestBody(context, config)))
            .build();
        HttpRequest streamingRequest = HttpRequest.newBuilder()
            .uri(URI.create(requestUrl))
            .timeout(REQUEST_TIMEOUT)
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(buildStreamingLegacyRequestBody(context, config)))
            .build();
        return Optional.of(new PreparedRequest(
            legacyRequest, legacyRequest, streamingRequest,
            context.message(),
            context.player().getName().getString(),
            config.apiKeySource(),
            emotionState,
            buildTeachingContext(context.companion())
        ));
    }

    @Override
    public CompletableFuture<Optional<DialogueIntent>> interpretAsync(PreparedDialogueRequest raw, Executor executor) {
        // Handle cached results
        if (raw instanceof CachedPreparedRequest cachedRequest) {
            return CompletableFuture.completedFuture(Optional.of(cachedRequest.cachedIntent()));
        }

        PreparedRequest prepared = (PreparedRequest) raw;
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
        diagnostics.recordRequestStarted();
        AiCompanionMod.LOGGER.info("LLM request URL: {}", prepared.streamingRequest().uri());
        AiCompanionMod.LOGGER.info("LLM request started (streaming): player={}, source={}", prepared.playerName(), prepared.apiKeySource());

        // Primary path: streaming for fast first-token
        return this.httpClient.sendAsync(prepared.streamingRequest(), HttpResponse.BodyHandlers.ofInputStream())
            .thenApplyAsync(response -> {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    AiCompanionMod.LOGGER.warn("LLM streaming request failed: status={}, falling back to non-streaming", response.statusCode());
                    return Optional.<DialogueIntent>empty();
                }
                AtomicReference<String> earlySpeech = new AtomicReference<>("");
                Optional<String> streamedContent = SseStreamParser.parseOpenAiStream(
                    response.body(),
                    speech -> {
                        earlySpeech.set(speech);
                        AiCompanionMod.LOGGER.debug("LLM early speech extracted: {}",
                            speech.length() > 40 ? speech.substring(0, 40) + "..." : speech);
                    }
                );
                diagnostics.recordResponseReceived();
                if (streamedContent.isEmpty()) {
                    AiCompanionMod.LOGGER.warn("LLM streaming produced no content, falling back");
                    return Optional.<DialogueIntent>empty();
                }
                String wrapped = wrapContentAsLegacyResponse(streamedContent.get());
                AiCompanionMod.LOGGER.info("LLM streaming response complete: player={}, contentLength={}", prepared.playerName(), streamedContent.get().length());
                Optional<DialogueIntent> parsed = parseIntentFromResponseBody(prepared.originalMessage(), wrapped);
                parsed.ifPresent(intent -> {
                    responseCache.put(prepared.originalMessage(), prepared.emotionState(), intent);
                    diagnostics.recordParsedIntent(intent);
                    diagnostics.recordInterpreterUsed("openai-streaming");
                });
                return parsed;
            }, executor)
            .thenComposeAsync(streamResult -> {
                if (streamResult.isPresent()) {
                    return CompletableFuture.completedFuture(streamResult);
                }
                // Fallback: non-streaming
                AiCompanionMod.LOGGER.info("Falling back to non-streaming LLM request: player={}", prepared.playerName());
                diagnostics.recordRequestStarted();
                return this.httpClient.sendAsync(prepared.legacyRequest(), HttpResponse.BodyHandlers.ofString())
                    .thenApplyAsync(response -> {
                        diagnostics.recordResponseReceived();
                        String rawBody = response.body();
                        AiCompanionMod.LOGGER.info("LLM non-streaming response received: status={}, player={}, bodyLength={}",
                            response.statusCode(), prepared.playerName(), rawBody.length());
                        if (response.statusCode() < 200 || response.statusCode() >= 300) {
                            AiCompanionMod.LOGGER.warn("LLM non-streaming request failed: status={}, body={}", response.statusCode(), rawBody);
                            return Optional.<DialogueIntent>empty();
                        }
                        Optional<DialogueIntent> result = handleResponse(prepared, response, diagnostics);
                        result.ifPresent(intent -> {
                            responseCache.put(prepared.originalMessage(), prepared.emotionState(), intent);
                            diagnostics.recordInterpreterUsed("openai");
                        });
                        return result;
                    }, executor);
            }, executor)
            .exceptionally(exception -> {
                diagnostics.recordFallback("openai-request-failed");
                AiCompanionMod.LOGGER.warn("LLM request failed", exception);
                return Optional.empty();
            });
    }

    private String buildRequestBody(DialogueContext context, OpenAiRuntimeConfig config) {
        JsonObject payload = buildResponsesPayloadEnvelope(config.model().orElse(DEFAULT_MODEL));
        List<String> teachings = buildTeachingContext(context.companion());

        JsonArray input = new JsonArray();
        input.add(message("system", SYSTEM_PROMPT));
        input.add(message("system", "Return JSON that matches the provided schema exactly."));
        input.add(message("user", LlmClientFactory.injectTeachingContext(buildUserPrompt(context), teachings)));
        payload.add("input", input);

        return GSON.toJson(payload);
    }

    static JsonObject buildResponsesTextFormatForTest() {
        return buildResponsesTextFormat();
    }

    static JsonObject buildResponsesResponseFormatForTest() {
        JsonObject responseFormat = new JsonObject();
        responseFormat.addProperty("type", "json_schema");

        JsonObject jsonSchema = new JsonObject();
        jsonSchema.addProperty("name", RESPONSE_SCHEMA_NAME);
        jsonSchema.addProperty("strict", true);
        jsonSchema.add("schema", OUTPUT_SCHEMA_JSON.deepCopy());
        responseFormat.add("json_schema", jsonSchema);
        return responseFormat;
    }

    static JsonObject buildResponsesPayloadEnvelopeForTest() {
        return buildResponsesPayloadEnvelope(DEFAULT_MODEL);
    }

    static String legacyJsonGuidanceForTest() {
        return LEGACY_JSON_GUIDANCE;
    }

    static JsonArray availableActionsForTest() {
        return DialoguePromptPayloadSupport.buildAvailableActions();
    }

    private String buildOllamaRequestBody(DialogueContext context, String model) {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("temperature", 0.3D);
        payload.addProperty("max_tokens", 150);
        payload.addProperty("stream", false);

        JsonObject responseFormat = new JsonObject();
        responseFormat.addProperty("type", "json_object");
        payload.add("response_format", responseFormat);

        // ollama options로 토큰 제한
        JsonObject options = new JsonObject();
        options.addProperty("num_predict", 150);
        payload.add("options", options);

        JsonArray messages = new JsonArray();
        messages.add(message("system", SYSTEM_PROMPT + "\n\nReturn JSON ONLY. No explanation. Just the JSON object."));
        messages.add(message("user", context.message()));
        payload.add("messages", messages);

        // Qwen3.5 thinking mode 비활성화 - ollama 방식
        payload.addProperty("think", false);
        payload.addProperty("top_p", 0.8D);

        return GSON.toJson(payload);
    }

    private String buildLegacyRequestBody(DialogueContext context, OpenAiRuntimeConfig config) {
        JsonObject payload = new JsonObject();
        List<String> teachings = buildTeachingContext(context.companion());
        payload.addProperty("model", config.model().orElse(DEFAULT_MODEL));
        payload.addProperty("temperature", 0.2D);
        payload.addProperty("max_completion_tokens", 200);

        JsonObject responseFormat = new JsonObject();
        responseFormat.addProperty("type", "json_object");
        payload.add("response_format", responseFormat);

        JsonArray messages = new JsonArray();
        messages.add(message("system", SYSTEM_PROMPT));
        messages.add(message("system", LEGACY_JSON_GUIDANCE));
        messages.add(message("user", LlmClientFactory.injectTeachingContext(buildUserPrompt(context), teachings)));
        payload.add("messages", messages);

        return GSON.toJson(payload);
    }

    private String buildStreamingLegacyRequestBody(DialogueContext context, OpenAiRuntimeConfig config) {
        JsonObject payload = new JsonObject();
        List<String> teachings = buildTeachingContext(context.companion());
        payload.addProperty("model", config.model().orElse(DEFAULT_MODEL));
        payload.addProperty("temperature", 0.2D);
        payload.addProperty("max_completion_tokens", 200);
        payload.addProperty("stream", true);

        JsonObject responseFormat = new JsonObject();
        responseFormat.addProperty("type", "json_object");
        payload.add("response_format", responseFormat);

        JsonArray messages = new JsonArray();
        messages.add(message("system", SYSTEM_PROMPT));
        messages.add(message("system", LEGACY_JSON_GUIDANCE));
        messages.add(message("user", LlmClientFactory.injectTeachingContext(buildUserPrompt(context), teachings)));
        payload.add("messages", messages);

        return GSON.toJson(payload);
    }

    /**
     * Wraps raw streamed content into a legacy chat/completions response envelope
     * so the existing parseResponse/parseIntentFromResponseBody can process it.
     */
    private static String wrapContentAsLegacyResponse(String content) {
        JsonObject message = new JsonObject();
        message.addProperty("role", "assistant");
        message.addProperty("content", content);

        JsonObject choice = new JsonObject();
        choice.add("message", message);

        JsonArray choices = new JsonArray();
        choices.add(choice);

        JsonObject envelope = new JsonObject();
        envelope.add("choices", choices);
        return GSON.toJson(envelope);
    }

    private JsonObject message(String role, String content) {
        JsonObject message = new JsonObject();
        message.addProperty("role", role);
        message.addProperty("content", content);
        return message;
    }

    private String buildUserPrompt(DialogueContext context) {
        // Use the full prompt builder that includes routine, goals, and runtime context
        JsonObject root = DialoguePromptPayloadSupport.createPromptRoot(context);
        // Also include minimal game state for fast inference
        CompanionPerceptionSnapshot snapshot = context.companion().getPerceptionSnapshot();
        root.addProperty("directive", context.companion().getBehaviorSettings().getCurrentDirective().name());
        root.addProperty("hostiles", snapshot.nearbyHostileCount());
        root.addProperty("health", snapshot.companionHealth());
        root.addProperty("night", snapshot.isNight());
        root.addProperty("weather", snapshot.weather());
        // Last 3 dialogue history entries for continuity
        root.add("history", DialoguePromptPayloadSupport.buildDialogueHistory(context.companion()));
        return GSON.toJson(root);
    }

    JsonObject buildUserPromptJsonForTest(DialogueContext context) {
        return JsonParser.parseString(buildUserPrompt(context)).getAsJsonObject();
    }

    static JsonObject buildRuntimeContextForTest(List<String> contextCodes) {
        return DialogueRuntimeContextEncoder.buildRuntimeContext(contextCodes);
    }

    private JsonArray buildMemorySnapshot(CompanionEntity companion) {
        List<MemoryEvent> events = companion.getMemorySystem().snapshot().stream()
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(8)
            .toList();

        JsonArray array = new JsonArray();
        for (MemoryEvent event : events) {
            JsonObject json = new JsonObject();
            json.addProperty("type", event.type().name());
            json.addProperty("summary", event.summary());
            json.addProperty("importance", event.importance());
            json.addProperty("game_time", event.gameTime());
            json.addProperty("position", DialoguePromptPayloadSupport.formatBlockPos(event.position()));
            array.add(json);
        }
        companion.getMemorySystem().snapshotPointsOfInterest().stream()
            .sorted(Comparator.comparingLong(dev.aicompanion.mod.memory.PointOfInterestMemory::lastSeenGameTime).reversed())
            .limit(4)
            .forEach(poi -> {
                JsonObject json = new JsonObject();
                json.addProperty("type", "POINT_OF_INTEREST");
                json.addProperty("summary", poi.kind() + ":" + poi.label());
                json.addProperty("importance", Math.min(6, 2 + poi.sightings()));
                json.addProperty("game_time", poi.lastSeenGameTime());
                json.addProperty("position", DialoguePromptPayloadSupport.formatBlockPos(poi.position()));
                array.add(json);
            });
        companion.getMemorySystem().summarizeRecentExplorationObservations(2).forEach(summary -> {
            JsonObject json = new JsonObject();
            json.addProperty("type", "EXPLORATION_SUMMARY");
            json.addProperty("summary", summary);
            json.addProperty("importance", 2);
            json.addProperty("game_time", contextTimeFallback(companion));
            json.addProperty("position", DialoguePromptPayloadSupport.formatBlockPos(companion.getBlockPos()));
            array.add(json);
        });
        companion.getMemorySystem().summarizeRecentPlannerTelemetry(2).forEach(summary -> {
            JsonObject json = new JsonObject();
            json.addProperty("type", "PLANNER_TELEMETRY");
            json.addProperty("summary", summary);
            json.addProperty("importance", 2);
            json.addProperty("game_time", contextTimeFallback(companion));
            json.addProperty("position", DialoguePromptPayloadSupport.formatBlockPos(companion.getBlockPos()));
            array.add(json);
        });
        return array;
    }

    private List<String> buildTeachingContext(CompanionEntity companion) {
        if (companion == null) {
            return List.of();
        }
        MemorySystem memory = companion.getMemorySystem();
        if (memory == null) {
            return List.of();
        }
        return memory.findTeachings("").stream()
            .map(MemoryEvent::summary)
            .filter(summary -> summary != null && !summary.isBlank())
            .limit(5)
            .toList();
    }

    private JsonObject buildPerceptionSnapshot(CompanionPerceptionSnapshot snapshot) {
        JsonObject json = new JsonObject();
        JsonArray nearbyEntities = new JsonArray();
        for (String value : snapshot.nearbyEntities()) {
            nearbyEntities.add(value);
        }
        JsonArray nearbyInteractableBlocks = new JsonArray();
        for (String value : snapshot.nearbyInteractableBlocks()) {
            nearbyInteractableBlocks.add(value);
        }
        json.add("nearby_entities", nearbyEntities);
        json.add("nearby_interactable_blocks", nearbyInteractableBlocks);
        json.addProperty("nearby_hostile_count", snapshot.nearbyHostileCount());
        json.addProperty("nearby_passive_count", snapshot.nearbyPassiveCount());
        json.addProperty("nearby_villager_count", snapshot.nearbyVillagerCount());
        json.addProperty("nearby_dropped_item_count", snapshot.nearbyDroppedItemCount());
        json.addProperty("nearby_hazard_blocks", snapshot.nearbyHazardBlocks());
        json.addProperty("nearby_crop_blocks", snapshot.nearbyCropBlocks());
        json.addProperty("nearby_farmland_blocks", snapshot.nearbyFarmlandBlocks());
        json.addProperty("nearby_container_blocks", snapshot.nearbyContainerBlocks());
        json.addProperty("nearby_workstation_blocks", snapshot.nearbyWorkstationBlocks());
        json.addProperty("weather", snapshot.weather());
        json.addProperty("is_night", snapshot.isNight());
        json.addProperty("companion_health", snapshot.companionHealth());
        json.addProperty("owner_distance", snapshot.ownerDistance());
        json.addProperty("owner_visible", snapshot.ownerVisible());
        json.addProperty("anchor_pos", DialoguePromptPayloadSupport.formatBlockPos(snapshot.anchorPos()));
        JsonArray nearbyExploreTargets = new JsonArray();
        for (String value : List.of("village", "cave", "forest", "wood", "coal", "stone", "dirt", "sand")) {
            nearbyExploreTargets.add(value);
        }
        json.add("nearby_explore_targets", nearbyExploreTargets);
        snapshot.nearestCropPos().ifPresent(pos -> json.addProperty("nearest_crop_pos", DialoguePromptPayloadSupport.formatBlockPos(pos)));
        snapshot.nearestContainerPos().ifPresent(pos -> json.addProperty("nearest_container_pos", DialoguePromptPayloadSupport.formatBlockPos(pos)));
        snapshot.nearestWorkstationPos().ifPresent(pos -> json.addProperty("nearest_workstation_pos", DialoguePromptPayloadSupport.formatBlockPos(pos)));
        snapshot.nearestHazardPos().ifPresent(pos -> json.addProperty("nearest_hazard_pos", DialoguePromptPayloadSupport.formatBlockPos(pos)));
        snapshot.nearestPassiveAnimalPos().ifPresent(pos -> json.addProperty("nearest_passive_animal_pos", DialoguePromptPayloadSupport.formatBlockPos(pos)));
        snapshot.nearestDroppedItemPos().ifPresent(pos -> json.addProperty("nearest_dropped_item_pos", DialoguePromptPayloadSupport.formatBlockPos(pos)));
        snapshot.playerState().ifPresent(playerState -> json.add("player_state", buildPlayerState(playerState)));
        return json;
    }

    private JsonObject buildPlayerState(PlayerStateSnapshot playerState) {
        JsonObject json = new JsonObject();
        json.addProperty("block_pos", DialoguePromptPayloadSupport.formatBlockPos(playerState.blockPos()));
        json.addProperty("health", playerState.health());
        json.addProperty("food_level", playerState.foodLevel());
        json.addProperty("sneaking", playerState.sneaking());
        json.addProperty("sprinting", playerState.sprinting());
        return json;
    }

    private JsonObject buildBehaviorState(CompanionEntity companion) {
        return buildBehaviorStateForTest(companion.getBehaviorSettings(), companion.getMemorySystem());
    }

    static JsonObject buildBehaviorStateForTest(CompanionBehaviorSettings settings, dev.aicompanion.mod.memory.MemorySystem memorySystem) {
        JsonObject json = new JsonObject();
        json.addProperty("directive", settings.getCurrentDirective().name());
        json.addProperty("talkativeness", settings.getTalkativeness().name());
        json.addProperty("aggression", settings.getAggression().name());
        json.addProperty("autonomy", settings.getAutonomy().name());
        json.addProperty("dialogue_context_summary", settings.getLastDialogueContextSummary());
        json.addProperty("ask_before_building", settings.isAskBeforeBuilding());
        json.addProperty("learning_mode", settings.isLearningMode());
        json.addProperty("teach_mode", settings.isTeachMode());
        json.addProperty("requested_build", settings.getRequestedBuild());
        json.addProperty("requested_resource", settings.getRequestedResource());
        json.addProperty("requested_exploration_target", settings.getRequestedExplorationTarget());
        json.addProperty("last_autonomous_decision", settings.getLastAutonomousDecision());
        json.addProperty("last_autonomous_decision_score", settings.getLastAutonomousDecisionScore());
        json.addProperty("last_autonomous_decision_reason", settings.getLastAutonomousDecisionReason());
        json.addProperty("last_autonomous_decision_comparison", settings.getLastAutonomousDecisionComparison());
        json.addProperty("last_autonomous_candidate_summary", settings.getLastAutonomousCandidateSummary());
        json.addProperty("last_danger_score", settings.getLastDangerScore());
        json.addProperty("last_inventory_summary", settings.getLastInventorySummary());
        json.addProperty("last_work_cycle_summary", settings.getLastWorkCycleSummary());
        settings.getLatestVerifiedRuntimeResult().ifPresent(result -> {
            JsonObject latestRuntime = new JsonObject();
            latestRuntime.addProperty("task_id", result.taskId());
            latestRuntime.addProperty("action_id", result.actionId());
            latestRuntime.addProperty("action_family", result.actionFamily());
            latestRuntime.addProperty("action_label", result.actionLabel());
            latestRuntime.addProperty("success", result.success());
            latestRuntime.addProperty("outcome_kind", result.outcomeKind());
            latestRuntime.addProperty("recorded_at_tick", result.recordedAtTick());
            latestRuntime.addProperty("detail", result.detail());
            json.add("latest_verified_runtime_result", latestRuntime);
        });
        json.addProperty("autonomy_focus_summary", CompanionStatusFormatter.formatAutonomyFocus(settings, memorySystem));
        json.addProperty("planner_trend_summary", memorySystem.summarizePlannerTrend(5));
        json.addProperty("planner_stability_summary", memorySystem.summarizePlannerStability(5));
        json.addProperty("recent_failure_summary", memorySystem.summarizeRecentActionFailures(1).stream().findFirst().orElse(""));
        json.addProperty("exploration_trend_summary", memorySystem.summarizeExplorationTargetTrend(3));
        json.addProperty("gather_trend_summary", memorySystem.summarizeGatherResourceTrend(3));
        json.addProperty("farming_trend_summary", memorySystem.summarizeFarmingTargetTrend(3));
        JsonArray decisionHistory = new JsonArray();
        settings.getDecisionHistory().forEach(decisionHistory::add);
        json.add("decision_history", decisionHistory);
        return json;
    }

    private long contextTimeFallback(CompanionEntity companion) {
        return companion.getWorld().getTime();
    }

    private Optional<DialogueIntent> parseResponse(String originalMessage, String rawResponse) {
        return parseIntentFromResponseBody(originalMessage, rawResponse);
    }

    private Optional<DialogueIntent> execute(PreparedRequest prepared) throws IOException, InterruptedException {
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
        diagnostics.recordRequestStarted();
        AiCompanionMod.LOGGER.info("LLM request started: player={}, source={}", prepared.playerName(), prepared.apiKeySource());
        HttpResponse<String> response = this.httpClient.send(prepared.request(), HttpResponse.BodyHandlers.ofString());
        diagnostics.recordResponseReceived();
        AiCompanionMod.LOGGER.info("LLM response received: status={}, player={}", response.statusCode(), prepared.playerName());
        Optional<DialogueIntent> result = handleResponse(prepared, response, diagnostics);
        result.ifPresent(intent -> responseCache.put(prepared.originalMessage(), prepared.emotionState(), intent));
        return result;
    }

    private Optional<DialogueIntent> handleResponse(PreparedRequest prepared, HttpResponse<String> response, LlmRuntimeDiagnostics diagnostics) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            if (shouldRetryWithLegacyJsonMode(response.body())) {
                return retryWithLegacyJsonMode(prepared, diagnostics);
            }
            diagnostics.recordFallback("openai-status-" + response.statusCode());
            AiCompanionMod.LOGGER.warn("fallback used: OpenAI response status={} body={}", response.statusCode(), response.body());
            return Optional.empty();
        }

        Optional<DialogueIntent> parsed = parseResponse(prepared.originalMessage(), response.body());
        if (parsed.isEmpty()) {
            diagnostics.recordFallback("openai-response-parse-failed");
            AiCompanionMod.LOGGER.warn("fallback used: OpenAI response parsing failed");
            return Optional.empty();
        }
        diagnostics.recordParsedIntent(parsed.get());
        return parsed;
    }

    private Optional<DialogueIntent> retryWithLegacyJsonMode(PreparedRequest prepared, LlmRuntimeDiagnostics diagnostics) {
        try {
            AiCompanionMod.LOGGER.warn("Responses API structured output rejected by provider; retrying with chat/completions json_object fallback.");
            HttpResponse<String> retryResponse = this.httpClient.send(prepared.legacyRequest(), HttpResponse.BodyHandlers.ofString());
            AiCompanionMod.LOGGER.info("LLM legacy fallback response received: status={}, player={}", retryResponse.statusCode(), prepared.playerName());
            if (retryResponse.statusCode() < 200 || retryResponse.statusCode() >= 300) {
                diagnostics.recordFallback("openai-legacy-status-" + retryResponse.statusCode());
                AiCompanionMod.LOGGER.warn("fallback used: legacy OpenAI response status={} body={}", retryResponse.statusCode(), retryResponse.body());
                return Optional.empty();
            }

            Optional<DialogueIntent> parsed = parseResponse(prepared.originalMessage(), retryResponse.body());
            if (parsed.isEmpty()) {
                diagnostics.recordFallback("openai-legacy-parse-failed");
                AiCompanionMod.LOGGER.warn("fallback used: legacy OpenAI response parsing failed");
                return Optional.empty();
            }
            diagnostics.recordParsedIntent(parsed.get());
            diagnostics.recordInterpreterUsed("openai-legacy-json");
            return parsed;
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            diagnostics.recordFallback("openai-legacy-request-failed");
            AiCompanionMod.LOGGER.warn("fallback used: legacy OpenAI request failed", exception);
            return Optional.empty();
        }
    }

    static boolean shouldRetryWithLegacyJsonModeForTest(String body) {
        return shouldRetryWithLegacyJsonMode(body);
    }

    private static boolean shouldRetryWithLegacyJsonMode(String body) {
        if (body == null || body.isBlank()) {
            return false;
        }
        String lower = body.toLowerCase(Locale.ROOT);
        return lower.contains("invalid_json_schema")
            || lower.contains("unknown parameter: text.format")
            || lower.contains("unsupported parameter: text.format")
            || lower.contains("unknown parameter: response_format")
            || lower.contains("unsupported parameter: response_format")
            || (lower.contains("/responses") && lower.contains("json_schema"))
            || (lower.contains("response_format") && lower.contains("json_schema"));
    }

    private static JsonObject buildResponsesTextFormat() {
        JsonObject format = new JsonObject();
        format.addProperty("type", "json_schema");
        format.addProperty("name", RESPONSE_SCHEMA_NAME);
        format.addProperty("strict", true);
        format.add("schema", OUTPUT_SCHEMA_JSON.deepCopy());
        return format;
    }

    private static JsonObject buildResponsesPayloadEnvelope(String model) {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("temperature", 0.2D);
        payload.addProperty("max_output_tokens", 320);
        payload.addProperty("store", false);

        JsonObject text = new JsonObject();
        text.add("format", buildResponsesTextFormat());
        payload.add("text", text);
        return payload;
    }

    static Optional<DialogueIntent> parseIntentFromResponseBody(String originalMessage, String rawResponse) {
        try {
            JsonObject envelope = JsonParser.parseString(rawResponse).getAsJsonObject();
            Optional<String> content = extractResponseText(envelope);
            if (content.isEmpty()) {
                AiCompanionMod.LOGGER.warn("LLM response: no content text extracted from envelope");
                return Optional.empty();
            }
            JsonObject result = JsonParser.parseString(sanitizeJsonPayload(content.get())).getAsJsonObject();
            String extractedIntent = getString(result, "intent").orElse("(none)");
            String extractedSpeech = getString(result, "speech").orElse("(none)");
            String extractedPlan = result.has("plan") ? result.getAsJsonArray("plan").toString() : "[]";
            String extractedActions = result.has("canonical_actions") ? result.get("canonical_actions").toString() : "[]";
            AiCompanionMod.LOGGER.info("LLM parsed: intent={}, speech={}, canonical_actions={}, plan={}",
                extractedIntent, extractedSpeech, extractedActions, extractedPlan);
            return Optional.of(toIntent(originalMessage, result));
        } catch (RuntimeException exception) {
            AiCompanionMod.LOGGER.warn("OpenAI JSON parsing failed.", exception);
            return Optional.empty();
        }
    }

    private static JsonObject parseSchema(String rawSchema) {
        try {
            return JsonParser.parseString(rawSchema).getAsJsonObject();
        } catch (RuntimeException exception) {
            AiCompanionMod.LOGGER.warn("Structured output schema parsing failed. Falling back to an empty schema.", exception);
            return new JsonObject();
        }
    }

    private static Optional<String> extractResponseText(JsonObject envelope) {
        Optional<String> responsesContent = extractResponsesContent(envelope);
        if (responsesContent.isPresent()) {
            return responsesContent;
        }

        JsonArray choices = envelope.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) {
            return Optional.empty();
        }
        JsonObject firstChoice = choices.get(0).getAsJsonObject();
        return extractMessageContent(firstChoice.getAsJsonObject("message"));
    }

    private static Optional<String> extractResponsesContent(JsonObject envelope) {
        JsonArray output = envelope.getAsJsonArray("output");
        if (output == null || output.isEmpty()) {
            return Optional.empty();
        }

        StringBuilder builder = new StringBuilder();
        for (JsonElement item : output) {
            if (!item.isJsonObject()) {
                continue;
            }
            JsonObject outputItem = item.getAsJsonObject();
            if (!"message".equals(getString(outputItem, "type").orElse(""))) {
                continue;
            }

            JsonArray content = outputItem.getAsJsonArray("content");
            if (content == null) {
                continue;
            }
            for (JsonElement contentItem : content) {
                if (!contentItem.isJsonObject()) {
                    continue;
                }
                JsonObject contentObject = contentItem.getAsJsonObject();
                String contentType = getString(contentObject, "type").orElse("");
                if (("output_text".equals(contentType) || "text".equals(contentType))
                    && contentObject.has("text")
                    && !contentObject.get("text").isJsonNull()) {
                    builder.append(contentObject.get("text").getAsString());
                }
            }
        }
        return builder.isEmpty() ? Optional.empty() : Optional.of(builder.toString());
    }

    private static Optional<String> extractTargetFromPlan(JsonObject result) {
        if (!result.has("plan") || !result.get("plan").isJsonArray()) return Optional.empty();
        JsonArray plan = result.getAsJsonArray("plan");
        if (plan.isEmpty()) return Optional.empty();
        JsonObject firstStep = plan.get(0).getAsJsonObject();
        if (firstStep.has("params") && firstStep.get("params").isJsonObject()) {
            JsonObject params = firstStep.getAsJsonObject("params");
            if (params.has("target") && params.get("target").isJsonPrimitive()) {
                String t = params.get("target").getAsString().trim();
                if (!t.isBlank() && !"-".equals(t)) return Optional.of(t);
            }
        }
        return Optional.empty();
    }

    private static Optional<String> extractMessageContent(JsonObject message) {
        if (message == null) {
            return Optional.empty();
        }

        // Qwen3.5 thinking mode: content가 비어있으면 reasoning에서 JSON 추출 시도
        JsonElement content = message.has("content") ? message.get("content") : null;
        if (content != null && content.isJsonPrimitive() && !content.getAsString().isBlank()) {
            return Optional.of(content.getAsString());
        }
        // content가 비어있으면 reasoning 필드에서 JSON 찾기
        if (message.has("reasoning")) {
            String reasoning = message.get("reasoning").getAsString();
            // reasoning 안에서 JSON 객체 추출
            int jsonStart = reasoning.lastIndexOf("{");
            int jsonEnd = reasoning.lastIndexOf("}");
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                String candidate = reasoning.substring(jsonStart, jsonEnd + 1);
                try {
                    com.google.gson.JsonParser.parseString(candidate);
                    return Optional.of(candidate);
                } catch (Exception ignored) {
                    AiCompanionMod.LOGGER.debug("[OpenAiDialogueModelClient] Swallowed exception", ignored);
                }
            }
        }
        if (content == null || content.isJsonNull()) {
            return Optional.empty();
        }
        if (content.isJsonPrimitive()) {
            return Optional.of(content.getAsString());
        }
        if (!content.isJsonArray()) {
            return Optional.empty();
        }

        StringBuilder builder = new StringBuilder();
        for (JsonElement part : content.getAsJsonArray()) {
            if (!part.isJsonObject()) {
                continue;
            }
            JsonObject partObject = part.getAsJsonObject();
            if (partObject.has("text") && !partObject.get("text").isJsonNull()) {
                builder.append(partObject.get("text").getAsString());
            }
        }
        return builder.isEmpty() ? Optional.empty() : Optional.of(builder.toString());
    }

    static String sanitizeJsonPayload(String content) {
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline >= 0 && lastFence > firstNewline) {
                trimmed = trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private static DialogueIntent toIntent(String originalMessage, JsonObject result) {
        String intentName = getString(result, "intent")
            .orElse("conversation")
            .trim()
            .toLowerCase(Locale.ROOT);
        String normalizedIntent = normalizeIntentName(intentName);
        String target = getString(result, "target")
            .or(() -> getString(result, "structure"))
            .or(() -> getString(result, "resource"))
            .or(() -> getString(result, "location"))
            .or(() -> extractTargetFromPlan(result))
            .orElse("")
            .trim();
        String terrain = getString(result, "terrain")
            .or(() -> getString(result, "terrain_task"))
            .or(() -> getString(result, "location"))
            .orElse(target)
            .trim();
        Optional<String> reply = getString(result, "speech")
            .or(() -> getString(result, "reply"))
            .map(String::trim)
            .filter(value -> !value.isBlank());
        JsonObject parameters = result.has("parameters") && result.get("parameters").isJsonObject()
            ? result.getAsJsonObject("parameters")
            : new JsonObject();
        double confidence = readDouble(result, "confidence").orElse(0.75D);
        String rationale = getString(result, "brief_reason")
            .or(() -> getString(result, "goal"))
            .orElse("structured-dialogue");
        List<DialoguePlanStep> plan = readPlan(result, normalizedIntent, target, parameters);
        List<String> memoryCitations = readStringArray(result, "memory_citations");
        List<ActionClusterBinding> actionClusterBindings = readActionClusterBindings(result);
        String family = getString(result, "intent_family").orElse("");
        String subaction = getString(result, "subaction").orElse("");
        JsonObject slots = result.has("slots") && result.get("slots").isJsonObject()
            ? result.getAsJsonObject("slots")
            : new JsonObject();
        boolean clarificationRequired = readBoolean(result, "clarification_required").orElse(false);
        String unsupportedReason = getString(result, "unsupported_reason").orElse("");
        List<String> canonicalActions = readCanonicalActions(result, plan);
        JsonObject subactionHints = new JsonObject();
        parameters.entrySet().forEach(entry -> subactionHints.add(entry.getKey(), entry.getValue()));
        slots.entrySet().forEach(entry -> subactionHints.add(entry.getKey(), entry.getValue()));
        getString(result, "goal").ifPresent(value -> subactionHints.addProperty("goal", value));
        getString(result, "speech").ifPresent(value -> subactionHints.addProperty("speech", value));
        getString(result, "brief_reason").ifPresent(value -> subactionHints.addProperty("brief_reason", value));
        getString(result, "target").ifPresent(value -> subactionHints.addProperty("target", value));
        if (!unsupportedReason.isBlank()) {
            if (family.isBlank()) {
                family = inferUnsupportedIntentFamily(originalMessage, unsupportedReason, subactionHints).orElse("");
            }
            if (subaction.isBlank()) {
                subaction = inferUnsupportedSubaction(originalMessage, unsupportedReason, subactionHints).orElse("");
            }
        }
        if (family.isBlank()) {
            family = inferIntentFamily(normalizedIntent, canonicalActions, plan);
        }
        if (subaction.isBlank()) {
            subaction = inferSubaction(normalizedIntent, canonicalActions, plan, subactionHints);
        }
        slots = enrichCombatSlots(originalMessage, family, subaction, canonicalActions, plan, slots);
        slots = enrichRecoverySlots(originalMessage, family, subaction, canonicalActions, plan, slots);
        slots = enrichDigSlots(originalMessage, family, subaction, canonicalActions, plan, slots);
        canonicalActions = synthesizeCanonicalActions(family, subaction, canonicalActions, plan);
        plan = synthesizePlanIfNeeded(normalizedIntent, family, subaction, target, parameters, canonicalActions, plan);

        DialogueIntent intent = switch (normalizedIntent) {
            case "follow" -> new DialogueIntent(DialogueIntentType.FOLLOW, originalMessage, Optional.of(resolveFollowDirective(subaction, canonicalActions, plan)), Optional.empty(), Optional.of(readAutonomy(parameters).orElse(AutonomyLevel.CLOSE_SUPPORT)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), readBoolean(parameters, "learning_mode").orElse(false), reply, confidence, rationale, plan);
            case "wait" -> new DialogueIntent(DialogueIntentType.WAIT, originalMessage, Optional.of(CompanionDirective.WAIT), Optional.empty(), Optional.of(readAutonomy(parameters).orElse(AutonomyLevel.CLOSE_SUPPORT)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale, plan);
            case "observe" -> new DialogueIntent(DialogueIntentType.OBSERVE_LEARN, originalMessage, Optional.of(CompanionDirective.OBSERVE_WORLD), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(readBoolean(parameters, "teach_mode").orElse(false)), Optional.empty(), Optional.empty(), Optional.empty(), readBoolean(parameters, "learning_mode").orElse(true), reply, confidence, rationale, plan);
            case "combat" -> new DialogueIntent(DialogueIntentType.COMBAT, originalMessage, Optional.of(CompanionDirective.COMBAT_SUPPORT), Optional.empty(), readAutonomy(parameters), Optional.of(readAggression(parameters).orElse(AggressionLevel.BALANCED)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale, plan);
            case "gather" -> new DialogueIntent(DialogueIntentType.GATHER, originalMessage, Optional.of(CompanionDirective.GATHER_RESOURCE), Optional.empty(), readAutonomy(parameters), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(target).filter(value -> !value.isBlank()), Optional.empty(), Optional.empty(), false, reply, confidence, rationale, plan);
            case "build" -> new DialogueIntent(DialogueIntentType.BUILD, originalMessage, Optional.of(CompanionDirective.BUILD_STRUCTURE), Optional.empty(), readAutonomy(parameters), Optional.empty(), readBoolean(parameters, "ask_before_building"), Optional.empty(), Optional.empty(), Optional.of(target).filter(value -> !value.isBlank()), Optional.empty(), false, reply, confidence, rationale, plan);
            case "dig" -> new DialogueIntent(DialogueIntentType.DIG, originalMessage, Optional.of(CompanionDirective.DIG_TERRAIN), Optional.empty(), readAutonomy(parameters), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(terrain).filter(value -> !value.isBlank()), false, reply, confidence, rationale, plan);
            case "talk" -> new DialogueIntent(DialogueIntentType.TALK, originalMessage, Optional.empty(), readTalkativeness(parameters), readAutonomy(parameters), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale, plan);
            case "status" -> new DialogueIntent(DialogueIntentType.STATUS, originalMessage, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale, plan);
            case "inventory" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale, plan);
            case "recover" -> DialogueIntent.freeform(originalMessage, confidence, rationale).withGeneratedReply(reply.orElse(null)).withPlan(plan);
            default -> DialogueIntent.freeform(originalMessage, confidence, rationale).withGeneratedReply(reply.orElse(null)).withPlan(plan);
        };

        DialogueIntent promoted = promoteFreeformPlanIntent(intent, originalMessage, target, terrain, parameters, reply, confidence, rationale, plan)
            .withMemoryCitations(memoryCitations)
            .withActionClusterBindings(actionClusterBindings);
        return promoted.withOmniMetadata(family, subaction, slots, clarificationRequired, unsupportedReason, canonicalActions);
    }

    private static DialogueIntent promoteFreeformPlanIntent(
        DialogueIntent intent,
        String originalMessage,
        String target,
        String terrain,
        JsonObject parameters,
        Optional<String> reply,
        double confidence,
        String rationale,
        List<DialoguePlanStep> plan
    ) {
        if (intent.type() != DialogueIntentType.FREEFORM_CONVERSATION) {
            return intent;
        }

        Optional<DialoguePlanStep> actionableStep = selectPrimaryPlanStep(plan);
        if (actionableStep.isEmpty()) {
            return intent;
        }

        JsonObject mergedParams = new JsonObject();
        parameters.entrySet().forEach(entry -> mergedParams.add(entry.getKey(), entry.getValue()));
        actionableStep.get().params().entrySet().forEach(entry -> mergedParams.add(entry.getKey(), entry.getValue()));
        String plannedTarget = getString(mergedParams, "target").orElse(target).trim();
        String plannedTerrain = getString(mergedParams, "terrain").or(() -> getString(mergedParams, "target")).orElse(terrain).trim();

        return switch (actionableStep.get().action()) {
            case "FOLLOW_PLAYER" -> new DialogueIntent(DialogueIntentType.FOLLOW, originalMessage, Optional.of(CompanionDirective.FOLLOW_PLAYER), Optional.empty(), Optional.of(readAutonomy(mergedParams).orElse(AutonomyLevel.CLOSE_SUPPORT)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), readBoolean(mergedParams, "learning_mode").orElse(false), reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("follow_positioning", followSubactionForParams(mergedParams), mergedParams, false, null, List.of("FOLLOW_PLAYER"));
            case "GUARD_AREA" -> new DialogueIntent(DialogueIntentType.FOLLOW, originalMessage, Optional.of(CompanionDirective.GUARD_AREA), Optional.empty(), Optional.of(readAutonomy(mergedParams).orElse(AutonomyLevel.BALANCED)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("follow_positioning", "guard_area", mergedParams, false, null, List.of("GUARD_AREA"));
            case "PATROL_AREA" -> new DialogueIntent(DialogueIntentType.FOLLOW, originalMessage, Optional.of(CompanionDirective.PATROL_AREA), Optional.empty(), Optional.of(readAutonomy(mergedParams).orElse(AutonomyLevel.BALANCED)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("follow_positioning", "patrol_area", mergedParams, false, null, List.of("PATROL_AREA"));
            case "LEAD_WAY" -> new DialogueIntent(DialogueIntentType.FOLLOW, originalMessage, Optional.of(CompanionDirective.EXPLORE_AREA), Optional.empty(), Optional.of(readAutonomy(mergedParams).orElse(AutonomyLevel.BALANCED)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("follow_positioning", "lead_way", mergedParams, false, null, List.of("LEAD_WAY"));
            case "WAIT" -> new DialogueIntent(DialogueIntentType.WAIT, originalMessage, Optional.of(CompanionDirective.WAIT), Optional.empty(), Optional.of(readAutonomy(mergedParams).orElse(AutonomyLevel.CLOSE_SUPPORT)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan);
            case "OBSERVE_WORLD" -> new DialogueIntent(DialogueIntentType.OBSERVE_LEARN, originalMessage, Optional.of(CompanionDirective.OBSERVE_WORLD), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(readBoolean(mergedParams, "teach_mode").orElse(false)), Optional.empty(), Optional.empty(), Optional.empty(), readBoolean(mergedParams, "learning_mode").orElse(true), reply, confidence, rationale + "|promoted-from-plan", plan);
            case "RECOVER_TO_SAFETY" -> DialogueIntent.freeform(originalMessage, confidence, rationale + "|promoted-from-plan")
                .withGeneratedReply(reply.orElse(null))
                .withPlan(plan)
                .withOmniMetadata("fluids_fire_hazards", "recover_to_safety", mergedParams, false, null, List.of("RECOVER_TO_SAFETY"));
            case "COMBAT_SUPPORT" -> new DialogueIntent(DialogueIntentType.COMBAT, originalMessage, Optional.of(CompanionDirective.COMBAT_SUPPORT), Optional.empty(), readAutonomy(mergedParams), Optional.of(readAggression(mergedParams).orElse(AggressionLevel.BALANCED)), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan);
            case "GATHER_RESOURCE" -> new DialogueIntent(DialogueIntentType.GATHER, originalMessage, Optional.of(CompanionDirective.GATHER_RESOURCE), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(plannedTarget).filter(value -> !value.isBlank()), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan);
            case "DELIVER_ITEMS_TO_PLAYER" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("inventory_storage", "give_item_to_player", mergedParams, false, null, List.of("DELIVER_ITEMS_TO_PLAYER"));
            case "TAKE_ITEMS_FROM_PLAYER" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("inventory_storage", "take_item_from_player", mergedParams, false, null, List.of("TAKE_ITEMS_FROM_PLAYER"));
            case "STORE_ITEMS_IN_CONTAINER" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("inventory_storage", "store_items", mergedParams, false, null, List.of("STORE_ITEMS_IN_CONTAINER"));
            case "RETRIEVE_ITEMS_FROM_CONTAINER" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("inventory_storage", "retrieve_items", mergedParams, false, null, List.of("RETRIEVE_ITEMS_FROM_CONTAINER"));
            case "EQUIP_ITEM" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("inventory_storage", "equip_item", mergedParams, false, null, List.of("EQUIP_ITEM"));
            case "DROP_ITEMS" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("inventory_storage", "drop_items", mergedParams, false, null, List.of("DROP_ITEMS"));
            case "SORT_INVENTORY" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("inventory_storage", "sort_inventory", mergedParams, false, null, List.of("SORT_INVENTORY"));
            case "PREPARE_FARMLAND" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("farming_crops", "prepare_farmland", mergedParams, false, null, List.of("PREPARE_FARMLAND"));
            case "PLANT_CROPS" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("farming_crops", "plant_crops", mergedParams, false, null, List.of("PLANT_CROPS"));
            case "HARVEST_RIPE_CROPS" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("farming_crops", "harvest_ripe", mergedParams, false, null, List.of("HARVEST_RIPE_CROPS"));
            case "FEED_ANIMALS" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("animals_husbandry", "feed_animals", mergedParams, false, null, List.of("FEED_ANIMALS"));
            case "BREED_ANIMALS" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("animals_husbandry", "breed_animals", mergedParams, false, null, List.of("BREED_ANIMALS"));
            case "SHEAR_SHEEP" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("animals_husbandry", "shear_sheep", mergedParams, false, null, List.of("SHEAR_SHEEP"));
            case "MILK_COW" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("animals_husbandry", "milk_cow", mergedParams, false, null, List.of("MILK_COW"));
            case "OPEN_VILLAGER_TRADE" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("villagers_trade", "open_trade", mergedParams, false, null, List.of("OPEN_VILLAGER_TRADE"));
            case "TOGGLE_BLOCK" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("redstone_utility", "toggle_block", mergedParams, false, null, List.of("TOGGLE_BLOCK"));
            case "RING_BELL" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("redstone_utility", "ring_bell", mergedParams, false, null, List.of("RING_BELL"));
            case "PLAY_JUKEBOX" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("redstone_utility", "jukebox", mergedParams, false, null, List.of("PLAY_JUKEBOX"));
            case "CRAFT_RECIPE" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("crafting_processing", "craft_recipe", mergedParams, false, null, List.of("CRAFT_RECIPE"));
            case "SMELT_ITEMS" -> new DialogueIntent(DialogueIntentType.FREEFORM_CONVERSATION, originalMessage, Optional.empty(), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan)
                .withOmniMetadata("crafting_processing", "smelt_or_cook", mergedParams, false, null, List.of("SMELT_ITEMS"));
            case "BUILD_STRUCTURE" -> new DialogueIntent(DialogueIntentType.BUILD, originalMessage, Optional.of(CompanionDirective.BUILD_STRUCTURE), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), readBoolean(mergedParams, "ask_before_building"), Optional.empty(), Optional.empty(), Optional.of(plannedTarget).filter(value -> !value.isBlank()), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan);
            case "DIG_TERRAIN" -> new DialogueIntent(DialogueIntentType.DIG, originalMessage, Optional.of(CompanionDirective.DIG_TERRAIN), Optional.empty(), readAutonomy(mergedParams), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(plannedTerrain).filter(value -> !value.isBlank()), false, reply, confidence, rationale + "|promoted-from-plan", plan);
            case "REPORT_STATUS" -> new DialogueIntent(DialogueIntentType.STATUS, originalMessage, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan);
            case "REPORT_INVENTORY" -> new DialogueIntent(DialogueIntentType.INVENTORY, originalMessage, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false, reply, confidence, rationale + "|promoted-from-plan", plan);
            default -> intent;
        };
    }

    private static JsonObject enrichCombatSlots(
        String originalMessage,
        String family,
        String subaction,
        List<String> canonicalActions,
        List<DialoguePlanStep> plan,
        JsonObject slots
    ) {
        JsonObject enriched = slots == null ? new JsonObject() : slots.deepCopy();
        boolean combatPath = "protection_combat".equals(family)
            || "attack_entity".equals(subaction)
            || canonicalActions.contains("COMBAT_SUPPORT")
            || plan.stream().anyMatch(step -> "COMBAT_SUPPORT".equals(step.action()));
        if (!combatPath || enriched.has("entity_target")) {
            return enriched;
        }
        String lower = originalMessage == null ? "" : originalMessage.toLowerCase(Locale.ROOT);
        String target = CombatTargeting.inferRequestedTargetFromText(lower);
        if (!target.isBlank()) {
            enriched.addProperty("entity_target", target);
            enriched.addProperty("entity_filter", target);
        }
        if (CombatTargeting.isNearbyOnlyRequest(lower) && !enriched.has("nearby_only")) {
            enriched.addProperty("target_scope", "nearby");
            enriched.addProperty("nearby_only", true);
        }
        return enriched;
    }

    private static JsonObject enrichRecoverySlots(
        String originalMessage,
        String family,
        String subaction,
        List<String> canonicalActions,
        List<DialoguePlanStep> plan,
        JsonObject slots
    ) {
        JsonObject enriched = slots == null ? new JsonObject() : slots.deepCopy();
        boolean recoveryPath = "fluids_fire_hazards".equals(family)
            || "recover_to_safety".equals(subaction)
            || canonicalActions.contains("RECOVER_TO_SAFETY")
            || plan.stream().anyMatch(step -> "RECOVER_TO_SAFETY".equals(step.action()));
        if (!recoveryPath || enriched.has("recovery_mode")) {
            return enriched;
        }
        enriched.addProperty("recovery_mode", RecoveryTargeting.inferRequestedModeFromText(originalMessage));
        return enriched;
    }

    private static JsonObject enrichDigSlots(
        String originalMessage,
        String family,
        String subaction,
        List<String> canonicalActions,
        List<DialoguePlanStep> plan,
        JsonObject slots
    ) {
        JsonObject enriched = slots == null ? new JsonObject() : slots.deepCopy();
        boolean digPath = "mining_digging".equals(family)
            || "flatten_area".equals(subaction)
            || canonicalActions.contains("DIG_TERRAIN")
            || plan.stream().anyMatch(step -> "DIG_TERRAIN".equals(step.action()));
        if (!digPath || enriched.has("item_count")) {
            return enriched;
        }
        inferSquareAreaCount(originalMessage).ifPresent(count -> enriched.addProperty("item_count", count));
        return enriched;
    }

    private static Optional<Integer> inferSquareAreaCount(String originalMessage) {
        if (originalMessage == null || originalMessage.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = SQUARE_AREA_PATTERN.matcher(originalMessage);
        while (matcher.find()) {
            int width = Integer.parseInt(matcher.group(1));
            int depth = Integer.parseInt(matcher.group(2));
            if (width == depth && width >= 3 && width <= 15 && width % 2 == 1) {
                return Optional.of(width * depth);
            }
        }
        return Optional.empty();
    }

    private static List<String> synthesizeCanonicalActions(
        String family,
        String subaction,
        List<String> canonicalActions,
        List<DialoguePlanStep> plan
    ) {
        boolean alreadyActionable = canonicalActions.stream().anyMatch(action -> !"CHAT".equals(action))
            || plan.stream().anyMatch(step -> !"CHAT".equals(step.action()));
        if (alreadyActionable) {
            return canonicalActions;
        }
        return inferredActionForFamily(family, subaction)
            .map(List::of)
            .orElse(canonicalActions);
    }

    private static List<DialoguePlanStep> synthesizePlanIfNeeded(
        String normalizedIntent,
        String family,
        String subaction,
        String target,
        JsonObject parameters,
        List<String> canonicalActions,
        List<DialoguePlanStep> plan
    ) {
        if (plan.stream().anyMatch(step -> !"CHAT".equals(step.action()))) {
            return plan;
        }
        Optional<String> inferredAction = inferredActionForFamily(family, subaction)
            .or(() -> canonicalActions.stream().filter(action -> !"CHAT".equals(action)).findFirst());
        if (inferredAction.isEmpty()) {
            return plan;
        }

        JsonObject params = new JsonObject();
        if (!target.isBlank()) {
            params.addProperty("target", target);
        }
        parameters.entrySet().forEach(entry -> params.add(entry.getKey(), entry.getValue()));
        return List.of(new DialoguePlanStep(
            1,
            inferredAction.get(),
            params,
            defaultSuccessConditionForAction(inferredAction.get(), normalizedIntent)
        ));
    }

    private static Optional<String> inferredActionForFamily(String family, String subaction) {
        if ("protection_combat".equals(family)
            || "attack_entity".equals(subaction)
            || "protect_player".equals(subaction)) {
            return Optional.of("COMBAT_SUPPORT");
        }
        if ("fluids_fire_hazards".equals(family)
            || "recover_to_safety".equals(subaction)
            || "retreat".equals(subaction)
            || "hide".equals(subaction)) {
            return Optional.of("RECOVER_TO_SAFETY");
        }
        if ("gathering_resources".equals(family)
            || "resource_collection".equals(family)
            || "gather_resource".equals(subaction)
            || "search_for_resource".equals(subaction)) {
            return Optional.of("GATHER_RESOURCE");
        }
        if ("building_placing".equals(family)
            || "construction_build".equals(family)
            || "build_structure".equals(subaction)) {
            return Optional.of("BUILD_STRUCTURE");
        }
        if ("inventory_storage".equals(family)) {
            return switch (subaction) {
                case "give_item_to_player" -> Optional.of("DELIVER_ITEMS_TO_PLAYER");
                case "take_item_from_player" -> Optional.of("TAKE_ITEMS_FROM_PLAYER");
                case "store_items" -> Optional.of("STORE_ITEMS_IN_CONTAINER");
                case "retrieve_items" -> Optional.of("RETRIEVE_ITEMS_FROM_CONTAINER");
                case "equip_item" -> Optional.of("EQUIP_ITEM");
                case "drop_items" -> Optional.of("DROP_ITEMS");
                case "sort_inventory" -> Optional.of("SORT_INVENTORY");
                default -> Optional.empty();
            };
        }
        if ("redstone_utility".equals(family)) {
            return switch (subaction) {
                case "toggle_block" -> Optional.of("TOGGLE_BLOCK");
                case "ring_bell" -> Optional.of("RING_BELL");
                case "jukebox" -> Optional.of("PLAY_JUKEBOX");
                default -> Optional.empty();
            };
        }
        if ("villagers_trade".equals(family) && "open_trade".equals(subaction)) {
            return Optional.of("OPEN_VILLAGER_TRADE");
        }
        if ("farming_crops".equals(family)) {
            return switch (subaction) {
                case "prepare_farmland" -> Optional.of("PREPARE_FARMLAND");
                case "plant_crops" -> Optional.of("PLANT_CROPS");
                case "harvest_ripe" -> Optional.of("HARVEST_RIPE_CROPS");
                default -> Optional.empty();
            };
        }
        if ("animals_husbandry".equals(family)) {
            return switch (subaction) {
                case "feed_animals" -> Optional.of("FEED_ANIMALS");
                case "breed_animals" -> Optional.of("BREED_ANIMALS");
                case "shear_sheep" -> Optional.of("SHEAR_SHEEP");
                case "milk_cow" -> Optional.of("MILK_COW");
                default -> Optional.empty();
            };
        }
        return Optional.empty();
    }

    private static String defaultSuccessConditionForAction(String action, String normalizedIntent) {
        return switch (action) {
            case "RECOVER_TO_SAFETY" -> "Survival controller routes to shelter, hazard-edge cover, or regroup spacing without claiming the retreat already succeeded.";
            case "COMBAT_SUPPORT" -> "Combat executor acquires a valid nearby hostile target or retreats safely.";
            case "GATHER_RESOURCE" -> "Gather executor finds and harvests a matching nearby resource target.";
            case "BUILD_STRUCTURE" -> "Build executor selects a safe nearby site and starts placing the structure.";
            case "DELIVER_ITEMS_TO_PLAYER" -> "The companion hands matching carried items to the player.";
            case "TAKE_ITEMS_FROM_PLAYER" -> "The companion receives matching items from the player.";
            case "STORE_ITEMS_IN_CONTAINER" -> "The companion stores matching carried items in a nearby container.";
            case "RETRIEVE_ITEMS_FROM_CONTAINER" -> "The companion retrieves matching items from a nearby container.";
            case "EQUIP_ITEM" -> "The companion equips a matching carried item if available.";
            case "DROP_ITEMS" -> "The companion drops matching carried items on the ground.";
            case "SORT_INVENTORY" -> "The companion sorts the carried inventory pool.";
            case "TOGGLE_BLOCK" -> "The companion toggles a matching nearby utility block.";
            case "RING_BELL" -> "The companion rings a nearby bell once.";
            case "PLAY_JUKEBOX" -> "The companion starts nearby jukebox playback with a carried disc.";
            case "OPEN_VILLAGER_TRADE" -> "The companion inspects a nearby villager or merchant for visible trade offers.";
            case "PREPARE_FARMLAND" -> "The companion tills nearby dirt or grass into farmland when a hoe is available.";
            case "PLANT_CROPS" -> "The companion plants supported crops on nearby farmland.";
            case "HARVEST_RIPE_CROPS" -> "The companion harvests nearby ripe crops and optionally replants.";
            case "FEED_ANIMALS" -> "The companion feeds nearby animals using matching carried food.";
            case "BREED_ANIMALS" -> "The companion feeds two nearby animals so they can breed.";
            case "SHEAR_SHEEP" -> "The companion shears a nearby sheep if shears are available.";
            case "MILK_COW" -> "The companion milks a nearby cow if a bucket is available.";
            default -> defaultPlan(normalizedIntent, "", new JsonObject()).getFirst().successCondition();
        };
    }

    private static Optional<DialoguePlanStep> selectPrimaryPlanStep(List<DialoguePlanStep> plan) {
        for (String preferredAction : List.of(
            "RECOVER_TO_SAFETY",
            "COMBAT_SUPPORT",
            "GATHER_RESOURCE",
            "DELIVER_ITEMS_TO_PLAYER",
            "TAKE_ITEMS_FROM_PLAYER",
            "STORE_ITEMS_IN_CONTAINER",
            "RETRIEVE_ITEMS_FROM_CONTAINER",
            "EQUIP_ITEM",
            "DROP_ITEMS",
            "SORT_INVENTORY",
            "PREPARE_FARMLAND",
            "PLANT_CROPS",
            "HARVEST_RIPE_CROPS",
            "FEED_ANIMALS",
            "BREED_ANIMALS",
            "SHEAR_SHEEP",
            "MILK_COW",
            "OPEN_VILLAGER_TRADE",
            "TOGGLE_BLOCK",
            "RING_BELL",
            "PLAY_JUKEBOX",
            "CRAFT_RECIPE",
            "SMELT_ITEMS",
            "BUILD_STRUCTURE",
            "DIG_TERRAIN",
            "GUARD_AREA",
            "PATROL_AREA",
            "LEAD_WAY",
            "WAIT",
            "OBSERVE_WORLD",
            "FOLLOW_PLAYER",
            "REPORT_STATUS",
            "REPORT_INVENTORY"
        )) {
            Optional<DialoguePlanStep> match = plan.stream()
                .filter(step -> preferredAction.equals(step.action()))
                .findFirst();
            if (match.isPresent()) {
                return match;
            }
        }

        return plan.stream()
            .filter(step -> !"CHAT".equals(step.action()))
            .findFirst();
    }

    private static List<DialoguePlanStep> readPlan(JsonObject result, String normalizedIntent, String target, JsonObject parameters) {
        if (result.has("plan") && result.get("plan").isJsonArray()) {
            JsonArray array = result.getAsJsonArray("plan");
            if (!array.isEmpty()) {
                java.util.ArrayList<DialoguePlanStep> steps = new java.util.ArrayList<>();
                for (JsonElement element : array) {
                    if (element.isJsonObject()) {
                        steps.add(toPlanStep(element.getAsJsonObject()));
                    }
                }
                if (!steps.isEmpty()) {
                    return List.copyOf(steps);
                }
            }
        }
        return defaultPlan(normalizedIntent, target, parameters);
    }

    private static DialoguePlanStep toPlanStep(JsonObject json) {
        int step = json.has("step") ? json.get("step").getAsInt() : 1;
        String action = getString(json, "action").orElse("CHAT").toUpperCase(Locale.ROOT);
        JsonObject params = json.has("params") && json.get("params").isJsonObject() ? json.getAsJsonObject("params") : new JsonObject();
        String successCondition = getString(json, "success_condition").orElse("The executor confirms the requested state change.");
        return new DialoguePlanStep(
            step,
            action,
            params,
            successCondition,
            readStringArray(json, "memory_citations"),
            readStringArray(json, "cluster_citations"),
            getString(json, "selected_cluster_citation").orElse(""),
            getString(json, "cluster_evidence_citation").orElse(""),
            getString(json, "cluster_evidence_motif_citation").orElse(""),
            getString(json, "cluster_role_history_citation").orElse(""),
            getString(json, "cluster_role_history_family_citation").orElse(""),
            getString(json, "cluster_role_history_family_group_citation").orElse(""),
            getString(json, "cluster_role_history_family_group_competition_citation").orElse(""),
            getString(json, "cluster_role_history_family_group_trend_citation").orElse(""),
            getString(json, "cluster_role_reasoning_summary_citation").orElse(""),
            getString(json, "cluster_role_reasoning_summary_family_citation").orElse(""),
            getString(json, "cluster_role_reasoning_summary_family_group_citation").orElse(""),
            getString(json, "cluster_role_reasoning_summary_family_trend_citation").orElse(""),
            readStringArray(json, "target_memory_citations"),
            readStringArray(json, "target_cluster_citations"),
            getString(json, "selected_target_cluster_citation").orElse(""),
            getString(json, "target_cluster_evidence_citation").orElse(""),
            getString(json, "target_cluster_evidence_motif_citation").orElse(""),
            getString(json, "target_cluster_role_history_citation").orElse(""),
            getString(json, "target_cluster_role_history_family_citation").orElse(""),
            getString(json, "target_cluster_role_history_family_group_citation").orElse(""),
            getString(json, "target_cluster_role_history_family_group_competition_citation").orElse(""),
            getString(json, "target_cluster_role_history_family_group_trend_citation").orElse(""),
            getString(json, "target_cluster_role_reasoning_summary_citation").orElse(""),
            getString(json, "target_cluster_role_reasoning_summary_family_citation").orElse(""),
            getString(json, "target_cluster_role_reasoning_summary_family_group_citation").orElse(""),
            getString(json, "target_cluster_role_reasoning_summary_family_trend_citation").orElse(""),
            readStringArray(json, "method_memory_citations"),
            readStringArray(json, "method_cluster_citations"),
            getString(json, "selected_method_cluster_citation").orElse(""),
            getString(json, "method_cluster_evidence_citation").orElse(""),
            getString(json, "method_cluster_evidence_motif_citation").orElse(""),
            getString(json, "method_cluster_role_history_citation").orElse(""),
            getString(json, "method_cluster_role_history_family_citation").orElse(""),
            getString(json, "method_cluster_role_history_family_group_citation").orElse(""),
            getString(json, "method_cluster_role_history_family_group_competition_citation").orElse(""),
            getString(json, "method_cluster_role_history_family_group_trend_citation").orElse(""),
            getString(json, "method_cluster_role_reasoning_summary_citation").orElse(""),
            getString(json, "method_cluster_role_reasoning_summary_family_citation").orElse(""),
            getString(json, "method_cluster_role_reasoning_summary_family_group_citation").orElse(""),
            getString(json, "method_cluster_role_reasoning_summary_family_trend_citation").orElse(""),
            readStringArray(json, "stop_condition_memory_citations"),
            readStringArray(json, "stop_condition_cluster_citations"),
            getString(json, "selected_stop_condition_cluster_citation").orElse(""),
            getString(json, "stop_condition_cluster_evidence_citation").orElse(""),
            getString(json, "stop_condition_cluster_evidence_motif_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_history_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_history_family_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_history_family_group_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_history_family_group_competition_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_history_family_group_trend_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_reasoning_summary_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_reasoning_summary_family_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_reasoning_summary_family_group_citation").orElse(""),
            getString(json, "stop_condition_cluster_role_reasoning_summary_family_trend_citation").orElse(""),
            getString(json, "target_selection_rationale").orElse(""),
            getString(json, "method_selection_rationale").orElse(""),
            getString(json, "stop_condition_rationale").orElse("")
        );
    }

    private static List<ActionClusterBinding> readActionClusterBindings(JsonObject json) {
        if (json == null || !json.has("action_cluster_bindings") || !json.get("action_cluster_bindings").isJsonArray()) {
            return List.of();
        }
        java.util.ArrayList<ActionClusterBinding> bindings = new java.util.ArrayList<>();
        json.getAsJsonArray("action_cluster_bindings").forEach(element -> {
            if (element == null || !element.isJsonObject()) {
                return;
            }
            JsonObject binding = element.getAsJsonObject();
            bindings.add(new ActionClusterBinding(
                binding.has("step") ? binding.get("step").getAsInt() : 1,
                getString(binding, "action").orElse(""),
                getString(binding, "cluster_citation").orElse(""),
                getString(binding, "cluster_evidence_citation").orElse(""),
                getString(binding, "cluster_evidence_motif_citation").orElse(""),
                getString(binding, "cluster_role_history_citation").orElse(""),
                getString(binding, "cluster_role_history_family_citation").orElse(""),
                getString(binding, "cluster_role_history_family_group_citation").orElse(""),
                getString(binding, "cluster_role_history_family_group_competition_citation").orElse(""),
                getString(binding, "cluster_role_history_family_group_trend_citation").orElse(""),
                getString(binding, "cluster_role_reasoning_summary_citation").orElse(""),
                getString(binding, "cluster_role_reasoning_summary_family_citation").orElse(""),
                getString(binding, "cluster_role_reasoning_summary_family_group_citation").orElse(""),
                getString(binding, "cluster_role_reasoning_summary_family_trend_citation").orElse(""),
                getString(binding, "target_cluster_citation").orElse(""),
                getString(binding, "target_cluster_evidence_citation").orElse(""),
                getString(binding, "target_cluster_evidence_motif_citation").orElse(""),
                getString(binding, "target_cluster_role_history_citation").orElse(""),
                getString(binding, "target_cluster_role_history_family_citation").orElse(""),
                getString(binding, "target_cluster_role_history_family_group_citation").orElse(""),
                getString(binding, "target_cluster_role_history_family_group_competition_citation").orElse(""),
                getString(binding, "target_cluster_role_history_family_group_trend_citation").orElse(""),
                getString(binding, "target_cluster_role_reasoning_summary_citation").orElse(""),
                getString(binding, "target_cluster_role_reasoning_summary_family_citation").orElse(""),
                getString(binding, "target_cluster_role_reasoning_summary_family_group_citation").orElse(""),
                getString(binding, "target_cluster_role_reasoning_summary_family_trend_citation").orElse(""),
                getString(binding, "method_cluster_citation").orElse(""),
                getString(binding, "method_cluster_evidence_citation").orElse(""),
                getString(binding, "method_cluster_evidence_motif_citation").orElse(""),
                getString(binding, "method_cluster_role_history_citation").orElse(""),
                getString(binding, "method_cluster_role_history_family_citation").orElse(""),
                getString(binding, "method_cluster_role_history_family_group_citation").orElse(""),
                getString(binding, "method_cluster_role_history_family_group_competition_citation").orElse(""),
                getString(binding, "method_cluster_role_history_family_group_trend_citation").orElse(""),
                getString(binding, "method_cluster_role_reasoning_summary_citation").orElse(""),
                getString(binding, "method_cluster_role_reasoning_summary_family_citation").orElse(""),
                getString(binding, "method_cluster_role_reasoning_summary_family_group_citation").orElse(""),
                getString(binding, "method_cluster_role_reasoning_summary_family_trend_citation").orElse(""),
                getString(binding, "stop_cluster_citation").orElse(""),
                getString(binding, "stop_cluster_evidence_citation").orElse(""),
                getString(binding, "stop_cluster_evidence_motif_citation").orElse(""),
                getString(binding, "stop_cluster_role_history_citation").orElse(""),
                getString(binding, "stop_cluster_role_history_family_citation").orElse(""),
                getString(binding, "stop_cluster_role_history_family_group_citation").orElse(""),
                getString(binding, "stop_cluster_role_history_family_group_competition_citation").orElse(""),
                getString(binding, "stop_cluster_role_history_family_group_trend_citation").orElse(""),
                getString(binding, "stop_cluster_role_reasoning_summary_citation").orElse(""),
                getString(binding, "stop_cluster_role_reasoning_summary_family_citation").orElse(""),
                getString(binding, "stop_cluster_role_reasoning_summary_family_group_citation").orElse(""),
                getString(binding, "stop_cluster_role_reasoning_summary_family_trend_citation").orElse("")
            ));
        });
        return List.copyOf(bindings);
    }

    private static List<DialoguePlanStep> defaultPlan(String normalizedIntent, String target, JsonObject parameters) {
        JsonObject params = new JsonObject();
        if (!target.isBlank()) {
            params.addProperty("target", target);
        }
        parameters.entrySet().forEach(entry -> params.add(entry.getKey(), entry.getValue()));

        return switch (normalizedIntent) {
            case "follow" -> List.of(new DialoguePlanStep(1, "FOLLOW_PLAYER", params, "Companion directive becomes FOLLOW_PLAYER and the follow executor keeps formation."));
            case "wait" -> List.of(new DialoguePlanStep(1, "WAIT", params, "Companion directive becomes WAIT and the companion holds position."));
            case "observe" -> List.of(new DialoguePlanStep(1, "OBSERVE_WORLD", params, "Companion directive becomes OBSERVE_WORLD and learning/teaching flags are applied."));
            case "recover" -> List.of(new DialoguePlanStep(1, "RECOVER_TO_SAFETY", params, "Survival controller routes to a safer nearby position and keeps distance from the immediate threat."));
            case "combat" -> List.of(new DialoguePlanStep(1, "COMBAT_SUPPORT", params, "Combat executor acquires a valid nearby hostile target or retreats safely."));
            case "gather" -> List.of(new DialoguePlanStep(1, "GATHER_RESOURCE", params, "Gather executor finds and harvests a matching nearby resource target.")); 
            case "build" -> List.of(new DialoguePlanStep(1, "BUILD_STRUCTURE", params, "Build executor selects a safe nearby site and starts placing the structure."));
            case "dig" -> List.of(new DialoguePlanStep(1, "DIG_TERRAIN", params, "Dig executor removes nearby terrain blocks to flatten or clear space."));
            case "talk" -> List.of(new DialoguePlanStep(1, "ADJUST_TALKATIVENESS", params, "Talkativeness or autonomy settings are updated."));
            case "status" -> List.of(new DialoguePlanStep(1, "REPORT_STATUS", params, "The companion reports its current directive and state."));
            case "inventory" -> List.of(new DialoguePlanStep(1, "REPORT_INVENTORY", params, "The companion reports the current limited inventory summary."));
            default -> List.of(new DialoguePlanStep(1, "CHAT", params, "The companion replies naturally without claiming world action success."));
        };
    }

    private static String normalizeIntentName(String intentName) {
        return switch (intentName) {
            case "follow", "follow_player" -> "follow";
            case "wait", "hold", "stay", "stop_following", "stop-following", "stop_follow", "stop-follow", "stop following" -> "wait";
            case "observe", "learn", "observe_learn", "observe-learn" -> "observe";
            case "recover", "retreat", "escape", "hide", "recover_to_safety", "recover-to-safety", "take_cover", "take-cover" -> "recover";
            case "combat", "attack", "fight" -> "combat";
            case "gather", "collect", "mine", "gather_resource", "gather-resource" -> "gather";
            case "build", "construct", "build_structure", "build-structure" -> "build";
            case "dig", "flatten", "dig_terrain", "dig-terrain", "flatten_terrain", "flatten-terrain" -> "dig";
            case "talk", "config_talk", "talkativeness" -> "talk";
            case "status", "report_status" -> "status";
            case "inventory", "items" -> "inventory";
            default -> "conversation";
        };
    }

    private static Optional<String> getString(JsonObject json, String key) {
        if (!json.has(key)) {
            return Optional.empty();
        }
        JsonElement value = json.get(key);
        if (value == null || value.isJsonNull()) {
            return Optional.empty();
        }
        return Optional.of(value.getAsString());
    }

    private static Optional<Boolean> readBoolean(JsonObject json, String key) {
        if (!json.has(key)) {
            return Optional.empty();
        }
        JsonElement value = json.get(key);
        if (value == null || value.isJsonNull()) {
            return Optional.empty();
        }
        return Optional.of(value.getAsBoolean());
    }

    private static List<String> readStringArray(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonArray()) {
            return List.of();
        }
        JsonArray values = json.getAsJsonArray(key);
        java.util.ArrayList<String> result = new java.util.ArrayList<>();
        for (JsonElement value : values) {
            if (value != null && !value.isJsonNull()) {
                String normalized = value.getAsString().trim();
                if (!normalized.isBlank()) {
                    result.add(normalized);
                }
            }
        }
        return List.copyOf(result);
    }

    private static Optional<Double> readDouble(JsonObject json, String key) {
        if (!json.has(key)) {
            return Optional.empty();
        }
        JsonElement value = json.get(key);
        if (value == null || value.isJsonNull()) {
            return Optional.empty();
        }
        return Optional.of(value.getAsDouble());
    }

    private static List<String> readCanonicalActions(JsonObject result, List<DialoguePlanStep> plan) {
        if (result.has("canonical_actions") && result.get("canonical_actions").isJsonArray()) {
            JsonArray actions = result.getAsJsonArray("canonical_actions");
            java.util.ArrayList<String> values = new java.util.ArrayList<>();
            for (JsonElement action : actions) {
                if (action != null && !action.isJsonNull()) {
                    values.add(action.getAsString());
                }
            }
            if (!values.isEmpty()) {
                return List.copyOf(values);
            }
        }
        return plan.stream().map(DialoguePlanStep::action).distinct().toList();
    }

    private static String inferIntentFamily(String normalizedIntent, List<String> canonicalActions, List<DialoguePlanStep> plan) {
        Optional<String> actionFamily = selectPrimaryPlanStep(plan)
            .map(DialoguePlanStep::action)
            .flatMap(OpenAiDialogueModelClient::familyForAction);
        if (actionFamily.isPresent()) {
            return actionFamily.get();
        }
        for (String action : canonicalActions) {
            Optional<String> family = familyForAction(action);
            if (family.isPresent()) {
                return family.get();
            }
        }
        return defaultIntentFamily(normalizedIntent);
    }

    private static Optional<String> inferUnsupportedIntentFamily(String originalMessage, String unsupportedReason, JsonObject hints) {
        if (unsupportedReason.contains("utility") || looksLikeUtilityUnsupported(originalMessage, hints)) {
            return Optional.of("redstone_utility");
        }
        return Optional.empty();
    }

    private static Optional<String> inferUnsupportedSubaction(String originalMessage, String unsupportedReason, JsonObject hints) {
        if (!(unsupportedReason.contains("utility") || looksLikeUtilityUnsupported(originalMessage, hints))) {
            return Optional.empty();
        }
        String lower = unsupportedInferenceText(originalMessage, hints);
        if (RegistryLexicon.matchesSignKeyword(lower)) {
            return Optional.of("sign_text");
        }
        if (RegistryLexicon.matchesJukeboxKeyword(lower)) {
            return Optional.of("jukebox");
        }
        return Optional.empty();
    }

    private static boolean looksLikeUtilityUnsupported(String originalMessage, JsonObject hints) {
        String lower = unsupportedInferenceText(originalMessage, hints);
        return RegistryLexicon.matchesSignKeyword(lower) || RegistryLexicon.matchesJukeboxKeyword(lower);
    }

    private static String unsupportedInferenceText(String originalMessage, JsonObject hints) {
        StringBuilder builder = new StringBuilder();
        if (originalMessage != null) {
            builder.append(originalMessage).append(' ');
        }
        for (String key : List.of("target", "goal", "speech", "text", "block_target", "item_target")) {
            getString(hints, key).ifPresent(value -> builder.append(value).append(' '));
        }
        return builder.toString().toLowerCase(Locale.ROOT);
    }

    private static String defaultIntentFamily(String normalizedIntent) {
        return switch (normalizedIntent) {
            case "follow", "wait" -> "follow_positioning";
            case "observe", "status", "inventory" -> "observation_reporting";
            case "recover" -> "fluids_fire_hazards";
            case "combat" -> "protection_combat";
            case "gather" -> "gathering_resources";
            case "build" -> "building_placing";
            case "dig" -> "mining_digging";
            case "talk" -> "memory_learning_policy";
            default -> "conversation_social";
        };
    }

    private static String inferSubaction(String normalizedIntent, List<String> canonicalActions, List<DialoguePlanStep> plan, JsonObject hints) {
        Optional<String> actionSubaction = selectPrimaryPlanStep(plan)
            .map(DialoguePlanStep::action)
            .flatMap(action -> subactionForAction(action, hints));
        if (actionSubaction.isPresent()) {
            return actionSubaction.get();
        }
        for (String action : canonicalActions) {
            Optional<String> subaction = subactionForAction(action, hints);
            if (subaction.isPresent()) {
                return subaction.get();
            }
        }
        return defaultSubaction(normalizedIntent, hints);
    }

    private static String defaultSubaction(String normalizedIntent, JsonObject hints) {
        return switch (normalizedIntent) {
            case "follow" -> followSubactionForParams(hints);
            case "wait" -> "hold_position";
            case "observe" -> "observe_and_learn";
            case "recover" -> "recover_to_safety";
            case "combat" -> "protect_player";
            case "gather" -> "gather_resource";
            case "inventory" -> "inventory_report";
            case "build" -> "build_structure";
            case "dig" -> "dig_area";
            case "talk" -> "talkativeness";
            case "status" -> "status_report";
            default -> "chat";
        };
    }

    private static Optional<String> familyForAction(String action) {
        return switch (action) {
            case "FOLLOW_PLAYER", "GUARD_AREA", "PATROL_AREA", "LEAD_WAY", "WAIT" -> Optional.of("follow_positioning");
            case "OBSERVE_WORLD", "REPORT_STATUS", "REPORT_INVENTORY" -> Optional.of("observation_reporting");
            case "EXPLORE_AREA" -> Optional.of("exploration_navigation");
            case "RECOVER_TO_SAFETY" -> Optional.of("fluids_fire_hazards");
            case "COMBAT_SUPPORT" -> Optional.of("protection_combat");
            case "GATHER_RESOURCE" -> Optional.of("gathering_resources");
            case "DELIVER_ITEMS_TO_PLAYER", "TAKE_ITEMS_FROM_PLAYER", "STORE_ITEMS_IN_CONTAINER", "RETRIEVE_ITEMS_FROM_CONTAINER", "EQUIP_ITEM", "DROP_ITEMS", "SORT_INVENTORY" -> Optional.of("inventory_storage");
            case "PREPARE_FARMLAND", "PLANT_CROPS", "HARVEST_RIPE_CROPS" -> Optional.of("farming_crops");
            case "FEED_ANIMALS", "BREED_ANIMALS", "SHEAR_SHEEP", "MILK_COW" -> Optional.of("animals_husbandry");
            case "OPEN_VILLAGER_TRADE" -> Optional.of("villagers_trade");
            case "TOGGLE_BLOCK", "RING_BELL", "PLAY_JUKEBOX" -> Optional.of("redstone_utility");
            case "CRAFT_RECIPE", "SMELT_ITEMS" -> Optional.of("crafting_processing");
            case "BUILD_STRUCTURE" -> Optional.of("building_placing");
            case "DIG_TERRAIN" -> Optional.of("mining_digging");
            case "ADJUST_TALKATIVENESS", "ADJUST_AUTONOMY", "ADJUST_AGGRESSION", "SET_ASK_BEFORE_BUILDING", "SET_TEACH_MODE", "SET_LEARNING_MODE" -> Optional.of("memory_learning_policy");
            case "CHAT" -> Optional.of("conversation_social");
            default -> Optional.empty();
        };
    }

    private static Optional<String> subactionForAction(String action, JsonObject hints) {
        return switch (action) {
            case "FOLLOW_PLAYER" -> Optional.of(followSubactionForParams(hints));
            case "GUARD_AREA" -> Optional.of("guard_area");
            case "PATROL_AREA" -> Optional.of("patrol_area");
            case "LEAD_WAY" -> Optional.of("lead_way");
            case "WAIT" -> Optional.of("hold_position");
            case "OBSERVE_WORLD" -> Optional.of("observe_and_learn");
            case "EXPLORE_AREA" -> Optional.of("scout_ahead");
            case "RECOVER_TO_SAFETY" -> Optional.of("recover_to_safety");
            case "COMBAT_SUPPORT" -> Optional.of("protect_player");
            case "GATHER_RESOURCE" -> Optional.of("gather_resource");
            case "DELIVER_ITEMS_TO_PLAYER" -> Optional.of("give_item_to_player");
            case "TAKE_ITEMS_FROM_PLAYER" -> Optional.of("take_item_from_player");
            case "STORE_ITEMS_IN_CONTAINER" -> Optional.of("store_items");
            case "RETRIEVE_ITEMS_FROM_CONTAINER" -> Optional.of("retrieve_items");
            case "EQUIP_ITEM" -> Optional.of("equip_item");
            case "DROP_ITEMS" -> Optional.of("drop_items");
            case "SORT_INVENTORY" -> Optional.of("sort_inventory");
            case "PREPARE_FARMLAND" -> Optional.of("prepare_farmland");
            case "PLANT_CROPS" -> Optional.of("plant_crops");
            case "HARVEST_RIPE_CROPS" -> Optional.of("harvest_ripe");
            case "FEED_ANIMALS" -> Optional.of("feed_animals");
            case "BREED_ANIMALS" -> Optional.of("breed_animals");
            case "SHEAR_SHEEP" -> Optional.of("shear_sheep");
            case "MILK_COW" -> Optional.of("milk_cow");
            case "OPEN_VILLAGER_TRADE" -> Optional.of("open_trade");
            case "TOGGLE_BLOCK" -> Optional.of("toggle_block");
            case "RING_BELL" -> Optional.of("ring_bell");
            case "PLAY_JUKEBOX" -> Optional.of("jukebox");
            case "CRAFT_RECIPE" -> Optional.of("craft_recipe");
            case "SMELT_ITEMS" -> Optional.of("smelt_or_cook");
            case "BUILD_STRUCTURE" -> Optional.of("build_structure");
            case "DIG_TERRAIN" -> Optional.of("flatten_area");
            case "REPORT_STATUS" -> Optional.of("status_report");
            case "REPORT_INVENTORY" -> Optional.of("inventory_report");
            case "ADJUST_TALKATIVENESS" -> Optional.of("talkativeness");
            case "ADJUST_AUTONOMY" -> Optional.of("autonomy");
            case "SET_ASK_BEFORE_BUILDING" -> Optional.of("ask_before_building");
            case "SET_TEACH_MODE", "SET_LEARNING_MODE" -> Optional.of("teach_mode_toggle");
            case "CHAT" -> Optional.of("chat");
            default -> Optional.empty();
        };
    }

    private static CompanionDirective resolveFollowDirective(String subaction, List<String> canonicalActions, List<DialoguePlanStep> plan) {
        if ("guard_area".equals(subaction)
            || canonicalActions.contains("GUARD_AREA")
            || plan.stream().anyMatch(step -> "GUARD_AREA".equals(step.action()))) {
            return CompanionDirective.GUARD_AREA;
        }
        if ("patrol_area".equals(subaction)
            || canonicalActions.contains("PATROL_AREA")
            || plan.stream().anyMatch(step -> "PATROL_AREA".equals(step.action()))) {
            return CompanionDirective.PATROL_AREA;
        }
        if ("lead_way".equals(subaction)
            || canonicalActions.contains("LEAD_WAY")
            || plan.stream().anyMatch(step -> "LEAD_WAY".equals(step.action()))) {
            return CompanionDirective.EXPLORE_AREA;
        }
        return CompanionDirective.FOLLOW_PLAYER;
    }

    private static String followSubactionForParams(JsonObject params) {
        String distancePolicy = getString(params, "distance_policy").orElse("").trim().toLowerCase(java.util.Locale.ROOT);
        if ("far".equals(distancePolicy) || "wide".equals(distancePolicy) || params.has("distance_blocks")) {
            return "keep_distance";
        }
        if (params.has("goal") || params.has("location") || params.has("search_target")) {
            String goal = getString(params, "goal").or(() -> getString(params, "location")).or(() -> getString(params, "search_target")).orElse("").trim();
            if (!goal.isBlank() && !"current_area".equalsIgnoreCase(goal)) {
                return "lead_way";
            }
        }
        return "follow_player";
    }

    private static Optional<Talkativeness> readTalkativeness(JsonObject json) {
        return getString(json, "talkativeness").flatMap(value -> switch (value.toLowerCase(Locale.ROOT)) {
            case "low", "quiet" -> Optional.of(Talkativeness.LOW);
            case "high", "chatty" -> Optional.of(Talkativeness.HIGH);
            case "medium", "balanced", "normal" -> Optional.of(Talkativeness.MEDIUM);
            default -> Optional.empty();
        });
    }

    private static Optional<AutonomyLevel> readAutonomy(JsonObject json) {
        return getString(json, "autonomy").flatMap(value -> switch (value.toLowerCase(Locale.ROOT)) {
            case "close_support", "close-support", "support", "close" -> Optional.of(AutonomyLevel.CLOSE_SUPPORT);
            case "independent", "autonomous" -> Optional.of(AutonomyLevel.INDEPENDENT);
            case "balanced", "default" -> Optional.of(AutonomyLevel.BALANCED);
            default -> Optional.empty();
        });
    }

    private static Optional<AggressionLevel> readAggression(JsonObject json) {
        return getString(json, "aggression").flatMap(value -> switch (value.toLowerCase(Locale.ROOT)) {
            case "defensive", "safe" -> Optional.of(AggressionLevel.DEFENSIVE);
            case "balanced", "normal" -> Optional.of(AggressionLevel.BALANCED);
            case "aggressive", "attack-first" -> Optional.of(AggressionLevel.AGGRESSIVE);
            default -> Optional.empty();
        });
    }

    public record PreparedRequest(
        HttpRequest request,
        HttpRequest legacyRequest,
        HttpRequest streamingRequest,
        String originalMessage,
        String playerName,
        String apiKeySource,
        String emotionState,
        List<String> teachings
    ) implements PreparedDialogueRequest {
        public PreparedRequest {
            teachings = teachings == null ? List.of() : List.copyOf(teachings);
        }

        @Override
        public PreparedDialogueRequest withTeachings(List<String> nextTeachings) {
            return new PreparedRequest(
                request,
                legacyRequest,
                streamingRequest,
                originalMessage,
                playerName,
                apiKeySource,
                emotionState,
                nextTeachings
            );
        }
    }

    /**
     * A PreparedDialogueRequest that wraps a cached intent, skipping the API call entirely.
     */
    record CachedPreparedRequest(DialogueIntent cachedIntent) implements PreparedDialogueRequest {
        @Override public String originalMessage() { return ""; }
        @Override public String playerName() { return ""; }
        @Override public String apiKeySource() { return "cache"; }
    }
}
