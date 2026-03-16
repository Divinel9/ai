package dev.aicompanion.mod.client;

import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.Talkativeness;

public final class ClientProfileState {
    private ClientProfileState() {
    }

    public static String[] lines() {
        return new String[] {
            "AI 동료 프로필",
            "프로필 동기화는 현재 임시 화면입니다.",
            "말 수: " + talkativenessLabel(Talkativeness.MEDIUM),
            "공격성: " + aggressionLabel(AggressionLevel.DEFENSIVE),
            "자율성: " + autonomyLabel(AutonomyLevel.BALANCED),
            "가르치기 모드: 준비됨",
            "관계 동기화: 추후 연동 예정"
        };
    }

    private static String talkativenessLabel(Talkativeness value) {
        return switch (value) {
            case LOW -> "적음";
            case MEDIUM -> "보통";
            case HIGH -> "많음";
        };
    }

    private static String aggressionLabel(AggressionLevel value) {
        return switch (value) {
            case DEFENSIVE -> "방어적";
            case BALANCED -> "균형";
            case AGGRESSIVE -> "공격적";
        };
    }

    private static String autonomyLabel(AutonomyLevel value) {
        return switch (value) {
            case CLOSE_SUPPORT -> "근접 지원";
            case BALANCED -> "균형";
            case INDEPENDENT -> "독립적";
        };
    }
}
