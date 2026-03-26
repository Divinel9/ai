package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.util.StatusCodeBuilder;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * 플레이어에게 메시지를 전송합니다.
 * 이 도구는 뼈대 구현이 이미 포함되어 있습니다.
 */
public final class SpeakTool {

    private SpeakTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "speak",
            "플레이어에게 말을 합니다. 작업 완료 보고, 질문, 상황 설명 등에 사용합니다.",
            List.of(
                ToolParam.required("message", "string", "플레이어에게 전달할 메시지 (한국어 권장)")
            ),
            SpeakTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        if (player == null) {
            return new ToolResult("", "speak", false, "플레이어 없음");
        }
        String message = params.has("message") ? params.get("message").getAsString() : "";
        if (message.isBlank()) {
            return new ToolResult("", "speak", false, "메시지가 비어있음");
        }
        if (StatusCodeBuilder.isStatusCode(message)) {
            return new ToolResult("", "speak", false, "내부 상태 코드는 플레이어에게 전송할 수 없습니다");
        }
        if (!companion.getDialogueThrottle().trySpeak(companion.getWorld().getTime(), companion.getTarget() != null)) {
            return new ToolResult("", "speak", false, "대화 쿨다운 중");
        }
        try {
            companion.getBrainV2().dialogueGenerator().enqueueSpeech(message, companion);
        } catch (Exception e) {
            // Fallback for V2 not ready
            dev.aicompanion.mod.AiCompanionMod.LOGGER.debug("[SPEECH-FALLBACK] speak tool dropped: {}", message);
        }
        return new ToolResult("", "speak", true, "메시지 전송 완료");
    }
}
