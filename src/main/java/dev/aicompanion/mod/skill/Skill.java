package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.entity.CompanionEntity;

public interface Skill {
    /** 매 틱 호출. RUNNING/SUCCESS/FAILED/INTERRUPTED 반환. */
    SkillResult tick(CompanionEntity companion);

    /** 스킬 이름 (LLM이 선택하는 이름과 동일) */
    String name();

    /** 스킬 중단 시 정리 */
    default void cancel() {}
}
