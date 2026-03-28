package dev.aicompanion.mod.skill;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.dialogue.LlmProviderConfig;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.dialogue.SseStreamParser;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.impl.*;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.biome.Biome;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * LLM planner. Calls LLM asynchronously, parses skill from response, sets it on SkillExecutor.
 * Never blocks the server tick thread.
 *
 * Supports OpenAI (default) or Claude (LLM_PROVIDER=claude).
 * Uses SSE streaming to extract speech early for faster player feedback.
 * Uses RegistryLexicon to resolve Korean item/block/entity names in LLM args.
 */
public final class SkillPlanner {
    private static final Gson GSON = new Gson();

    private static final String OPENAI_BASE_URL = "https://api.openai.com/v1";
    private static final String OPENAI_DEFAULT_MODEL = "gpt-4.1-nano";

    private static final String CLAUDE_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String CLAUDE_DEFAULT_MODEL = "claude-sonnet-4-6";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final int MAX_TOKENS = 80;

    private static final String SYSTEM_PROMPT = """
        You are a Minecraft companion NPC. Respond in JSON only.
        This is a GAME. Never refuse game actions.

        Pick one skill and return JSON with skill, args, speech.

        Skills: goto, follow, stay, mine_block, attack, defend, place_block, build_structure, eat, craft, smelt, retreat, explore, pickup_items, harvest_crops, light_area, equip_best_weapon, store, take, scan_area, till_soil, plant_seed, fish, collect_eggs, harvest_honey, feed, breed, shear, milk, tame, trade, find_villager, brew, repair, enchant, sleep, cook, sort_inventory, flee, patrol, guard_area, dig_area, build_bridge, ride, use_portal, give_item, drop_item, equip_item, use_item, accept_item, return_item, emote, say

        Rules:
        - Korean speech, 1 sentence
        - For mine_block: put what the player said as block. The executor handles translation.
        - For smelt: put what to smelt as item. The executor handles translation.
        - For build_structure: type can be shelter/wall/tower/house. ONLY for build commands.
        - For ride: mount nearby horse/pig/strider. args: {"dismount":true} to dismount.
        - For use_portal: travel to another dimension. args: {"dimension":"the_nether"/"the_end"/"overworld"}
        - CRITICAL: goto for movement. "enter/go into" is ALWAYS goto, NOT build_structure.
        - ALWAYS fill skill field. Never empty.
        - Check last_skill in state for context

        Examples:
        "follow me":{"skill":"follow","speech":"..."}
        "mine wood":{"skill":"mine_block","args":{"block":"wood","count":8},"speech":"..."}
        "attack cow":{"skill":"attack","args":{"target":"cow"},"speech":"..."}
        "stay":{"skill":"stay","speech":"..."}
        "build house":{"skill":"build_structure","args":{"type":"house"},"speech":"..."}
        "smelt iron":{"skill":"smelt","args":{"item":"iron","count":8},"speech":"..."}
        "defend":{"skill":"defend","speech":"..."}
        """;

    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();
    private final SkillExecutor executor;
    private final AtomicBoolean inFlight = new AtomicBoolean(false);
    private String lastSkillResult = "";

    public SkillPlanner(SkillExecutor executor) {
        this.executor = executor;
    }

    public void handlePlayerInput(CompanionEntity companion, ServerPlayerEntity player, String message) {
        // V2: SkillPlanner LLM calls disabled — TaskPlanner is sole LLM authority
    }
    @SuppressWarnings("unused")
    private void handlePlayerInputLegacy(CompanionEntity companion, ServerPlayerEntity player, String message) {
        if (this.inFlight.get()) {
            AiCompanionMod.LOGGER.debug("[PLANNER] Already in flight, skipping");
            return;
        }

        this.executor.interrupt("player_command");

        LlmProviderConfig providerConfig = LlmProviderConfig.load();
        boolean useClaude = providerConfig.isClaude();

        String apiKey;
        if (useClaude) {
            apiKey = resolveApiKey("ANTHROPIC_API_KEY");
        } else {
            apiKey = resolveApiKey("OPENAI_API_KEY");
        }

        if (apiKey == null || apiKey.isBlank()) {
            AiCompanionMod.LOGGER.warn("[PLANNER] {} not set", useClaude ? "ANTHROPIC_API_KEY" : "OPENAI_API_KEY");
            player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> API key missing."), false);
            return;
        }

        String stateJson = buildStateJson(companion, player, message);
        this.inFlight.set(true);
        AiCompanionMod.LOGGER.info("[PLANNER] Sending to LLM ({}): {}", useClaude ? "claude" : "openai", message);

        if (useClaude) {
            sendClaudeStreaming(companion, player, stateJson, apiKey);
        } else {
            sendOpenAiStreaming(companion, player, stateJson, apiKey);
        }
    }

    public void replan(CompanionEntity companion, SkillResult result) {
        // V2: SkillPlanner LLM calls disabled — TaskPlanner is sole LLM authority
    }

    // ── OpenAI ──────────────────────────────────────────────────────────────

    private void sendOpenAiStreaming(CompanionEntity companion, ServerPlayerEntity player,
                                     String stateJson, String apiKey) {
        String model = envOrDefault("OPENAI_MODEL", OPENAI_DEFAULT_MODEL);
        String requestBody = buildOpenAiRequestBody(stateJson, model, true);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(OPENAI_BASE_URL + "/chat/completions"))
            .timeout(REQUEST_TIMEOUT)
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build();

        AtomicBoolean speechSent = new AtomicBoolean(false);

        this.httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
            .whenComplete((response, throwable) -> {
                this.inFlight.set(false);
                if (throwable != null) {
                    AiCompanionMod.LOGGER.warn("[PLANNER] OpenAI streaming failed", throwable);
                    sendErrorChat(companion, player);
                    return;
                }
                if (response.statusCode() != 200) {
                    AiCompanionMod.LOGGER.warn("[PLANNER] OpenAI streaming status={}", response.statusCode());
                    sendOpenAiNonStreaming(companion, player, stateJson, apiKey);
                    return;
                }

                Optional<String> content = SseStreamParser.parseOpenAiStream(
                    response.body(),
                    null /* early speech disabled — full speech sent after parse */
                );
                handleStreamedContent(companion, player, content, speechSent.get());
            });
    }

    private void sendOpenAiNonStreaming(CompanionEntity companion, ServerPlayerEntity player,
                                        String stateJson, String apiKey) {
        String model = envOrDefault("OPENAI_MODEL", OPENAI_DEFAULT_MODEL);
        String requestBody = buildOpenAiRequestBody(stateJson, model, false);

        this.inFlight.set(true);
        this.httpClient.sendAsync(
            HttpRequest.newBuilder()
                .uri(URI.create(OPENAI_BASE_URL + "/chat/completions"))
                .timeout(REQUEST_TIMEOUT)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        ).whenComplete((response, throwable) -> {
            this.inFlight.set(false);
            if (throwable != null || response.statusCode() != 200) {
                AiCompanionMod.LOGGER.warn("[PLANNER] OpenAI non-streaming failed");
                sendErrorChat(companion, player);
                return;
            }
            player.getServer().execute(() -> {
                try {
                    JsonObject root = GSON.fromJson(response.body(), JsonObject.class);
                    JsonArray choices = root.getAsJsonArray("choices");
                    if (choices != null && !choices.isEmpty()) {
                        String content = choices.get(0).getAsJsonObject()
                            .getAsJsonObject("message").get("content").getAsString();
                        processContentJson(companion, player, content, false);
                    }
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.warn("[PLANNER] Parse failed", e);
                    sendParseErrorChat(companion, player);
                }
            });
        });
    }

    // ── Claude ──────────────────────────────────────────────────────────────

    private void sendClaudeStreaming(CompanionEntity companion, ServerPlayerEntity player,
                                     String stateJson, String apiKey) {
        String model = envOrDefault("ANTHROPIC_MODEL", CLAUDE_DEFAULT_MODEL);
        String requestBody = buildClaudeRequestBody(stateJson, model, true);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(CLAUDE_API_URL))
            .timeout(REQUEST_TIMEOUT)
            .header("x-api-key", apiKey)
            .header("anthropic-version", ANTHROPIC_VERSION)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build();

        AtomicBoolean speechSent = new AtomicBoolean(false);

        this.httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
            .whenComplete((response, throwable) -> {
                this.inFlight.set(false);
                if (throwable != null) {
                    AiCompanionMod.LOGGER.warn("[PLANNER] Claude streaming failed", throwable);
                    sendErrorChat(companion, player);
                    return;
                }
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    AiCompanionMod.LOGGER.warn("[PLANNER] Claude streaming status={}", response.statusCode());
                    sendClaudeNonStreaming(companion, player, stateJson, apiKey);
                    return;
                }

                Optional<String> content = SseStreamParser.parseClaudeStream(
                    response.body(),
                    null /* early speech disabled — full speech sent after parse */
                );
                handleStreamedContent(companion, player, content, speechSent.get());
            });
    }

    private void sendClaudeNonStreaming(CompanionEntity companion, ServerPlayerEntity player,
                                        String stateJson, String apiKey) {
        String model = envOrDefault("ANTHROPIC_MODEL", CLAUDE_DEFAULT_MODEL);
        String requestBody = buildClaudeRequestBody(stateJson, model, false);

        this.inFlight.set(true);
        this.httpClient.sendAsync(
            HttpRequest.newBuilder()
                .uri(URI.create(CLAUDE_API_URL))
                .timeout(REQUEST_TIMEOUT)
                .header("x-api-key", apiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        ).whenComplete((response, throwable) -> {
            this.inFlight.set(false);
            if (throwable != null || response.statusCode() < 200 || response.statusCode() >= 300) {
                AiCompanionMod.LOGGER.warn("[PLANNER] Claude non-streaming failed");
                sendErrorChat(companion, player);
                return;
            }
            player.getServer().execute(() -> {
                try {
                    JsonObject root = GSON.fromJson(response.body(), JsonObject.class);
                    JsonArray contentArray = root.getAsJsonArray("content");
                    if (contentArray != null) {
                        for (var element : contentArray) {
                            if (!element.isJsonObject()) continue;
                            JsonObject item = element.getAsJsonObject();
                            if ("text".equals(getStr(item, "type")) && item.has("text")) {
                                processContentJson(companion, player, item.get("text").getAsString(), false);
                                return;
                            }
                        }
                    }
                    AiCompanionMod.LOGGER.warn("[PLANNER] No text in Claude response");
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.warn("[PLANNER] Parse failed", e);
                    sendParseErrorChat(companion, player);
                }
            });
        });
    }

    // ── Shared Response Handling ─────────────────────────────────────────────

    private void deliverEarlySpeech(CompanionEntity companion, ServerPlayerEntity player,
                                    String speech, AtomicBoolean speechSent) {
        if (speechSent.compareAndSet(false, true) && !speech.isBlank()) {
            player.getServer().execute(() ->
                player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + speech), false)
            );
        }
    }

    private void handleStreamedContent(CompanionEntity companion, ServerPlayerEntity player,
                                        Optional<String> content, boolean speechAlreadySent) {
        if (content.isEmpty()) {
            AiCompanionMod.LOGGER.warn("[PLANNER] Streaming produced no content");
            sendErrorChat(companion, player);
            return;
        }
        player.getServer().execute(() -> {
            try {
                processContentJson(companion, player, content.get(), speechAlreadySent);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("[PLANNER] Failed to process streamed response", e);
                sendParseErrorChat(companion, player);
            }
        });
    }

    private void processContentJson(CompanionEntity companion, ServerPlayerEntity player,
                                     String contentJson, boolean speechAlreadySent) {
        AiCompanionMod.LOGGER.info("[PLANNER] Content: {}",
            contentJson.length() > 200 ? contentJson.substring(0, 200) : contentJson);

        String cleaned = stripCodeFences(contentJson);
        JsonObject parsed = GSON.fromJson(cleaned, JsonObject.class);

        String skillName = getStr(parsed, "skill");
        String speech = getStr(parsed, "speech");
        JsonObject args = parsed.has("args") && parsed.get("args").isJsonObject()
            ? parsed.getAsJsonObject("args") : new JsonObject();

        AiCompanionMod.LOGGER.info("[PLANNER] Parsed: skill={}, speech={}, args={}", skillName, speech, args);

        if (!speechAlreadySent && !speech.isBlank()) {
            player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + speech), false);
        }

        // Resolve Korean/English names to canonical Minecraft IDs via RegistryLexicon
        resolveArgsNames(args);

        Skill skill = createSkill(skillName, args, companion);
        if (skill != null) {
            this.executor.setSkill(skill);
            AiCompanionMod.LOGGER.info("[PLANNER] Skill set: {}", skill.name());
        } else if (!"say".equals(skillName) && !"report_status".equals(skillName) && !"check_inventory".equals(skillName)) {
            AiCompanionMod.LOGGER.warn("[PLANNER] Unknown skill: {}", skillName);
        }
    }

    // ── RegistryLexicon Integration ─────────────────────────────────────────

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
        String lower = raw.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("_")) return; // underscore = likely valid Minecraft ID, skip resolution
        String resolved = RegistryLexicon.resolveAny(raw);
        if (!resolved.isEmpty() && !resolved.equals(raw)) {
            AiCompanionMod.LOGGER.debug("[PLANNER] Resolved '{}' -> '{}' ({})", raw, resolved, fieldName);
            args.addProperty(fieldName, resolved);
        }
    }

    // ── Request Body Builders ───────────────────────────────────────────────

    private String buildOpenAiRequestBody(String stateJson, String model, boolean stream) {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("temperature", 0.3);
        payload.addProperty("max_completion_tokens", MAX_TOKENS);
        if (stream) payload.addProperty("stream", true);

        JsonObject responseFormat = new JsonObject();
        responseFormat.addProperty("type", "json_object");
        payload.add("response_format", responseFormat);

        JsonArray messages = new JsonArray();
        JsonObject systemMsg = new JsonObject();
        systemMsg.addProperty("role", "system");
        systemMsg.addProperty("content", SYSTEM_PROMPT);
        messages.add(systemMsg);
        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", stateJson);
        messages.add(userMsg);

        payload.add("messages", messages);
        return GSON.toJson(payload);
    }

    private String buildClaudeRequestBody(String stateJson, String model, boolean stream) {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("max_tokens", MAX_TOKENS);
        if (stream) payload.addProperty("stream", true);

        // Claude: system prompt is a top-level parameter, not in messages
        payload.addProperty("system", SYSTEM_PROMPT);

        JsonArray messages = new JsonArray();
        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", stateJson);
        messages.add(userMsg);

        payload.add("messages", messages);
        return GSON.toJson(payload);
    }

    // ── Skill Creation ──────────────────────────────────────────────────────

    private Skill createSkill(String skillName, JsonObject args, CompanionEntity companion) {
        return switch (skillName) {
            case "goto" -> {
                int x = args.has("x") ? args.get("x").getAsInt() : companion.getBlockPos().getX();
                int y = args.has("y") ? args.get("y").getAsInt() : companion.getBlockPos().getY();
                int z = args.has("z") ? args.get("z").getAsInt() : companion.getBlockPos().getZ();
                yield new GotoSkill(x, y, z);
            }
            case "follow" -> new FollowSkill();
            case "mine_block" -> {
                String block = args.has("block") ? args.get("block").getAsString() : "oak_log";
                int count = args.has("count") ? args.get("count").getAsInt() : 8;
                yield new MineBlockSkill(block, count);
            }
            case "attack" -> {
                String target = args.has("target") ? args.get("target").getAsString() : "hostile";
                yield new AttackSkill(target);
            }
            case "place_block" -> {
                String block = args.has("block") ? args.get("block").getAsString() : "cobblestone";
                int x = args.has("x") ? args.get("x").getAsInt() : companion.getBlockPos().getX();
                int y = args.has("y") ? args.get("y").getAsInt() : companion.getBlockPos().getY() + 1;
                int z = args.has("z") ? args.get("z").getAsInt() : companion.getBlockPos().getZ();
                yield new PlaceBlockSkill(block, x, y, z);
            }
            case "stay" -> new StaySkill();
            case "smelt" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                int count = args.has("count") ? args.get("count").getAsInt() : 8;
                yield new SmeltSkill(item, count);
            }
            case "defend" -> new DefendSkill();
            case "build_structure" -> {
                String type = args.has("type") ? args.get("type").getAsString() : "shelter";
                BlockPos origin = new BlockPos(
                    args.has("x") ? args.get("x").getAsInt() : companion.getBlockPos().getX() + 2,
                    args.has("y") ? args.get("y").getAsInt() : companion.getBlockPos().getY(),
                    args.has("z") ? args.get("z").getAsInt() : companion.getBlockPos().getZ() + 2
                );
                yield new BuildStructureSkill(type, origin);
            }
            case "harvest_crops" -> new HarvestCropsSkill();
            case "light_area" -> new LightAreaSkill();
            case "equip_best_weapon" -> new EquipBestWeaponSkill();
            case "store" -> new StoreSkill();
            case "take" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                yield new TakeSkill(item);
            }
            case "say", "report_status", "check_inventory" -> null;
            case "scan_area" -> new ScanAreaSkill(args.has("radius") ? args.get("radius").getAsInt() : 16);
            case "retreat" -> new GotoSkill(
                companion.getBlockPos().getX() + (companion.getRandom().nextInt(10) - 5),
                companion.getBlockPos().getY(),
                companion.getBlockPos().getZ() + (companion.getRandom().nextInt(10) - 5)
            );
            case "explore" -> new ExploreSkill(companion,
                args.has("direction") ? args.get("direction").getAsString() : "");
            case "eat" -> new EatSkill();
            case "craft" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                int count = args.has("count") ? args.get("count").getAsInt() : 1;
                yield new CraftSkill(item, count);
            }
            case "pickup_items" -> new PickupItemsSkill();
            case "till_soil" -> new TillSoilSkill();
            case "plant_seed" -> new PlantSeedSkill();
            case "fish" -> new FishSkill();
            case "collect_eggs" -> new CollectEggsSkill();
            case "harvest_honey" -> new HarvestHoneySkill();
            case "feed" -> new FeedSkill();
            case "breed" -> new BreedSkill();
            case "shear" -> new ShearSkill();
            case "milk" -> new MilkSkill();
            case "tame" -> new TameSkill();
            case "trade" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                int count = args.has("count") ? args.get("count").getAsInt() : 1;
                yield new TradeSkill(item, count);
            }
            case "find_villager" -> {
                String profession = args.has("profession") ? args.get("profession").getAsString() : "";
                yield new FindVillagerSkill(profession);
            }
            case "brew" -> {
                String potion = args.has("potion") ? args.get("potion").getAsString() : "healing";
                yield new BrewSkill(potion);
            }
            case "repair" -> new RepairSkill();
            case "enchant" -> new EnchantSkill();
            case "sleep" -> new SleepSkill();
            case "cook" -> {
                String food = args.has("food") ? args.get("food").getAsString() : "";
                yield new CookSkill(food);
            }
            case "sort_inventory" -> new SortInventorySkill();
            case "flee" -> new FleeSkill();
            case "patrol" -> {
                int radius = args.has("radius") ? args.get("radius").getAsInt() : 16;
                yield new PatrolSkill(companion.getBlockPos(), radius);
            }
            case "guard_area" -> {
                int radius = args.has("radius") ? args.get("radius").getAsInt() : 8;
                yield new GuardAreaSkill(companion.getBlockPos(), radius);
            }
            case "dig_area" -> new DigAreaSkill();
            case "build_bridge" -> new BuildBridgeSkill();
            case "ride" -> {
                boolean dismount = args.has("dismount") && args.get("dismount").getAsBoolean();
                yield new RideSkill(dismount);
            }
            case "use_portal" -> {
                String dimension = args.has("dimension") ? args.get("dimension").getAsString() : "";
                yield new UsePortalSkill(dimension);
            }
            case "give_item" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                int count = args.has("count") ? args.get("count").getAsInt() : 1;
                yield new GiveItemSkill(item, count);
            }
            case "drop_item" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                int count = args.has("count") ? args.get("count").getAsInt() : 1;
                yield new DropItemSkill(item, count);
            }
            case "equip_item" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                yield new EquipItemSkill(item);
            }
            case "use_item" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                yield new UseItemSkill(item);
            }
            case "accept_item" -> new AcceptItemSkill();
            case "return_item" -> {
                String item = args.has("item") ? args.get("item").getAsString() : "";
                int count = args.has("count") ? args.get("count").getAsInt() : 1;
                yield new ReturnItemSkill(item, count);
            }
            case "emote" -> {
                String emoteName = args.has("emote") ? args.get("emote").getAsString() : "wave";
                yield new EmoteSkill(emoteName);
            }
            default -> {
                AiCompanionMod.LOGGER.info("[PLANNER] Skill '{}' not yet implemented", skillName);
                yield null;
            }
        };
    }

    // ── State Builder ───────────────────────────────────────────────────────

    private String buildStateJson(CompanionEntity companion, ServerPlayerEntity player, String message) {
        JsonObject state = new JsonObject();
        state.addProperty("player_message", message);
        state.addProperty("player_name", player.getName().getString());

        BlockPos pos = companion.getBlockPos();
        state.addProperty("pos", pos.getX() + "," + pos.getY() + "," + pos.getZ());
        state.addProperty("health", (int) companion.getHealth() + "/" + (int) companion.getMaxHealth());
        state.addProperty("current_skill", this.executor.currentSkillName());
        if (!this.lastSkillResult.isBlank()) {
            state.addProperty("last_skill", this.lastSkillResult);
        }

        try {
            var inv = companion.getInventoryController();
            if (inv != null) {
                var counts = inv.snapshotStoredItemCounts();
                if (!counts.isEmpty()) {
                    List<String> itemList = new ArrayList<>();
                    int foodCount = 0;
                    for (var entry : counts.entrySet()) {
                        itemList.add(entry.getKey() + ":" + entry.getValue());
                        String key = entry.getKey().toLowerCase();
                        if (key.contains("cooked") || key.contains("bread") || key.contains("apple")
                            || key.contains("carrot") || key.contains("potato") || key.contains("stew")
                            || key.contains("melon") || key.contains("cookie") || key.contains("pie")) {
                            foodCount += entry.getValue();
                        }
                    }
                    state.addProperty("inventory", String.join(",", itemList));
                    state.addProperty("food_count", foodCount);
                }
                state.addProperty("free_slots", inv.estimatedFreeCapacity());
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SkillPlanner] Swallowed exception", ignored);
        }

        try {
            var snap = companion.getPerceptionSnapshot();
            if (snap != null) {
                state.addProperty("hunger", snap.companionFoodLevel());
                state.addProperty("weather", snap.weather());
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SkillPlanner] Swallowed exception", ignored);
        }

        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            List<String> nearby = new ArrayList<>();
            Box box = companion.getBoundingBox().expand(12.0);
            for (LivingEntity entity : serverWorld.getEntitiesByClass(LivingEntity.class, box,
                    e -> e.isAlive() && e != companion && !(e instanceof ServerPlayerEntity))) {
                String id = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
                int dist = (int) companion.distanceTo(entity);
                nearby.add(id + "(d=" + dist + ")");
                if (nearby.size() >= 5) break;
            }
            state.addProperty("nearby_entities", String.join(",", nearby));

            long timeOfDay = serverWorld.getTimeOfDay() % 24000;
            state.addProperty("time", timeOfDay < 12000 ? "day" : "night");

            try {
                RegistryEntry<Biome> biomeEntry = serverWorld.getBiome(pos);
                biomeEntry.getKey().ifPresent(key ->
                    state.addProperty("biome", key.getValue().getPath()));
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[SkillPlanner] Swallowed exception", ignored);
            }

            try {
                List<String> nearbyBlocks = new ArrayList<>();
                int scanRadius = 12;
                int verticalRadius = 4;
                for (BlockPos bp : BlockPos.iterateOutwards(pos, scanRadius, verticalRadius, scanRadius)) {
                    if (nearbyBlocks.size() >= 8) break;
                    if (!serverWorld.isChunkLoaded(bp.getX() >> 4, bp.getZ() >> 4)) continue;
                    BlockState bs = serverWorld.getBlockState(bp);
                    if (bs.isAir()) continue;
                    Block block = bs.getBlock();
                    boolean notable = block instanceof DoorBlock
                        || block instanceof ChestBlock
                        || block == Blocks.CRAFTING_TABLE || block == Blocks.FURNACE
                        || block == Blocks.BLAST_FURNACE || block == Blocks.SMOKER
                        || block == Blocks.ANVIL || block == Blocks.ENCHANTING_TABLE
                        || block == Blocks.BARREL || block instanceof BedBlock
                        || block == Blocks.CAMPFIRE;
                    if (notable) {
                        String blockId = Registries.BLOCK.getId(block).getPath();
                        int dist = (int) Math.round(Math.sqrt(pos.getSquaredDistance(bp)));
                        nearbyBlocks.add(blockId + "(d=" + dist + ",pos=" + bp.getX() + "," + bp.getY() + "," + bp.getZ() + ")");
                    }
                }
                if (!nearbyBlocks.isEmpty()) {
                    state.addProperty("nearby_blocks", String.join(",", nearbyBlocks));
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[SkillPlanner] Swallowed exception", ignored);
            }
        }

        return GSON.toJson(state);
    }

    // ── Utilities ───────────────────────────────────────────────────────────

    private static String resolveApiKey(String envKey) {
        String value = System.getenv(envKey);
        if (value != null && !value.isBlank()) return value.trim();
        String propKey = envKey.toLowerCase().replace('_', '.');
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

    private void sendErrorChat(CompanionEntity companion, ServerPlayerEntity player) {
        player.getServer().execute(() ->
            player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> ..."), false)
        );
    }

    private void sendParseErrorChat(CompanionEntity companion, ServerPlayerEntity player) {
        player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> ???"), false);
    }
}
