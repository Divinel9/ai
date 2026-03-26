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
    private dev.aicompanion.mod.dialogue.DialogueGeneratorV2 dialogueGenerator;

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

    /**
     * Sets the dialogue generator for speech delivery.
     * Must be called from CompanionBrainV2 during init.
     */
    public void setDialogueGenerator(dev.aicompanion.mod.dialogue.DialogueGeneratorV2 dialogueGenerator) {
        this.dialogueGenerator = dialogueGenerator;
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
        String userContent = buildUserContent(companion, hot, cold, message);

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

            if (!plan.steps().isEmpty()) {
                executor.acceptPlan(companion, plan);
            }

            // Deliver speech via canonical dialogue bus
            if (plan.speech() != null && !plan.speech().isBlank()) {
                if (dialogueGenerator != null) {
                    dialogueGenerator.enqueueSpeech(plan.speech(), companion);
                } else {
                    AiCompanionMod.LOGGER.warn("[PLANNER-V2] No dialogueGenerator set, speech dropped");
                }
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
                    null // early speech streaming disabled — all speech goes via DialogueGeneratorV2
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
                    null // early speech streaming disabled — all speech goes via DialogueGeneratorV2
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

    /* package-private for PlannerReplayFixtureTest */
    Plan parseAndValidate(String contentJson, PlanToken token, boolean speechAlreadySent) {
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
        sb.append("- Speech must be PRESENT or FUTURE tense (starting/will do). NEVER past tense. The action has NOT happened yet when speech is delivered. Bad: \"수확했어요\". Good: \"수확할게요\", \"수확하고 있어요\".\n");
        sb.append("- ONLY use skills listed above. Do NOT invent new skill names. The skill name must EXACTLY match one from the list. NEVER use: pick_up_item, pick_up_items, open_inventory, close_inventory, interact.\n");
        sb.append("- Maximum 3 steps per plan. Never repeat the same skill in a single plan.\n");
        sb.append("- CONVERSATION vs ACTION distinction:\n");
        sb.append("  - If the player is asking a question or making conversation (NOT requesting an action), return EMPTY steps with speech only: {\"steps\":[],\"speech\":\"대답...\"}\n");
        sb.append("  - Questions like \"오늘 어때?\", \"뭐하고 있어?\", \"어디로 갈까?\", \"잘 지내?\" are CONVERSATION. Do NOT generate skill steps for them.\n");
        sb.append("  - Complaints or observations like \"나무 없는데\", \"돌이 없어\", \"배고파\" without a verb command are CONVERSATION. Respond with speech only, do NOT invent actions.\n");
        sb.append("  - Only generate skill steps when the player explicitly requests an action (e.g. \"나무 캐줘\", \"따라와\", \"집 지어줘\").\n");
        sb.append("- For mine_block: put what the player said as block. The executor handles translation.\n");
        sb.append("- For smelt: put what to smelt as item. The executor handles translation.\n");
        sb.append("- For build_structure: type can be shelter/wall/tower/house. ONLY for build commands.\n");
        sb.append("- For build_structure without explicit coordinates, omit x/y/z and it will build in front of the companion.\n");
        sb.append("- For ride: mount nearby horse/pig/strider. args: {\"dismount\":true} to dismount.\n");
        sb.append("- For use_portal: travel to another dimension. args: {\"dimension\":\"the_nether\"/\"the_end\"/\"overworld\"}\n");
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

        return sb.toString();
    }

    private String buildUserContent(CompanionEntity companion, HotState hot, ColdContext cold, String message) {
        JsonObject content = new JsonObject();
        content.addProperty("player_message", message);
        content.add("state", hot.toJson());

        if (cold != null) {
            content.add("context", cold.toJson());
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
            truthJson.addProperty("lastSpeechText", truth.lastSpeechText());
            truthJson.addProperty("lastCompletedSkill", truth.lastCompletedSkill());
            truthJson.addProperty("lastCompletedSummary", truth.lastCompletedSummary());
            content.add("shared_truth", truthJson);
        }

        JsonObject plannerMemory = buildPlannerMemory(companion);
        if (plannerMemory.size() > 0) {
            content.add("planner_memory", plannerMemory);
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
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[PLANNER-V2] planner_memory capture failed: {}", e.getMessage());
        }
        return memory;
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
