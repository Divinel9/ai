package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CompositeSkill extends AbstractSkill {
    public static final int MAX_SUB_SKILLS = 10;
    private final List<Skill> steps;
    private final ExecutionMode executionMode;

    public enum ExecutionMode {
        SEQUENTIAL,
        PARALLEL
    }

    public CompositeSkill(String name, String description, SkillCategory category, int version, List<Skill> steps) {
        this(name, description, category, version, ExecutionMode.SEQUENTIAL, steps);
    }

    public CompositeSkill(String name, String description, SkillCategory category, int version, ExecutionMode executionMode, List<Skill> steps) {
        super(name, description, category, version);
        this.steps = List.copyOf((steps == null ? List.<Skill>of() : steps).stream().limit(MAX_SUB_SKILLS).toList());
        this.executionMode = executionMode == null ? ExecutionMode.SEQUENTIAL : executionMode;
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        if (!preValidate(companion, context) || this.steps.isEmpty()) {
            return SkillResult.failure("skill:composite:invalid", 0L, "invalid_composite", Map.of());
        }
        long startedAt = System.currentTimeMillis();
        List<String> completed = new ArrayList<>();
        if (this.executionMode == ExecutionMode.PARALLEL) {
            String failedSkill = "";
            String failureReason = "";
            for (Skill skill : this.steps) {
                SkillResult result = skill.execute(companion, context);
                completed.add(skill.getName());
                if (!result.success() && failedSkill.isBlank()) {
                    failedSkill = skill.getName();
                    failureReason = result.failureReason().isBlank() ? result.statusCode() : result.failureReason();
                }
            }
            if (!failedSkill.isBlank()) {
                return SkillResult.failure(
                    "skill:composite:parallel_failed",
                    System.currentTimeMillis() - startedAt,
                    failureReason,
                    Map.of("completed", List.copyOf(completed), "failed_skill", failedSkill)
                );
            }
            return SkillResult.success(
                "skill:composite:parallel_success",
                System.currentTimeMillis() - startedAt,
                Map.of("completed", List.copyOf(completed), "count", this.steps.size())
            );
        }
        for (Skill skill : this.steps) {
            SkillResult result = skill.execute(companion, context);
            completed.add(skill.getName());
            if (!result.success()) {
                return SkillResult.failure(
                    "skill:composite:failed",
                    System.currentTimeMillis() - startedAt,
                    result.failureReason().isBlank() ? result.statusCode() : result.failureReason(),
                    Map.of("completed", List.copyOf(completed), "failed_skill", skill.getName(), "failed_status", result.statusCode())
                );
            }
        }
        return SkillResult.success(
            "skill:composite:success",
            System.currentTimeMillis() - startedAt,
            Map.of("completed", List.copyOf(completed), "count", this.steps.size())
        );
    }
}
