package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.skill.CommandIntentRouter;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.*;

import java.util.List;

/**
 * 플레이어 직접 명령을 Intent로 변환하는 소스.
 * <p>
 * CommandIntentRouter의 결과를 Intent 형태로 IntentArena에 제출한다.
 * 실제로는 CompanionBrainV2.handlePlayerInput()에서
 * AutonomyLoop.onPlayerCommand()를 통해 즉시 삽입(insertImmediate)되므로,
 * generateCandidates()는 보통 빈 리스트를 반환한다.
 * <p>
 * 이 클래스는 주로 player intent를 Intent 모델로 변환하는 팩토리 역할을 한다.
 */
public final class PlayerIntentSource implements IntentSource {

    private boolean active = true;

    @Override
    public IntentType type() { return IntentType.PLAYER_COMMAND; }

    @Override
    public String name() { return "PlayerIntentSource"; }

    @Override
    public boolean isActive() { return active; }

    /**
     * Player intent는 즉시 삽입 경로를 사용하므로,
     * autonomy loop cadence에서 호출되는 이 메서드는 보통 빈 리스트 반환.
     */
    @Override
    public List<IntentCandidate> generateCandidates(IntentSourceContext context) {
        // Player command는 즉시 삽입 경로를 사용
        return List.of();
    }

    /**
     * CommandIntentRouter의 ImmediateRoute 결과를 Intent로 변환.
     * CompanionBrainV2.handlePlayerInput()에서 호출.
     */
    public static Intent fromImmediateRoute(String skillName, String args,
                                            String originalText, long tick) {
        return Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName(skillName)
                .args(args)
                .description("player: " + originalText)
                .originalText(originalText)
                .priority(ControlArbiter.Priority.PLAYER_CMD)
                .score(IntentScore.playerCommand(1.0f))
                .createdTick(tick)
                .expirationTick(tick + 6000) // 5분
                .build();
    }

    /**
     * CommandIntentRouter의 FallbackRoute 결과를 Intent로 변환.
     * LLM 계획이 필요한 복합 명령.
     */
    public static Intent fromFallbackRoute(String originalText, long tick) {
        return Intent.builder(IntentType.PLAYER_COMMAND)
                .description("player (needs planning): " + originalText)
                .originalText(originalText)
                .priority(ControlArbiter.Priority.PLAYER_CMD)
                .score(IntentScore.playerCommand(0.8f))
                .createdTick(tick)
                .expirationTick(tick + 6000)
                .build();
    }

    /**
     * Speech-only intent (행동 없이 대화만).
     */
    public static Intent speechOnly(String originalText, long tick) {
        return Intent.builder(IntentType.PLAYER_COMMAND)
                .skillName("speak")
                .description("speech-only: " + originalText)
                .originalText(originalText)
                .priority(ControlArbiter.Priority.PLAYER_CMD)
                .score(IntentScore.playerCommand(1.0f))
                .createdTick(tick)
                .expirationTick(tick + 600) // 30초
                .build();
    }

    public void setActive(boolean active) { this.active = active; }
}
