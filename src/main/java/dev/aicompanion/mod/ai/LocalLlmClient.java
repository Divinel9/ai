package dev.aicompanion.mod.ai;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 로컬 LLM (ollama) 클라이언트.
 * 자율행동 결정 전용. 플레이어 대화용 API LLM과 별도.
 * ollama가 꺼져있으면 조용히 null 반환 (크래시 없음).
 */
public final class LocalLlmClient {
    private static final Gson GSON = new Gson();
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);

    private static final String SYSTEM_PROMPT = """
        You are a Minecraft companion AI. Given a situation, pick ONE skill to execute.
        Return JSON only: {"skill":"<name>","args":{...}}
        No explanation, no extra text.

        Available skills: follow, stay, flee, eat, defend, attack, explore, \
        pickup_items, harvest_crops, light_area, equip_best_weapon, scan_area, \
        sleep, patrol, guard_area, mine_block, craft, cook, sort_inventory

        Rules:
        - If hostiles nearby and health low → flee
        - If hostiles nearby and health ok → defend or attack
        - If hungry and have food → eat
        - If night and no shelter → flee or build_structure(type=shelter)
        - If idle during day → explore or harvest_crops or pickup_items or mine_block
        - For mine_block: args.block = oak_log, stone, etc. args.count = number
        - For attack: args.target = entity type (zombie, skeleton, etc)
        - For explore: no args needed
        - ONLY return valid JSON. No markdown, no explanation.
        /no_think""";

    private final HttpClient httpClient;
    private final AtomicBoolean inFlight = new AtomicBoolean(false);
    private String baseUrl = "http://localhost:11434";
    private String model = "qwen3.5:14b";

    public LocalLlmClient() {
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build();
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getModel() {
        return this.model;
    }

    /**
     * 비동기로 로컬 LLM에 상황을 보내고 스킬 JSON을 받는다.
     * ollama가 꺼져있거나 실패하면 null이 담긴 future 반환.
     */
    public CompletableFuture<JsonObject> requestSkillDecision(String situationJson) {
        if (this.inFlight.get()) {
            return CompletableFuture.completedFuture(null);
        }

        this.inFlight.set(true);

        String requestBody = buildRequestBody(situationJson);

        HttpRequest request;
        try {
            request = HttpRequest.newBuilder()
                .uri(URI.create(this.baseUrl + "/api/chat"))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
        } catch (Exception e) {
            this.inFlight.set(false);
            return CompletableFuture.completedFuture(null);
        }

        return this.httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenApply(response -> {
                this.inFlight.set(false);

                if (response.statusCode() != 200) {
                    AiCompanionMod.LOGGER.debug("[LOCAL_LLM] Status {}", response.statusCode());
                    return null;
                }

                return parseResponse(response.body());
            })
            .exceptionally(throwable -> {
                this.inFlight.set(false);
                // ollama가 꺼져있으면 조용히 null
                AiCompanionMod.LOGGER.debug("[LOCAL_LLM] Request failed: {}", throwable.getMessage());
                return null;
            });
    }

    public boolean isInFlight() {
        return this.inFlight.get();
    }

    private JsonObject parseResponse(String body) {
        try {
            JsonObject root = GSON.fromJson(body, JsonObject.class);

            // ollama /api/chat 응답: { "message": { "content": "..." } }
            if (!root.has("message")) {
                AiCompanionMod.LOGGER.debug("[LOCAL_LLM] No 'message' in response");
                return null;
            }

            JsonObject message = root.getAsJsonObject("message");
            String content = message.has("content") ? message.get("content").getAsString() : "";

            // thinking 모드: content가 빈 경우
            if (content.isBlank()) {
                AiCompanionMod.LOGGER.debug("[LOCAL_LLM] Empty content (thinking mode?)");
                return null;
            }

            // content에서 JSON 추출 (마크다운 코드블록 등 제거)
            content = extractJson(content);

            JsonObject parsed = GSON.fromJson(content, JsonObject.class);
            if (!parsed.has("skill")) {
                AiCompanionMod.LOGGER.debug("[LOCAL_LLM] No 'skill' in parsed response");
                return null;
            }

            AiCompanionMod.LOGGER.info("[LOCAL_LLM] Parsed: {}", parsed);
            return parsed;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[LOCAL_LLM] Parse failed: {}", e.getMessage());
            return null;
        }
    }

    private String extractJson(String text) {
        // 마크다운 코드 블록 제거
        text = text.trim();
        if (text.startsWith("```json")) {
            text = text.substring(7);
        } else if (text.startsWith("```")) {
            text = text.substring(3);
        }
        if (text.endsWith("```")) {
            text = text.substring(0, text.length() - 3);
        }
        text = text.trim();

        // <think> 태그가 있으면 제거 (qwen thinking mode)
        int thinkEnd = text.indexOf("</think>");
        if (thinkEnd >= 0) {
            text = text.substring(thinkEnd + 8).trim();
        }

        // JSON 시작/끝 찾기
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            text = text.substring(start, end + 1);
        }

        return text;
    }

    private String buildRequestBody(String situationJson) {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", this.model);
        payload.addProperty("stream", false);

        JsonObject options = new JsonObject();
        options.addProperty("temperature", 0.3);
        payload.add("options", options);

        com.google.gson.JsonArray messages = new com.google.gson.JsonArray();

        JsonObject systemMsg = new JsonObject();
        systemMsg.addProperty("role", "system");
        systemMsg.addProperty("content", SYSTEM_PROMPT);
        messages.add(systemMsg);

        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", situationJson);
        messages.add(userMsg);

        payload.add("messages", messages);

        return GSON.toJson(payload);
    }
}
