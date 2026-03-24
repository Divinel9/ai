package dev.aicompanion.mod.agent.tool;

/**
 * 도구 실행 결과를 나타냅니다.
 * LLM에게 결과를 돌려줄 때 이 객체가 사용됩니다.
 *
 * @param callId   ToolCall.callId 와 동일 (LLM이 어떤 호출의 결과인지 매칭)
 * @param toolName 실행된 도구 이름
 * @param success  성공 여부
 * @param output   LLM에게 돌려줄 결과 메시지 (예: "이동 완료", "블록 없음", "에러: 도달 불가")
 */
public record ToolResult(
    String callId,
    String toolName,
    boolean success,
    String output
) {
    public static ToolResult ok(ToolCall call, String output) {
        return new ToolResult(call.callId(), call.toolName(), true, output);
    }

    public static ToolResult fail(ToolCall call, String reason) {
        return new ToolResult(call.callId(), call.toolName(), false, reason);
    }
}
