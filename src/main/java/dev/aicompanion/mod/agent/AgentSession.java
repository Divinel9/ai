package dev.aicompanion.mod.agent;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ToolCall;
import dev.aicompanion.mod.agent.tool.ToolResult;
import java.util.ArrayList;
import java.util.List;

/**
 * 동료 한 명의 현재 에이전트 실행 상태를 추적합니다.
 *
 * 플레이어가 말을 걸면 새 세션이 시작됩니다.
 * LLM ↔ 실행 ↔ 피드백 루프가 완료되면 세션이 종료됩니다.
 *
 * 스레드 안전: LLM 스레드(setPendingCalls, setStatus)와
 * 서버 틱 스레드(pendingCalls, addCompletedResult, isExecuting)가
 * 동시에 접근하므로 모든 상태 변경은 synchronized로 보호됩니다.
 */
public final class AgentSession {

    /** 세션 최대 연속 LLM 호출 횟수 (무한 루프 방지) */
    private static final int MAX_TURNS = 8;

    public enum Status {
        IDLE,           // 아무것도 안 하는 상태
        WAITING_LLM,    // LLM 응답 기다리는 중 (비동기)
        EXECUTING,      // 도구 실행 중 (서버 틱)
        DONE            // 완료
    }

    private volatile Status status = Status.IDLE;
    private int turnCount = 0;

    /** LLM에게 보낼 대화 히스토리 (multi-turn 지원) */
    private final JsonArray conversationHistory = new JsonArray();

    /** 현재 실행 대기 중인 도구 호출 목록 */
    private final List<ToolCall> pendingCalls = new ArrayList<>();

    /** 이번 턴에서 완료된 도구 결과 목록 */
    private final List<ToolResult> completedResults = new ArrayList<>();

    public synchronized Status status() { return this.status; }
    public synchronized void setStatus(Status status) { this.status = status; }

    public synchronized boolean isIdle() { return this.status == Status.IDLE; }
    public synchronized boolean isWaitingLlm() { return this.status == Status.WAITING_LLM; }
    public synchronized boolean isExecuting() { return this.status == Status.EXECUTING; }
    public synchronized boolean isDone() { return this.status == Status.DONE; }

    public synchronized int turnCount() { return this.turnCount; }
    public synchronized boolean hasExceededMaxTurns() { return this.turnCount >= MAX_TURNS; }
    public synchronized void incrementTurn() { this.turnCount++; }

    public synchronized JsonArray conversationHistory() {
        // 호출자가 동기화 밖에서 안전하게 읽을 수 있도록 깊은 복사를 반환합니다.
        JsonArray copy = new JsonArray();
        for (var elem : this.conversationHistory) {
            copy.add(elem.deepCopy());
        }
        return copy;
    }

    public synchronized void addUserMessage(String content) {
        JsonObject msg = new JsonObject();
        msg.addProperty("role", "user");
        msg.addProperty("content", content);
        this.conversationHistory.add(msg);
    }

    public synchronized void addAssistantMessage(JsonObject assistantBlock) {
        this.conversationHistory.add(assistantBlock);
    }

    /** Claude tool_result 형식: user 메시지 하나에 배열로 묶어서 전달 */
    public synchronized void addClaudeToolResultsMessage(List<ToolResult> results) {
        JsonObject msg = new JsonObject();
        msg.addProperty("role", "user");
        JsonArray content = new JsonArray();
        for (ToolResult r : results) {
            JsonObject block = new JsonObject();
            block.addProperty("type", "tool_result");
            block.addProperty("tool_use_id", r.callId());
            block.addProperty("content", r.output());
            if (!r.success()) {
                block.addProperty("is_error", true);
            }
            content.add(block);
        }
        msg.add("content", content);
        this.conversationHistory.add(msg);
    }

    /** OpenAI tool 형식: 결과 하나당 role=tool 메시지 하나씩 추가 */
    public synchronized void addOpenAiToolResultsMessages(List<ToolResult> results) {
        for (ToolResult r : results) {
            JsonObject msg = new JsonObject();
            msg.addProperty("role", "tool");
            msg.addProperty("tool_call_id", r.callId());
            msg.addProperty("content", r.output());
            this.conversationHistory.add(msg);
        }
    }

    public synchronized List<ToolCall> pendingCalls() { return List.copyOf(this.pendingCalls); }
    public synchronized void setPendingCalls(List<ToolCall> calls) {
        this.pendingCalls.clear();
        this.pendingCalls.addAll(calls);
    }

    public synchronized List<ToolResult> completedResults() { return List.copyOf(this.completedResults); }
    public synchronized void addCompletedResult(ToolResult result) {
        this.completedResults.add(result);
    }
    public synchronized void clearCompletedResults() { this.completedResults.clear(); }

    /** 모든 pendingCalls 가 완료됐는지 확인 */
    public synchronized boolean allCallsCompleted() {
        return this.pendingCalls.size() == this.completedResults.size();
    }

    public synchronized void reset() {
        this.status = Status.IDLE;
        this.turnCount = 0;
        this.conversationHistory.asList().clear();
        this.pendingCalls.clear();
        this.completedResults.clear();
    }
}
