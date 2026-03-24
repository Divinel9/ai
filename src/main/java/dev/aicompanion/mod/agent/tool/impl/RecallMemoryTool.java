package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEvent;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 기억에서 특정 키워드 관련 정보를 검색합니다.
 * 이 도구는 뼈대 구현이 이미 포함되어 있습니다.
 */
public final class RecallMemoryTool {

    private RecallMemoryTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "recall_memory",
            "기억에서 특정 키워드와 관련된 과거 기록을 검색합니다.",
            List.of(
                ToolParam.optional("keyword", "string", "검색할 키워드 (없으면 최근 기억 10개 반환)")
            ),
            RecallMemoryTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        String keyword = params.has("keyword") ? params.get("keyword").getAsString().toLowerCase() : "";
        List<MemoryEvent> memories = companion.getMemorySystem().snapshot().stream()
            .filter(e -> keyword.isBlank() || e.summary().toLowerCase().contains(keyword))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(10)
            .collect(Collectors.toList());

        if (memories.isEmpty()) {
            return new ToolResult("", "recall_memory", true, "관련 기억 없음");
        }
        String result = memories.stream()
            .map(e -> "[" + e.type().name() + "] " + e.summary())
            .collect(Collectors.joining(" | "));
        return new ToolResult("", "recall_memory", true, result);
    }
}
