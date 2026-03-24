package dev.aicompanion.mod.agent.tool;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 도구의 실제 실행 로직 인터페이스.
 *
 * 구현체는 반드시 서버 틱 스레드에서 호출됩니다.
 * 블록 조작, 이동, 전투 등 모든 Minecraft 동작은 여기서 수행합니다.
 *
 * 긴 작업(이동, 채굴 등)은 즉시 완료되지 않으므로,
 * 진행 중이면 ToolResult.output 에 "진행중" 상태를 반환하고
 * AgentSession 이 다음 틱에 다시 확인합니다.
 */
@FunctionalInterface
public interface ToolExecutor {
    /**
     * @param companion 동료 엔티티
     * @param player    명령을 내린 플레이어 (null 가능 - 자율 행동 시)
     * @param params    LLM이 넘겨준 파라미터 JSON
     * @return 실행 결과
     */
    ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params);
}
