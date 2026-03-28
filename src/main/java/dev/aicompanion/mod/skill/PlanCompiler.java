package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.ArrayList;
import java.util.List;

/**
 * 선택된 목표를 실행 가능한 steps로 컴파일하는 후처리 단계.
 * <p>
 * TaskPlanner LLM 결과를 정규화/검증하거나,
 * CommandIntentRouter fast-path 결과를 직접 Plan으로 변환한다.
 * <p>
 * 원칙:
 * <ul>
 *   <li>Deterministic output</li>
 *   <li>Schema-safe (스킬 존재 여부, args 타입/범위 검증)</li>
 *   <li>Skill-aware (DefaultSkillRegistry 조회)</li>
 *   <li>Player hot path에서는 한 번의 변환으로 끝남</li>
 * </ul>
 */
public final class PlanCompiler {

    private final SkillRegistry skillRegistry;

    public PlanCompiler(SkillRegistry skillRegistry) {
        this.skillRegistry = skillRegistry;
    }

    /**
     * 단일 스킬을 CompiledPlan으로 변환 (fast-path용).
     */
    public CompiledPlan compileSingle(String skillName, String args, SkillSource source) {
        if (!skillRegistry.hasSkill(skillName)) {
            AiCompanionMod.LOGGER.warn("[PlanCompiler] Unknown skill: {}", skillName);
            return CompiledPlan.EMPTY;
        }
        PlanStep step = new PlanStep(skillName, args, null, null);
        return new CompiledPlan(List.of(step), source, null);
    }

    /**
     * TaskPlanner의 LLM 결과를 정규화/검증한다.
     * 알 수 없는 스킬은 제거하고, 빈 plan이면 EMPTY를 반환한다.
     */
    public CompiledPlan compileFromPlanner(List<PlanStep> rawSteps, SkillSource source, String speech) {
        if (rawSteps == null || rawSteps.isEmpty()) {
            return CompiledPlan.EMPTY;
        }

        List<PlanStep> validated = new ArrayList<>();
        for (PlanStep step : rawSteps) {
            if (skillRegistry.hasSkill(step.skillName())) {
                validated.add(step);
            } else {
                AiCompanionMod.LOGGER.warn("[PlanCompiler] Removing unknown skill from plan: {}", step.skillName());
            }
        }

        if (validated.isEmpty()) {
            AiCompanionMod.LOGGER.warn("[PlanCompiler] All steps removed after validation");
            return CompiledPlan.EMPTY;
        }

        return new CompiledPlan(validated, source, speech);
    }

    // ── Inner types ──────────────────────────────────────────────────────

    public record PlanStep(
            String skillName,
            String args,
            String expectedOutcome,
            String failurePolicy
    ) {}

    public record CompiledPlan(
            List<PlanStep> steps,
            SkillSource source,
            String speech
    ) {
        public static final CompiledPlan EMPTY = new CompiledPlan(List.of(), SkillSource.PLAYER_PLAN, null);

        public boolean isEmpty() { return steps.isEmpty(); }
        public int stepCount() { return steps.size(); }
    }
}
