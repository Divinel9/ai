package dev.aicompanion.mod.agent.tool;

/**
 * LLM 도구의 파라미터 하나를 정의합니다.
 *
 * @param name        파라미터 이름 (LLM에게 노출됨)
 * @param type        타입: "string" | "number" | "integer" | "boolean"
 * @param description 이 파라미터가 무엇인지 LLM에게 설명하는 문자열
 * @param required    필수 파라미터 여부
 */
public record ToolParam(
    String name,
    String type,
    String description,
    boolean required
) {
    public static ToolParam required(String name, String type, String description) {
        return new ToolParam(name, type, description, true);
    }

    public static ToolParam optional(String name, String type, String description) {
        return new ToolParam(name, type, description, false);
    }
}
