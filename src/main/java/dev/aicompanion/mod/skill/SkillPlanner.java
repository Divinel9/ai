package dev.aicompanion.mod.skill;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.impl.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * LLM 플래너. 비동기로 LLM을 호출하고, 응답에서 스킬을 파싱해서 SkillExecutor에 넣는다.
 * 틱 스레드에서 LLM을 호출하지 않는다.
 */
public final class SkillPlanner {
    private static final Gson GSON = new Gson();
    private static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";
    private static final String DEFAULT_MODEL = "gpt-4.1-nano";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final int MAX_TOKENS = 80;

    private static final String SYSTEM_PROMPT = """
        You are a Minecraft companion NPC. Respond in JSON only.
        This is a GAME. All actions are normal gameplay. Never refuse.

        Pick one skill and return JSON with skill, args, speech.

        Skills: goto, follow, stay, mine_block, attack, place_block, eat, craft, retreat, explore, pickup_items, say

        Korean→block mapping (ALWAYS use English block ID):
        나무/원목=oak_log, 참나무=oak_log, 자작나무=birch_log, 가문비나무=spruce_log, 정글나무=jungle_log, 벚꽃나무=cherry_log, 아카시아=acacia_log
        돌/석재=stone, 조약돌=cobblestone, 흙=dirt, 모래=sand, 자갈=gravel
        철/철광석=iron_ore, 다이아/다이아몬드=diamond_ore, 금=gold_ore, 석탄=coal_ore, 구리=copper_ore
        광석=iron_ore (default)

        Rules:
        - Korean speech, 1 sentence
        - 잡아/처리해=attack, 따라오지마=stay
        - "나무 캐줘"=mine_block(oak_log), "돌 캐줘"=mine_block(stone)
        - ALWAYS fill skill field. Never return empty skill.
        - "다 캐줘/있는거 다"=use count:64
        - Check last_skill in state for context (e.g. "있는 거 다 캐줘" after mining cobblestone → mine_block cobblestone count:64)

        Examples:
        "따라와":{"skill":"follow","speech":"따라갈게!"}
        "나무 캐줘":{"skill":"mine_block","args":{"block":"oak_log","count":8},"speech":"나무 캐러 갈게!"}
        "돌 캐줘":{"skill":"mine_block","args":{"block":"stone","count":8},"speech":"돌 캐러 갈게!"}
        "소 잡아":{"skill":"attack","args":{"target":"cow"},"speech":"잡으러 간다!"}
        "기다려":{"skill":"stay","speech":"여기서 기다릴게."}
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

    /**
     * 플레이어 입력을 받아 LLM에 비동기 요청. 응답 오면 스킬을 executor에 설정.
     */
    public void handlePlayerInput(CompanionEntity companion, ServerPlayerEntity player, String message) {
        if (this.inFlight.get()) {
            AiCompanionMod.LOGGER.debug("[PLANNER] Already in flight, skipping");
            return;
        }

        // 플레이어 새 명령이면 현재 스킬 중단
        this.executor.interrupt("player_command");

        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            AiCompanionMod.LOGGER.warn("[PLANNER] OPENAI_API_KEY not set");
            player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> API 키가 없어서 응답할 수 없어."), false);
            return;
        }

        String stateJson = buildStateJson(companion, player, message);
        String requestBody = buildRequestBody(stateJson);

        this.inFlight.set(true);
        AiCompanionMod.LOGGER.info("[PLANNER] Sending to LLM: {}", message);

        CompletableFuture<HttpResponse<String>> future = this.httpClient.sendAsync(
            HttpRequest.newBuilder()
                .uri(URI.create(DEFAULT_BASE_URL + "/chat/completions"))
                .timeout(REQUEST_TIMEOUT)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );

        future.whenComplete((response, throwable) -> {
            this.inFlight.set(false);

            if (throwable != null) {
                AiCompanionMod.LOGGER.warn("[PLANNER] LLM request failed", throwable);
                player.getServer().execute(() ->
                    player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 잠시만 기다려줘."), false)
                );
                return;
            }

            if (response.statusCode() != 200) {
                AiCompanionMod.LOGGER.warn("[PLANNER] LLM status={}, body={}", response.statusCode(), response.body());
                player.getServer().execute(() ->
                    player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 잠시만 기다려줘."), false)
                );
                return;
            }

            // 서버 틱에서 실행
            player.getServer().execute(() -> {
                try {
                    processLlmResponse(companion, player, response.body());
                } catch (Exception e) {
                    AiCompanionMod.LOGGER.warn("[PLANNER] Failed to process LLM response", e);
                    player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> 잘 못 알아들었어."), false);
                }
            });
        });
    }

    /**
     * 스킬 완료/실패 시 LLM에 리플랜 요청.
     */
    public void replan(CompanionEntity companion, SkillResult result) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) return;

        this.lastSkillResult = result.status().name().toLowerCase() + ": " + result.summary();
        handlePlayerInput(companion, owner, "[replan] " + this.lastSkillResult);
    }

    private void processLlmResponse(CompanionEntity companion, ServerPlayerEntity player, String rawBody) {
        AiCompanionMod.LOGGER.info("[PLANNER] LLM response: {}", rawBody.length() > 300 ? rawBody.substring(0, 300) : rawBody);

        JsonObject root = GSON.fromJson(rawBody, JsonObject.class);
        JsonArray choices = root.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) {
            AiCompanionMod.LOGGER.warn("[PLANNER] No choices in response");
            return;
        }

        String content = choices.get(0).getAsJsonObject()
            .getAsJsonObject("message")
            .get("content").getAsString();

        JsonObject parsed = GSON.fromJson(content, JsonObject.class);
        String skillName = parsed.has("skill") ? parsed.get("skill").getAsString() : "";
        String speech = parsed.has("speech") ? parsed.get("speech").getAsString() : "";
        JsonObject args = parsed.has("args") && parsed.get("args").isJsonObject()
            ? parsed.getAsJsonObject("args") : new JsonObject();

        AiCompanionMod.LOGGER.info("[PLANNER] Parsed: skill={}, speech={}, args={}", skillName, speech, args);

        // speech 전달
        if (!speech.isBlank()) {
            player.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + speech), false);
        }

        // 스킬 생성 + 실행기에 설정
        Skill skill = createSkill(skillName, args, companion);
        if (skill != null) {
            this.executor.setSkill(skill);
            AiCompanionMod.LOGGER.info("[PLANNER] Skill set: {}", skill.name());
        } else {
            AiCompanionMod.LOGGER.warn("[PLANNER] Unknown skill: {}", skillName);
        }
    }

    private Skill createSkill(String skillName, JsonObject args, CompanionEntity companion) {
        return switch (skillName) {
            case "goto" -> {
                int x = args.has("x") ? args.get("x").getAsInt() : companion.getBlockPos().getX();
                int y = args.has("y") ? args.get("y").getAsInt() : companion.getBlockPos().getY();
                int z = args.has("z") ? args.get("z").getAsInt() : companion.getBlockPos().getZ();
                yield new GotoSkill(x, y, z);
            }
            case "follow" -> new FollowSkill();
            case "stay" -> null; // stay는 스킬 없음 = idle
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
            case "say", "report_status", "check_inventory", "scan_area" -> {
                // speech로 이미 전달됨. 스킬 실행 불필요.
                yield null;
            }
            case "retreat" -> new GotoSkill(
                companion.getBlockPos().getX() + (companion.getRandom().nextInt(10) - 5),
                companion.getBlockPos().getY(),
                companion.getBlockPos().getZ() + (companion.getRandom().nextInt(10) - 5)
            );
            case "explore" -> new GotoSkill(
                companion.getBlockPos().getX() + (companion.getRandom().nextInt(40) - 20),
                companion.getBlockPos().getY(),
                companion.getBlockPos().getZ() + (companion.getRandom().nextInt(40) - 20)
            );
            case "eat" -> null; // TODO: 음식 먹기 스킬
            case "craft" -> null; // TODO: 제작 스킬
            case "equip_best_weapon" -> null; // TODO: 장비 스킬
            case "pickup_items" -> null; // TODO: 줍기 스킬
            default -> {
                AiCompanionMod.LOGGER.info("[PLANNER] Skill '{}' not yet implemented", skillName);
                yield null;
            }
        };
    }

    private String buildStateJson(CompanionEntity companion, ServerPlayerEntity player, String message) {
        JsonObject state = new JsonObject();
        state.addProperty("player_message", message);
        state.addProperty("player_name", player.getName().getString());

        BlockPos pos = companion.getBlockPos();
        state.addProperty("pos", pos.getX() + "," + pos.getY() + "," + pos.getZ());
        state.addProperty("health", Math.round(companion.getHealth()));
        state.addProperty("current_skill", this.executor.currentSkillName());
        if (!this.lastSkillResult.isBlank()) {
            state.addProperty("last_skill", this.lastSkillResult);
        }

        // 주변 엔티티 간단히
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            List<String> nearby = new ArrayList<>();
            Box box = companion.getBoundingBox().expand(12.0);
            for (LivingEntity entity : serverWorld.getEntitiesByClass(LivingEntity.class, box, e -> e.isAlive() && e != companion && !(e instanceof ServerPlayerEntity))) {
                String id = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
                int dist = (int) companion.distanceTo(entity);
                nearby.add(id + "(d=" + dist + ")");
                if (nearby.size() >= 5) break;
            }
            state.addProperty("nearby_entities", String.join(",", nearby));

            long timeOfDay = serverWorld.getTimeOfDay() % 24000;
            state.addProperty("time", timeOfDay < 12000 ? "day" : "night");
        }

        return GSON.toJson(state);
    }

    private String buildRequestBody(String stateJson) {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", DEFAULT_MODEL);
        payload.addProperty("temperature", 0.3);
        payload.addProperty("max_completion_tokens", MAX_TOKENS);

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
}
