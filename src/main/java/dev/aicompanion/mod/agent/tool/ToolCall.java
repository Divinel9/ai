package dev.aicompanion.mod.agent.tool;

import com.google.gson.JsonObject;

/**
 * LLM이 요청한 도구 호출 하나를 나타냅니다.
 *
 * Claude의 경우: content 블록 중 type="tool_use" 항목에서 파싱됨
 * OpenAI의 경우: choices[0].message.tool_calls[] 항목에서 파싱됨
 *
 * @param callId   고유 식별자 (결과를 LLM에 돌려줄 때 사용)
 * @param toolName 호출할 도구 이름 (ActionTool.name 과 일치해야 함)
 * @param params   파라미터 (JSON 오브젝트)
 */
public record ToolCall(
    String callId,
    String toolName,
    JsonObject params
) {}
