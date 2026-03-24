package dev.aicompanion.mod.agent.tool;

import java.util.List;

/**
 * LLM이 호출할 수 있는 도구(Tool) 하나를 정의합니다.
 *
 * 각 도구는 이름, 설명, 파라미터 목록, 실제 실행 로직으로 구성됩니다.
 * LLM에게 도구 목록을 보낼 때 name/description/params 를 스키마로 변환합니다.
 *
 * @param name        도구 이름 (예: "move_to", "break_block")
 * @param description LLM에게 이 도구가 무엇을 하는지 설명하는 한국어 또는 영어 문자열
 * @param params      이 도구가 받는 파라미터 목록
 * @param executor    실제 Minecraft 서버에서 실행되는 로직
 */
public record ActionTool(
    String name,
    String description,
    List<ToolParam> params,
    ToolExecutor executor
) {
    /** 파라미터 없는 도구 생성 편의 메서드 */
    public static ActionTool of(String name, String description, ToolExecutor executor) {
        return new ActionTool(name, description, List.of(), executor);
    }

    public static ActionTool of(String name, String description, List<ToolParam> params, ToolExecutor executor) {
        return new ActionTool(name, description, params, executor);
    }
}
