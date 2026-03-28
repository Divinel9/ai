package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.skill.intent.IntentCandidate;
import dev.aicompanion.mod.skill.intent.IntentType;

import java.util.List;

/**
 * 의도 후보를 생성하는 소스 인터페이스.
 * IntentArena가 각 source에서 후보를 수집한다.
 */
public interface IntentSource {

    /** 이 source의 유형 */
    IntentType type();

    /** 이 source의 이름 (로깅용) */
    String name();

    /** 현재 활성 상태인지 */
    boolean isActive();

    /**
     * 현재 컨텍스트를 기반으로 의도 후보를 생성한다.
     * 빈 리스트를 반환해도 됨 (후보 없음).
     * 이 메서드는 빠르게 반환되어야 한다 (5ms 이내 권장).
     */
    List<IntentCandidate> generateCandidates(IntentSourceContext context);

    /**
     * 이 source의 생성 cooldown (틱 단위).
     * 0이면 매번 호출, 양수이면 해당 틱 간격으로만 호출.
     */
    default int cooldownTicks() { return 0; }
}
