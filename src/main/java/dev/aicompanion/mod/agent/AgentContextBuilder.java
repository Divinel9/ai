package dev.aicompanion.mod.agent;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.confidence.ConfidenceTracker;
import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityCombatBias;
import dev.aicompanion.mod.ai.personality.PersonalityDialogueStyle;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryContextProvider;
import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.relationship.RelationshipState;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * LLM에게 보낼 세계 상태(Context)를 JSON으로 조립합니다.
 *
 * 시스템 프롬프트와 별도로, 매 요청마다 현재 상태 스냅샷을 user 메시지에 포함시킵니다.
 * LLM은 이 정보를 바탕으로 어떤 도구를 쓸지 결정합니다.
 *
 * 포함 정보:
 * - 플레이어 메시지 + 기본 위치 정보
 * - perception: 주변 적/위험/엔티티/블록/시간/날씨
 * - companion_status: 동료 자신의 인벤토리 + 현재 상태(directive) + 체력
 * - player_inventory: 플레이어 인벤토리
 * - memory: 최근 6개 기억 이벤트
 * - relationship: 신뢰/친밀도/협력도
 * - last_result: 직전 대화/작업 결과 (있을 경우)
 */
public final class AgentContextBuilder {
    static final String KEY_CURRENT_EMOTION = "current_emotion";
    static final String KEY_EMOTION_HISTORY = "emotion_history";
    static final String KEY_EMOTION_STATS = "emotion_stats";
    static final String KEY_CONFIDENCE = "confidence";
    static final String KEY_MASTERY = "mastery_data";
    static final String KEY_NLU_PARSE_ACCURACY = "nlu_parse_accuracy";
    private final JsonObject extraContext = new JsonObject();

    private AgentContextBuilder() {}

    public static AgentContextBuilder context() {
        return new AgentContextBuilder();
    }

    public AgentContextBuilder withCurrentEmotion(EmotionState state) {
        EmotionState resolved = state == null ? EmotionState.CALM : state;
        this.extraContext.addProperty(KEY_CURRENT_EMOTION, resolved.name());
        return this;
    }

    public AgentContextBuilder withStringField(String key, String value) {
        if (key != null && !key.isBlank() && value != null) {
            this.extraContext.addProperty(key, value);
        }
        return this;
    }

    public AgentContextBuilder withObjectField(String key, JsonObject value) {
        if (key != null && !key.isBlank() && value != null) {
            this.extraContext.add(key, value.deepCopy());
        }
        return this;
    }

    public AgentContextBuilder withEmotionHistory(List<String> history) {
        JsonArray entries = new JsonArray();
        if (history != null) {
            history.stream()
                .filter(entry -> entry != null && !entry.isBlank())
                .forEach(entries::add);
        }
        this.extraContext.add(KEY_EMOTION_HISTORY, entries);
        return this;
    }

    public AgentContextBuilder withEmotionStats(Map<EmotionState, Float> stats) {
        JsonObject json = new JsonObject();
        if (stats != null) {
            stats.forEach((state, value) -> {
                EmotionState resolved = state == null ? EmotionState.CALM : state;
                json.addProperty(resolved.name(), value);
            });
        }
        this.extraContext.add(KEY_EMOTION_STATS, json);
        return this;
    }

    public AgentContextBuilder withConfidence(double confidence) {
        this.extraContext.addProperty(KEY_CONFIDENCE, confidence);
        return this;
    }

    public AgentContextBuilder withMasteryData(Map<String, Integer> mastery) {
        JsonObject json = new JsonObject();
        if (mastery != null) {
            mastery.forEach((key, value) -> {
                if (key != null && !key.isBlank() && value != null) {
                    json.addProperty(key, value);
                }
            });
        }
        this.extraContext.add(KEY_MASTERY, json);
        return this;
    }

    public AgentContextBuilder withNluParseAccuracy(double accuracy) {
        this.extraContext.addProperty(KEY_NLU_PARSE_ACCURACY, accuracy);
        return this;
    }

    public JsonObject toJsonObject() {
        return this.extraContext.deepCopy();
    }

    public String buildJson() {
        return toJsonObject().toString();
    }

    /**
     * 동료의 현재 세계 상태 + 플레이어 메시지를 합쳐서 LLM user 메시지를 만듭니다.
     *
     * @param companion    동료 엔티티
     * @param player       플레이어
     * @param playerMessage 플레이어 발화 원문
     * @param lastTaskResult 이전 세션의 마지막 결과 (null이면 포함 안 함)
     */
    public static String build(CompanionEntity companion, ServerPlayerEntity player,
                               String playerMessage, String lastTaskResult) {
        JsonObject root = new JsonObject();

        // ── 기본 정보 ──────────────────────────────────────────────────────────
        root.addProperty("player_name", player.getName().getString());
        root.addProperty("companion_name", companion.getDisplayName().getString());
        root.addProperty("player_message", playerMessage);
        root.addProperty("world_time_ticks", companion.getWorld().getTime());
        root.addProperty("time_of_day", timeOfDayLabel(companion.getWorld().getTime()));
        root.addProperty("companion_pos", companion.getBlockPos().toShortString());
        root.addProperty("player_pos", player.getBlockPos().toShortString());
        root.addProperty("distance_to_player",
            (int) companion.distanceTo(player));

        // ── 동료 현재 상태 ─────────────────────────────────────────────────────
        root.add("companion_status", buildCompanionStatus(companion));

        // ── 주변 인식 ──────────────────────────────────────────────────────────
        CompanionPerceptionSnapshot perceptionSnap = companion.getPerceptionSnapshot();
        if (perceptionSnap != null) {
            root.add("perception", buildPerception(perceptionSnap));
        }

        // ── 플레이어 인벤토리 ───────────────────────────────────────────────────
        root.add("player_inventory", buildInventory(player));

        // ── 기억 ───────────────────────────────────────────────────────────────
        root.add("memory", buildMemory(companion));

        // ── 기억 기반 전략 컨텍스트 (성공/실패 전략, 트렌드, 플레이어 선호) ──
        root.add("memory_context", MemoryContextProvider.buildMemoryContext(companion));

        // ── 관계 ───────────────────────────────────────────────────────────────
        RelationshipState relState = companion.getRelationshipState();
        if (relState != null) {
            root.add("relationship", buildRelationship(relState));
        }
        root.add("personality", buildPersonality(companion.getPersonalityType()));
        CompanionBehaviorSettings behaviorSettings = companion.getBehaviorSettings();
        if (behaviorSettings != null && behaviorSettings.getSocialStyle() != null) {
            root.addProperty("social_style", behaviorSettings.getSocialStyle().promptKey());
        }
        root.addProperty(KEY_CURRENT_EMOTION, getCurrentEmotionString(companion.getEmotionController()));
        root.addProperty(KEY_CONFIDENCE, getConfidenceValue(companion.getConfidenceTracker()));

        // ── 직전 결과 (있을 경우만) ────────────────────────────────────────────
        CompanionBehaviorSettings bsForResult = companion.getBehaviorSettings();
        RuntimeTaskResult latestRuntime = bsForResult != null
            ? bsForResult.getLatestVerifiedRuntimeResult().orElse(null) : null;
        var taskQueue = companion.getTaskQueue();
        CompanionTask lastTerminal = taskQueue != null
            ? taskQueue.lastTerminalTask().orElse(null) : null;
        String lastResult = resolveLastResult(lastTaskResult, latestRuntime, lastTerminal);
        if (!lastResult.isBlank()) {
            root.addProperty("last_result", lastResult);
        }
        appendLastActionContext(root, latestRuntime, lastTerminal);

        return root.toString();
    }

    /** 하위 호환: lastTaskResult 없이 호출 */
    public static String build(CompanionEntity companion, ServerPlayerEntity player, String playerMessage) {
        return build(companion, player, playerMessage, null);
    }

    // ── 동료 자체 상태 ─────────────────────────────────────────────────────────

    private static JsonObject buildCompanionStatus(CompanionEntity companion) {
        JsonObject json = new JsonObject();
        json.addProperty("health", (int) companion.getHealth());
        json.addProperty("max_health", (int) companion.getMaxHealth());
        json.addProperty("health_pct", Math.round(companion.getHealth() / companion.getMaxHealth() * 100));

        // 현재 directive (행동 상태)
        try {
            CompanionBehaviorSettings settings = companion.getBehaviorSettings();
            if (settings != null && settings.getCurrentDirective() != null) {
                json.addProperty("current_directive", settings.getCurrentDirective().name());
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.debug("Failed to read companion directive for agent context", exception);
        }

        // 동료 자신의 인벤토리
        json.add("companion_inventory", buildCompanionInventory(companion));

        return json;
    }

    private static JsonArray buildCompanionInventory(CompanionEntity companion) {
        JsonArray items = new JsonArray();
        try {
            var ic = companion.getInventoryController();
            if (ic == null) return items;
            Map<String, Integer> summary = ic.snapshotStoredItemCounts();
            for (Map.Entry<String, Integer> entry : summary.entrySet()) {
                JsonObject item = new JsonObject();
                item.addProperty("item", entry.getKey());
                item.addProperty("count", entry.getValue());
                items.add(item);
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.debug("Failed to build companion inventory for agent context", exception);
        }
        return items;
    }

    // ── 주변 인식 ──────────────────────────────────────────────────────────────

    private static JsonObject buildPerception(CompanionPerceptionSnapshot snap) {
        JsonObject json = new JsonObject();
        if (snap == null) return json;
        json.addProperty("nearby_hostile_count", snap.nearbyHostileCount());
        json.addProperty("nearby_passive_count", snap.nearbyPassiveCount());
        json.addProperty("nearby_hazard_blocks", snap.nearbyHazardBlocks());
        json.addProperty("companion_health", snap.companionHealth());
        json.addProperty("is_night", snap.isNight());
        json.addProperty("weather", snap.weather());
        json.addProperty("owner_distance", snap.ownerDistance());
        json.addProperty("is_dangerous",
            snap.nearbyHostileCount() > 0 || snap.nearbyHazardBlocks() > 0);

        JsonArray entities = new JsonArray();
        snap.nearbyEntities().forEach(entities::add);
        json.add("nearby_entities", entities);

        JsonArray blocks = new JsonArray();
        snap.nearbyInteractableBlocks().forEach(blocks::add);
        json.add("nearby_interactable_blocks", blocks);

        snap.nearestContainerPos().ifPresent(pos ->
            json.addProperty("nearest_container", pos.toShortString()));
        snap.nearestWorkstationPos().ifPresent(pos ->
            json.addProperty("nearest_workstation", pos.toShortString()));
        snap.nearestCropPos().ifPresent(pos ->
            json.addProperty("nearest_crop", pos.toShortString()));
        snap.nearestDroppedItemPos().ifPresent(pos ->
            json.addProperty("nearest_dropped_item", pos.toShortString()));

        return json;
    }

    // ── 플레이어 인벤토리 ──────────────────────────────────────────────────────

    private static JsonObject buildInventory(ServerPlayerEntity player) {
        JsonObject json = new JsonObject();
        JsonArray items = new JsonArray();
        PlayerInventory inv = player.getInventory();
        int emptySlots = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty()) {
                emptySlots++;
            } else {
                JsonObject item = new JsonObject();
                String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
                item.addProperty("item", itemId);
                item.addProperty("count", stack.getCount());
                items.add(item);
            }
        }
        json.add("items", items);
        json.addProperty("empty_slots", emptySlots);
        json.addProperty("is_full", emptySlots == 0);
        return json;
    }

    // ── 기억 ───────────────────────────────────────────────────────────────────

    private static JsonObject buildMemory(CompanionEntity companion) {
        JsonObject json = new JsonObject();
        JsonArray events = new JsonArray();
        try {
            companion.getMemorySystem().snapshot().stream()
                .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
                .limit(6)
                .forEach(e -> {
                    JsonObject ev = new JsonObject();
                    ev.addProperty("type", e.type().name());
                    ev.addProperty("summary", e.summary());
                    ev.addProperty("game_time", e.gameTime());
                    events.add(ev);
                });
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.debug("Failed to build memory events for agent context", exception);
        }
        json.add("recent_events", events);

        // POI 기억 (집/작업장 등 중요 위치)
        try {
            var pois = companion.getMemorySystem().snapshotPointsOfInterest();
            if (pois != null && !pois.isEmpty()) {
                JsonArray poiArray = new JsonArray();
                pois.stream().limit(5).forEach(poi -> {
                    JsonObject p = new JsonObject();
                    p.addProperty("label", poi.label());
                    p.addProperty("pos", poi.position().toShortString());
                    poiArray.add(p);
                });
                json.add("known_locations", poiArray);
            }
        } catch (Exception exception) {
            AiCompanionMod.LOGGER.debug("Failed to build POI memory for agent context", exception);
        }

        return json;
    }

    // ── 관계 ───────────────────────────────────────────────────────────────────

    private static JsonObject buildRelationship(RelationshipState state) {
        JsonObject json = new JsonObject();
        if (state == null) return json;
        json.addProperty("trust", state.trust());
        json.addProperty("familiarity", state.familiarity());
        json.addProperty("cooperation", state.cooperation());
        // 관계 수준 레이블 (LLM이 말투 조절에 활용)
        json.addProperty("relationship_level", relationshipLabel(state.trust(), state.familiarity()));
        return json;
    }

    private static JsonObject buildPersonality(PersonalityType type) {
        JsonObject json = new JsonObject();
        PersonalityType resolved = type;
        json.addProperty("type", resolved == null ? "unknown" : resolved.name().toLowerCase(Locale.ROOT));
        if (resolved != null) {
            json.addProperty("combat_style", new PersonalityCombatBias().getCombatStyle(resolved));
            json.addProperty("dialogue_hint", new PersonalityDialogueStyle().getDialogueHint(resolved).replace("personality:dialogue_hint=", ""));
        } else {
            json.addProperty("combat_style", "unknown");
            json.addProperty("dialogue_hint", "unknown");
        }
        return json;
    }

    static String getCurrentEmotionString(EmotionController controller) {
        EmotionState state = controller == null ? EmotionState.CALM : controller.getCurrent();
        return state.name().toLowerCase(Locale.ROOT);
    }

    static double getConfidenceValue(ConfidenceTracker tracker) {
        return tracker == null ? 0.5D : tracker.getConfidence();
    }

    // ── 유틸 ───────────────────────────────────────────────────────────────────

    private static String timeOfDayLabel(long ticks) {
        long dayTick = ticks % 24000;
        if (dayTick < 1000) return "새벽";
        if (dayTick < 6000) return "아침";
        if (dayTick < 12000) return "낮";
        if (dayTick < 13000) return "석양";
        if (dayTick < 18000) return "밤";
        return "한밤중";
    }

    private static String relationshipLabel(double trust, double familiarity) {
        double score = (trust + familiarity) / 2.0;
        if (score >= 80) return "친한_친구";
        if (score >= 50) return "친구";
        if (score >= 20) return "지인";
        return "초면";
    }

    static void appendLastActionContext(JsonObject root, RuntimeTaskResult result) {
        appendLastActionContext(root, result, null);
    }

    static void appendLastActionContext(JsonObject root, RuntimeTaskResult result, CompanionTask lastTask) {
        RuntimeTaskResult effectiveResult = effectiveLastActionResult(result, lastTask);
        String summary = resolveLastResult("", result, lastTask);
        if (root == null || summary.isBlank()) {
            return;
        }
        if (!root.has("last_result")) {
            root.addProperty("last_result", summary);
        }
        root.addProperty("last_action_result", summary);
        if (effectiveResult == null) {
            return;
        }
        root.addProperty("last_action_success", effectiveResult.success());
        root.addProperty("last_action_family", effectiveResult.actionFamily());
        root.addProperty("last_action_label", effectiveResult.actionLabel());
        root.addProperty("last_action_outcome_kind", effectiveResult.outcomeKind());
        root.addProperty("last_action_recorded_at", effectiveResult.recordedAtTick());
    }

    static String resolveLastResult(String explicitLastResult, RuntimeTaskResult result, CompanionTask lastTask) {
        if (lastTask != null && !lastTask.resultSummary().isBlank()) {
            return lastTask.resultSummary();
        }
        if (result != null && !result.detail().isBlank()) {
            return result.detail();
        }
        return explicitLastResult == null ? "" : explicitLastResult;
    }

    private static RuntimeTaskResult effectiveLastActionResult(RuntimeTaskResult result, CompanionTask lastTask) {
        if (result != null && !result.detail().isBlank()) {
            return result;
        }
        if (lastTask == null || lastTask.resultSummary().isBlank()) {
            return null;
        }
        boolean success = "COMPLETED".equals(lastTask.status().name());
        return new RuntimeTaskResult(
            lastTask.id(),
            lastTask.actionId(),
            success,
            lastTask.resultSummary(),
            lastTask.status().name().toLowerCase(Locale.ROOT),
            lastTask.updatedAt()
        );
    }
}
