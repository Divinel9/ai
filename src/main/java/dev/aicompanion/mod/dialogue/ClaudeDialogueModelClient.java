package dev.aicompanion.mod.dialogue;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.PlayerStateSnapshot;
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

/**
 * Claude API(Anthropic Messages API)를 사용하는 대화 모델 클라이언트.
 *
 * ANTHROPIC_API_KEY 환경변수 또는 config/ai-companion.properties 에
 * ANTHROPIC_API_KEY=<키> 를 설정하면 활성화됩니다.
 *
 * LLM_PROVIDER=claude 설정 시 CompanionInteractionRuntime에서 이 클라이언트를 사용합니다.
 */
public final class ClaudeDialogueModelClient implements DialogueModelClient {
    private static final Gson GSON = new Gson();
    private static final String API_BASE = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final int MAX_TOKENS = 512;
    private static final String SYSTEM_PROMPT = PromptAssetLoader.loadText(
        "prompts/companion_system_prompt.txt",
        "You are an in-world Minecraft companion. Return JSON only."
    );

    private final HttpClient httpClient;
    private final LlmResponseCache responseCache = new LlmResponseCache();

    public ClaudeDialogueModelClient() {
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .version(HttpClient.Version.HTTP_2)
            .build();
    }

    @Override
    public Optional<DialogueIntent> interpret(DialogueContext context) {
        ClaudeRuntimeConfig config = ClaudeRuntimeConfig.load();
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;

        if (config.apiKey().isEmpty()) {
            diagnostics.recordFallback("claude-api-key-missing");
            AiCompanionMod.LOGGER.warn("Claude fallback: ANTHROPIC_API_KEY not set (source={})", config.apiKeySource());
            return Optional.empty();
        }

        String emotionState = context.emotionState() == null ? "calm" : context.emotionState().name().toLowerCase(Locale.ROOT);

        // Check cache
        Optional<DialogueIntent> cached = responseCache.get(context.message(), emotionState);
        if (cached.isPresent()) {
            diagnostics.recordInterpreterUsed("claude-cache");
            return cached;
        }

        try {
            HttpRequest request = buildRequest(context, config);
            diagnostics.recordRequestStarted();
            HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            diagnostics.recordResponseReceived();
            AiCompanionMod.LOGGER.info("Claude response received: status={}, player={}",
                response.statusCode(), context.player().getName().getString());
            Optional<DialogueIntent> result = handleResponse(context.message(), response, diagnostics);
            result.ifPresent(intent -> responseCache.put(context.message(), emotionState, intent));
            return result;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            diagnostics.recordFallback("claude-request-failed");
            AiCompanionMod.LOGGER.warn("Claude request failed", e);
            return Optional.empty();
        }
    }

    public Optional<PreparedDialogueRequest> prepare(DialogueContext context) {
        ClaudeRuntimeConfig config = ClaudeRuntimeConfig.load();
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
        diagnostics.recordApiKeyVisibility(config.apiKey().isPresent(), config.apiKeySource());

        if (config.apiKey().isEmpty()) {
            diagnostics.recordFallback("claude-api-key-missing");
            AiCompanionMod.LOGGER.warn("Claude fallback: ANTHROPIC_API_KEY not set (source={})", config.apiKeySource());
            return Optional.empty();
        }

        String emotionState = context.emotionState() == null ? "calm" : context.emotionState().name().toLowerCase(Locale.ROOT);

        // Check cache before building requests
        Optional<DialogueIntent> cached = responseCache.get(context.message(), emotionState);
        if (cached.isPresent()) {
            AiCompanionMod.LOGGER.info("Claude cache hit for player={}, message hash={}",
                context.player().getName().getString(), context.message().hashCode());
            diagnostics.recordInterpreterUsed("claude-cache");
            return Optional.of(new CachedPreparedRequest(cached.get()));
        }

        HttpRequest request = buildRequest(context, config);
        HttpRequest streamingRequest = buildStreamingRequest(context, config);
        return Optional.of((PreparedDialogueRequest) new PreparedRequest(
            request,
            streamingRequest,
            context.message(),
            context.player().getName().getString(),
            config.apiKeySource(),
            emotionState,
            buildTeachingContext(context.companion())
        ));
    }

    public CompletableFuture<Optional<DialogueIntent>> interpretAsync(PreparedDialogueRequest raw, Executor executor) {
        // Handle cached results
        if (raw instanceof CachedPreparedRequest cachedRequest) {
            return CompletableFuture.completedFuture(Optional.of(cachedRequest.cachedIntent()));
        }

        PreparedRequest prepared = (PreparedRequest) raw;
        LlmRuntimeDiagnostics diagnostics = LlmRuntimeDiagnostics.INSTANCE;
        diagnostics.recordRequestStarted();
        AiCompanionMod.LOGGER.info("Claude streaming request started: player={}, source={}",
            prepared.playerName(), prepared.apiKeySource());

        // Try streaming first, fall back to non-streaming on failure
        return this.httpClient.sendAsync(prepared.streamingRequest(), HttpResponse.BodyHandlers.ofInputStream())
            .thenApplyAsync(response -> {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    AiCompanionMod.LOGGER.warn("Claude streaming request returned status={}, falling back", response.statusCode());
                    return Optional.<DialogueIntent>empty();
                }
                AtomicReference<String> earlySpeech = new AtomicReference<>("");
                Optional<String> streamedContent = SseStreamParser.parseClaudeStream(
                    response.body(),
                    speech -> {
                        earlySpeech.set(speech);
                        AiCompanionMod.LOGGER.debug("Claude early speech extracted: {}",
                            speech.length() > 40 ? speech.substring(0, 40) + "..." : speech);
                    }
                );
                diagnostics.recordResponseReceived();
                if (streamedContent.isEmpty()) {
                    AiCompanionMod.LOGGER.warn("Claude streaming produced no content, falling back");
                    return Optional.<DialogueIntent>empty();
                }
                // Wrap in choices envelope for the existing parser
                Optional<DialogueIntent> parsed = OpenAiDialogueModelClient.parseIntentFromResponseBody(
                    prepared.originalMessage(),
                    wrapInChoicesEnvelope(streamedContent.get())
                );
                if (parsed.isEmpty()) {
                    diagnostics.recordFallback("claude-streaming-parse-failed");
                    return Optional.<DialogueIntent>empty();
                }
                responseCache.put(prepared.originalMessage(), prepared.emotionState(), parsed.get());
                diagnostics.recordParsedIntent(parsed.get());
                diagnostics.recordInterpreterUsed("claude-streaming");
                return parsed;
            }, executor)
            .thenComposeAsync(streamResult -> {
                if (streamResult.isPresent()) {
                    return CompletableFuture.completedFuture(streamResult);
                }
                // Fallback to non-streaming
                AiCompanionMod.LOGGER.info("Falling back to non-streaming Claude request: player={}", prepared.playerName());
                diagnostics.recordRequestStarted();
                return this.httpClient.sendAsync(prepared.request(), HttpResponse.BodyHandlers.ofString())
                    .thenApplyAsync(response -> {
                        diagnostics.recordResponseReceived();
                        AiCompanionMod.LOGGER.info("Claude non-streaming response received: status={}", response.statusCode());
                        Optional<DialogueIntent> result = handleResponse(prepared.originalMessage(), response, diagnostics);
                        result.ifPresent(intent ->
                            responseCache.put(prepared.originalMessage(), prepared.emotionState(), intent));
                        return result;
                    }, executor);
            }, executor)
            .exceptionally(exception -> {
                diagnostics.recordFallback("claude-async-request-failed");
                AiCompanionMod.LOGGER.warn("Claude async request failed", exception);
                return Optional.empty();
            });
    }

    private HttpRequest buildRequest(DialogueContext context, ClaudeRuntimeConfig config) {
        String body = buildRequestBody(context, config);
        return HttpRequest.newBuilder()
            .uri(URI.create(API_BASE))
            .timeout(config.requestTimeout())
            .header("x-api-key", config.apiKey().orElseThrow())
            .header("anthropic-version", ANTHROPIC_VERSION)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
    }

    private HttpRequest buildStreamingRequest(DialogueContext context, ClaudeRuntimeConfig config) {
        String body = buildStreamingRequestBody(context, config);
        return HttpRequest.newBuilder()
            .uri(URI.create(API_BASE))
            .timeout(config.requestTimeout())
            .header("x-api-key", config.apiKey().orElseThrow())
            .header("anthropic-version", ANTHROPIC_VERSION)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
    }

    private String buildRequestBody(DialogueContext context, ClaudeRuntimeConfig config) {
        List<String> teachings = buildTeachingContext(context.companion());
        JsonObject payload = new JsonObject();
        payload.addProperty("model", config.model());
        payload.addProperty("max_tokens", MAX_TOKENS);

        // Claude uses system prompt as a separate parameter
        payload.addProperty("system", SYSTEM_PROMPT);

        JsonArray messages = new JsonArray();
        JsonObject userMessage = new JsonObject();
        userMessage.addProperty("role", "user");
        userMessage.addProperty("content", LlmClientFactory.injectTeachingContext(buildUserPrompt(context), teachings));
        messages.add(userMessage);
        payload.add("messages", messages);

        return GSON.toJson(payload);
    }

    private String buildStreamingRequestBody(DialogueContext context, ClaudeRuntimeConfig config) {
        List<String> teachings = buildTeachingContext(context.companion());
        JsonObject payload = new JsonObject();
        payload.addProperty("model", config.model());
        payload.addProperty("max_tokens", MAX_TOKENS);
        payload.addProperty("stream", true);

        payload.addProperty("system", SYSTEM_PROMPT);

        JsonArray messages = new JsonArray();
        JsonObject userMessage = new JsonObject();
        userMessage.addProperty("role", "user");
        userMessage.addProperty("content", LlmClientFactory.injectTeachingContext(buildUserPrompt(context), teachings));
        messages.add(userMessage);
        payload.add("messages", messages);

        return GSON.toJson(payload);
    }

    private String buildUserPrompt(DialogueContext context) {
        JsonObject root = DialoguePromptPayloadSupport.createPromptRoot(context);
        root.add("available_actions", DialoguePromptPayloadSupport.buildAvailableActions());
        root.add("memory_snapshot", buildMemorySnapshot(context.companion()));
        root.add("dialogue_history", DialoguePromptPayloadSupport.buildDialogueHistory(context.companion()));
        root.add("behavior_state", buildBehaviorState(context.companion()));
        root.add("perception_snapshot", buildPerceptionSnapshot(context.companion().getPerceptionSnapshot()));
        root.add("task_queue", DialoguePromptPayloadSupport.buildTaskQueue(context.companion()));
        root.add("learned_demonstrations", DialoguePromptPayloadSupport.buildLearnedDemonstrations(context.companion()));
        root.add("habit_profile", DialoguePromptPayloadSupport.buildHabitProfile(context.companion()));
        root.addProperty("instruction",
            "Return a single JSON object matching the companion_dialogue_intent schema. "
            + "Use Korean for speech field. No markdown, no code blocks, raw JSON only.");
        return GSON.toJson(root);
    }

    JsonObject buildUserPromptJsonForTest(DialogueContext context) {
        return JsonParser.parseString(buildUserPrompt(context)).getAsJsonObject();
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

    private JsonObject buildMemorySnapshot(CompanionEntity companion) {
        JsonArray array = new JsonArray();
        companion.getMemorySystem().snapshot().stream()
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(8)
            .forEach(event -> {
                JsonObject json = new JsonObject();
                json.addProperty("type", event.type().name());
                json.addProperty("summary", event.summary());
                json.addProperty("importance", event.importance());
                json.addProperty("game_time", event.gameTime());
                array.add(json);
            });
        JsonObject wrapper = new JsonObject();
        wrapper.add("recent_events", array);
        return wrapper;
    }

    private JsonObject buildBehaviorState(CompanionEntity companion) {
        return OpenAiDialogueModelClient.buildBehaviorStateForTest(companion.getBehaviorSettings(), companion.getMemorySystem());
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
        json.addProperty("companion_health", snapshot.companionHealth());
        json.addProperty("is_night", snapshot.isNight());
        json.addProperty("weather", snapshot.weather());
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
        snapshot.playerState().ifPresent(playerState -> {
            JsonObject ps = new JsonObject();
            ps.addProperty("block_pos", DialoguePromptPayloadSupport.formatBlockPos(playerState.blockPos()));
            ps.addProperty("health", playerState.health());
            ps.addProperty("food_level", playerState.foodLevel());
            ps.addProperty("sneaking", playerState.sneaking());
            ps.addProperty("sprinting", playerState.sprinting());
            json.add("player_state", ps);
        });
        return json;
    }

    private Optional<DialogueIntent> handleResponse(
        String originalMessage,
        HttpResponse<String> response,
        LlmRuntimeDiagnostics diagnostics
    ) {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            diagnostics.recordFallback("claude-status-" + response.statusCode());
            AiCompanionMod.LOGGER.warn("Claude response error: status={} body={}",
                response.statusCode(), response.body());
            return Optional.empty();
        }

        Optional<String> extracted = extractTextContent(response.body());
        if (extracted.isEmpty()) {
            diagnostics.recordFallback("claude-response-extract-failed");
            AiCompanionMod.LOGGER.warn("Claude response text extraction failed: body={}", response.body());
            return Optional.empty();
        }

        // Wrap Claude text in OpenAI chat/completions format for parser reuse
        Optional<DialogueIntent> parsed = OpenAiDialogueModelClient.parseIntentFromResponseBody(
            originalMessage,
            wrapInChoicesEnvelope(extracted.get())
        );
        if (parsed.isEmpty()) {
            diagnostics.recordFallback("claude-response-parse-failed");
            AiCompanionMod.LOGGER.warn("Claude JSON parsing failed");
            return Optional.empty();
        }
        diagnostics.recordParsedIntent(parsed.get());
        diagnostics.recordInterpreterUsed("claude");
        return parsed;
    }

    /**
     * Claude 응답에서 content[0].text 를 추출합니다.
     * {"content": [{"type": "text", "text": "..."}]}
     */
    private static Optional<String> extractTextContent(String body) {
        try {
            JsonObject root = JsonParser.parseString(body).getAsJsonObject();
            JsonArray content = root.getAsJsonArray("content");
            if (content == null || content.isEmpty()) {
                return Optional.empty();
            }
            for (var element : content) {
                if (!element.isJsonObject()) continue;
                JsonObject item = element.getAsJsonObject();
                if ("text".equals(getStringField(item, "type")) && item.has("text")) {
                    String text = item.get("text").getAsString();
                    return text.isBlank() ? Optional.empty() : Optional.of(text);
                }
            }
        } catch (RuntimeException ignored) {
        }
        return Optional.empty();
    }

    /**
     * OpenAI chat/completions 응답 형식으로 래핑.
     * parseIntentFromResponseBody가 choices[0].message.content 를 읽을 수 있도록.
     */
    private static String wrapInChoicesEnvelope(String text) {
        JsonObject message = new JsonObject();
        message.addProperty("role", "assistant");
        message.addProperty("content", text);

        JsonObject choice = new JsonObject();
        choice.add("message", message);

        JsonArray choices = new JsonArray();
        choices.add(choice);

        JsonObject envelope = new JsonObject();
        envelope.add("choices", choices);
        return GSON.toJson(envelope);
    }

    private static String getStringField(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        return obj.get(key).getAsString();
    }

    public record PreparedRequest(
        HttpRequest request,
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
