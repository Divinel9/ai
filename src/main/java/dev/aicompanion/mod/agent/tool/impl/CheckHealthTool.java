package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * [CODEX TASK] 플레이어와 동료의 체력/상태를 확인합니다.
 *
 * 구현 방법:
 *   companion.getHealth(), companion.getMaxHealth()
 *   player.getHealth(), player.getHungerManager().getFoodLevel()
 *   "동료 체력: 18/20, 플레이어 체력: 15/20, 허기: 16/20" 형식 반환
 */
public final class CheckHealthTool {

    private CheckHealthTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "check_health",
            "동료와 플레이어의 현재 체력, 허기 상태를 확인합니다.",
            (companion, player, params) -> execute(companion, player, params)
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        StringBuilder sb = new StringBuilder();

        float companionHp = companion.getHealth();
        float companionMaxHp = companion.getMaxHealth();
        sb.append("동료 체력: ").append((int) companionHp).append("/").append((int) companionMaxHp);

        if (companionHp <= companionMaxHp * 0.3F) {
            sb.append(" 위험");
        } else if (companionHp <= companionMaxHp * 0.6F) {
            sb.append(" 주의");
        }

        if (player != null) {
            float playerHp = player.getHealth();
            float playerMaxHp = player.getMaxHealth();
            int food = player.getHungerManager().getFoodLevel();
            sb.append(" | 플레이어 체력: ").append((int) playerHp).append("/").append((int) playerMaxHp);
            sb.append(" | 허기: ").append(food).append("/20");
        }

        return new ToolResult("", "check_health", true, sb.toString());
    }
}
