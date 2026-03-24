package dev.aicompanion.mod.agent.tool;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.impl.*;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 사용 가능한 모든 도구를 등록하고 관리합니다.
 *
 * LLM API 요청 시 buildClaudeToolsSchema() 또는 buildOpenAiToolsSchema() 를 호출하여
 * 각 API 형식에 맞는 도구 목록을 얻을 수 있습니다.
 */
public final class ToolRegistry {

    private final Map<String, ActionTool> tools = new LinkedHashMap<>();

    public static ToolRegistry createDefault() {
        ToolRegistry registry = new ToolRegistry();

        // --- 이동 ---
        registry.register(MoveToTool.create());
        registry.register(FollowPlayerTool.create());
        registry.register(StopMovingTool.create());

        // --- 블록 조작 ---
        registry.register(FindBlockTool.create());
        registry.register(BreakBlockTool.create());
        registry.register(PlaceBlockTool.create());

        // --- 엔티티 ---
        registry.register(FindEntityTool.create());
        registry.register(AttackTool.create());
        registry.register(FleeTool.create());

        // --- 아이템 / 인벤토리 ---
        registry.register(CheckInventoryTool.create());
        registry.register(PickUpItemTool.create());
        registry.register(DropItemTool.create());
        registry.register(EquipItemTool.create());
        registry.register(StoreInChestTool.create());
        registry.register(TakeFromChestTool.create());

        // --- 제작 ---
        registry.register(CraftItemTool.create());
        registry.register(SmeltItemTool.create());

        // --- 농업 ---
        registry.register(TillSoilTool.create());
        registry.register(PlantSeedTool.create());
        registry.register(HarvestCropTool.create());

        // --- 관찰 ---
        registry.register(ScanAreaTool.create());
        registry.register(CheckHealthTool.create());

        // --- 대화 / 기억 ---
        registry.register(SpeakTool.create());
        registry.register(RememberLocationTool.create());
        registry.register(RecallMemoryTool.create());

        return registry;
    }

    public void register(ActionTool tool) {
        this.tools.put(tool.name(), tool);
    }

    public Optional<ActionTool> find(String name) {
        return Optional.ofNullable(this.tools.get(name));
    }

    public List<ActionTool> all() {
        return Collections.unmodifiableList(List.copyOf(this.tools.values()));
    }

    // -----------------------------------------------------------------------
    // Claude Tool Use API 스키마 생성
    // {"name": ..., "description": ..., "input_schema": {"type": "object", "properties": {...}}}
    // -----------------------------------------------------------------------
    public JsonArray buildClaudeToolsSchema() {
        JsonArray array = new JsonArray();
        for (ActionTool tool : this.tools.values()) {
            JsonObject t = new JsonObject();
            t.addProperty("name", tool.name());
            t.addProperty("description", tool.description());
            t.add("input_schema", buildJsonSchema(tool.params()));
            array.add(t);
        }
        return array;
    }

    // -----------------------------------------------------------------------
    // OpenAI Function Calling 스키마 생성
    // {"type": "function", "function": {"name":..., "description":..., "parameters":{...}}}
    // -----------------------------------------------------------------------
    public JsonArray buildOpenAiToolsSchema() {
        JsonArray array = new JsonArray();
        for (ActionTool tool : this.tools.values()) {
            JsonObject fn = new JsonObject();
            fn.addProperty("name", tool.name());
            fn.addProperty("description", tool.description());
            fn.add("parameters", buildJsonSchema(tool.params()));

            JsonObject wrapper = new JsonObject();
            wrapper.addProperty("type", "function");
            wrapper.add("function", fn);
            array.add(wrapper);
        }
        return array;
    }

    private static JsonObject buildJsonSchema(List<ToolParam> params) {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");

        JsonObject properties = new JsonObject();
        JsonArray required = new JsonArray();

        for (ToolParam p : params) {
            JsonObject prop = new JsonObject();
            prop.addProperty("type", p.type());
            prop.addProperty("description", p.description());
            properties.add(p.name(), prop);
            if (p.required()) {
                required.add(p.name());
            }
        }

        schema.add("properties", properties);
        if (!required.isEmpty()) {
            schema.add("required", required);
        }
        return schema;
    }
}
