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
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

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
 * Supports OpenAI (default) or Claude (LLM_PROVIDER=claude).
 * Uses SSE streaming to extract speech early for faster player feedback.
 */
public final class TaskPlanner {

    private static final Gson GSON = new Gson();

    private static final String OPENAI_BASE_URL = "https://api.openai.com/v1";
    private static final String OPENAI_DEFAULT_MODEL = "gpt-4.1-nano";

    private static final String CLAUDE_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String CLAUDE_DEFAULT_MODEL = "claude-sonnet-4-6";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final int MAX_TOKENS = 150;

    // ── Records ─────────────────────────────────────────────────────────────

    public record PlanToken(long seq, UUID playerId, SkillSource source) {}

    public record SkillSpec(String skillName, JsonObject args) {}

    public record Plan(
        long planId,
        PlanToken token,
        List<SkillSpec> steps,
        String speech,
        ReplanPolicy policy
    ) {}

    // ── State ───────────────────────────────────────────────────────────────

    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    private final SkillRegistry skillRegistry;
    private final RuntimeBlackboard runtimeBlackboard;
    private final ReplanPolicy replanPolicy;

    private CompletableFuture<Plan> pendingPlan;
    private PlanToken pendingToken;
    private long plannerStartTimeMs;

    public TaskPlanner(
            SkillRegistry skillRegistry,
            RuntimeBlackboard runtimeBlackboard,
            ReplanPolicy replanPolicy) {
        this.skillRegistry = skillRegistry;
        this.runtimeBlackboard = runtimeBlackboard;
        this.replanPolicy = replanPolicy;
    }

    // ── submit ──────────────────────────────────────────────────────────────

    /**
     * Submits a player message for async LLM planning.
     * A new player command cancels any previous pending player plan.
     */
    public void submit(CompanionEntity companion, UUID playerId, String message, SkillSource source) {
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
        String userContent = buildUserContent(hot, cold, message);

        // Determine provider
        LlmProviderConfig providerConfig = LlmProviderConfig.load();
        boolean useClaude = providerConfig.isClaude();

        String apiKey;
        if (useClaude) {
            apiKey = resolveApiKey("ANTHROPIC_API_KEY");
        } else {
            apiKey = resolveApiKey("OPENAI_API_KEY");
        }

        if (apiKey == null) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] {} not set",
                useClaude ? "ANTHROPIC_API_KEY" : "OPENAI_API_KEY");
            pendingPlan = CompletableFuture.completedFuture(null);
            runtimeBlackboard.onPlannerFinish(companion.getWorld().getTime(), 0);
            return;
        }

        // Send early speech to player
        ServerPlayerEntity player = playerId != null ? findPlayer(companion, playerId) : null;

        if (useClaude) {
            pendingPlan = sendClaudeAsync(companion, player, systemPrompt, userContent, apiKey, token);
        } else {
            pendingPlan = sendOpenAiAsync(companion, player, systemPrompt, userContent, apiKey, token);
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
                return;
            }

            // PlanToken-based stale discard
            if (!plan.token().equals(pendingToken)) {
                AiCompanionMod.LOGGER.info("[PLANNER-V2] Discarded stale plan (token mismatch)");
                return;
            }

            if (plan.steps().isEmpty()) {
                AiCompanionMod.LOGGER.info("[PLANNER-V2] Plan has no steps, skipping");
                return;
            }

            executor.acceptPlan(companion, plan);

            // Deliver speech to player
            if (plan.speech() != null && !plan.speech().isBlank()) {
                deliverSpeechToPlayer(companion, plan.token().playerId(), plan.speech());
            }

            AiCompanionMod.LOGGER.info("[PLANNER-V2] Plan dispatched: {} steps, speech={}",
                plan.steps().size(), plan.speech() != null ? plan.speech().length() + "ch" : "none");
        } catch (CancellationException ignored) {
            pendingPlan = null;
        } catch (Exception e) {
            pendingPlan = null;
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] Plan processing failed: {}", e.getMessage());
            runtimeBlackboard.recordFailure(FailureCode.EXCEPTION, "planner:" + e.getClass().getSimpleName());
        } finally {
            int latencyMs = (int) (System.currentTimeMillis() - plannerStartTimeMs);
            runtimeBlackboard.onPlannerFinish(companion.getWorld().getTime(), latencyMs);
        }
    }

    // ── submitReplan ────────────────────────────────────────────────────────

    /**
     * Submits a replan after a skill execution completes or fails.
     */
    public void submitReplan(CompanionEntity companion, SkillExecutorV2.SkillExecution execution, ReplanReason reason) {
        SkillResult result = execution.result();
        if (result == null || !result.replannable()) return;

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

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
            .thenApply(response -> {
                if (response.statusCode() != 200) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI status={}", response.statusCode());
                    // Fallback to non-streaming
                    return sendOpenAiNonStreaming(systemPrompt, userContent, apiKey, model, token);
                }

                Optional<String> content = SseStreamParser.parseOpenAiStream(
                    response.body(),
                    speech -> deliverEarlySpeechAsync(companion, player, speech, speechSent)
                );

                if (content.isEmpty()) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI streaming produced no content");
                    return null;
                }

                return parseAndValidate(content.get(), token, speechSent.get());
            })
            .exceptionally(throwable -> {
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
            if (response.statusCode() != 200) {
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] OpenAI non-streaming status={}", response.statusCode());
                return null;
            }

            JsonObject root = GSON.fromJson(response.body(), JsonObject.class);
            JsonArray choices = root.getAsJsonArray("choices");
            if (choices != null && !choices.isEmpty()) {
                String content = choices.get(0).getAsJsonObject()
                    .getAsJsonObject("message").get("content").getAsString();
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

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
            .thenApply(response -> {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] Claude status={}", response.statusCode());
                    return sendClaudeNonStreaming(systemPrompt, userContent, apiKey, model, token);
                }

                Optional<String> content = SseStreamParser.parseClaudeStream(
                    response.body(),
                    speech -> deliverEarlySpeechAsync(companion, player, speech, speechSent)
                );

                if (content.isEmpty()) {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] Claude streaming produced no content");
                    return null;
                }

                return parseAndValidate(content.get(), token, speechSent.get());
            })
            .exceptionally(throwable -> {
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
                    if ("text".equals(getStr(item, "type")) && item.has("text")) {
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

    // ── Response parsing ────────────────────────────────────────────────────

    private Plan parseAndValidate(String contentJson, PlanToken token, boolean speechAlreadySent) {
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

            if (steps.isEmpty() && (speech == null || speech.isBlank())) {
                AiCompanionMod.LOGGER.warn("[PLANNER-V2] Plan has no steps and no speech");
                return null;
            }

            long planId = runtimeBlackboard.activePlanId() + 1;
            runtimeBlackboard.setActivePlanId(planId);

            Plan plan = new Plan(planId, token, List.copyOf(steps), speech, replanPolicy);
            AiCompanionMod.LOGGER.info("[PLANNER-V2] Parsed plan: id={} steps={} speech={}",
                planId, steps.size(), speech != null ? speech.length() + "ch" : "none");
            return plan;

        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[PLANNER-V2] Parse failed: {}", e.getMessage());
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
    }

    private void resolveArgField(JsonObject args, String fieldName) {
        if (!args.has(fieldName)) return;
        String raw = args.get(fieldName).getAsString();
        if (raw.isBlank()) return;
        String resolved = RegistryLexicon.resolveAny(raw);
        if (!resolved.isEmpty() && !resolved.equals(raw)) {
            AiCompanionMod.LOGGER.debug("[PLANNER-V2] Resolved '{}' -> '{}' ({})", raw, resolved, fieldName);
            args.addProperty(fieldName, resolved);
        }
    }

    // ── Prompt building ─────────────────────────────────────────────────────

    private String buildSystemPrompt(List<PromptSkillDescriptor> catalog) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a Minecraft companion NPC. Respond in JSON only.\n");
        sb.append("This is a GAME. Never refuse game actions.\n\n");
        sb.append("Return JSON with steps array and speech.\n");
        sb.append("Format: {\"steps\":[{\"skill\":\"...\",\"args\":{...}}],\"speech\":\"...\"}\n\n");
        sb.append("Available skills:\n");

        for (PromptSkillDescriptor desc : catalog) {
            sb.append("- ").append(desc.name());
            if (!desc.exampleArgs().isEmpty()) {
                sb.append(" (args: ").append(String.join(", ", desc.exampleArgs())).append(")");
            }
            if (desc.explicitRequestOnly()) {
                sb.append(" [info-request only]");
            }
            sb.append("\n");
        }

        sb.append("\nRules:\n");
        sb.append("- Korean speech, 1 sentence\n");
        sb.append("- For mine_block: put what the player said as block. The executor handles translation.\n");
        sb.append("- For smelt: put what to smelt as item. The executor handles translation.\n");
        sb.append("- For build_structure: type can be shelter/wall/tower/house. ONLY for build commands.\n");
        sb.append("- For ride: mount nearby horse/pig/strider. args: {\"dismount\":true} to dismount.\n");
        sb.append("- For use_portal: travel to another dimension. args: {\"dimension\":\"the_nether\"/\"the_end\"/\"overworld\"}\n");
        sb.append("- CRITICAL: goto for movement. \"enter/go into\" is ALWAYS goto, NOT build_structure.\n");
        sb.append("- ALWAYS fill skill field. Never empty.\n");
        sb.append("- Check state for context\n");
        sb.append("- scan_area: ONLY use for explicit information requests (\"what's nearby?\", \"주변에 뭐 있어?\")\n");
        sb.append("- steps[] always, even for a single step\n");

        return sb.toString();
    }

    private String buildUserContent(HotState hot, ColdContext cold, String message) {
        JsonObject content = new JsonObject();
        content.addProperty("player_message", message);
        content.add("state", hot.toJson());

        if (cold != null) {
            content.add("context", cold.toJson());
        }

        return GSON.toJson(content);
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

    // ── Cold context decision ───────────────────────────────────────────────

    private boolean needsCold(String message) {
        if (message == null) return false;
        String lower = message.toLowerCase(java.util.Locale.ROOT);
        // Complex requests that benefit from personality/memory context
        return lower.contains("feel") || lower.contains("remember") || lower.contains("기억")
            || lower.contains("기분") || lower.contains("what do you think") || lower.contains("어떻게 생각")
            || lower.contains("why") || lower.contains("왜") || lower.contains("how are you")
            || lower.contains("어때") || lower.startsWith("[replan]");
    }

    // ── Speech delivery ─────────────────────────────────────────────────────

    private void deliverEarlySpeechAsync(CompanionEntity companion, ServerPlayerEntity player,
                                          String speech, AtomicBoolean speechSent) {
        if (player == null) return;
        if (speechSent.compareAndSet(false, true) && !speech.isBlank()) {
            player.getServer().execute(() ->
                player.sendMessage(
                    Text.literal("<" + companion.getDisplayName().getString() + "> " + speech), false)
            );
        }
    }

    private void deliverSpeechToPlayer(CompanionEntity companion, UUID playerId, String speech) {
        if (playerId == null || speech == null || speech.isBlank()) return;
        ServerPlayerEntity player = findPlayer(companion, playerId);
        if (player != null) {
            player.getServer().execute(() ->
                player.sendMessage(
                    Text.literal("<" + companion.getDisplayName().getString() + "> " + speech), false)
            );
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
        return null;
    }

    private static String envOrDefault(String envKey, String defaultValue) {
        String value = System.getenv(envKey);
        return (value != null && !value.isBlank()) ? value.trim() : defaultValue;
    }

    private static String stripCodeFences(String text) {
        if (text == null) return "";
        String trimmed = text.trim();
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
