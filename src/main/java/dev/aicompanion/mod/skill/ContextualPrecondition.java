package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.entity.CompanionEntity;

@FunctionalInterface
public non-sealed interface ContextualPrecondition extends Precondition {
    @Override
    FailureCode check(CompanionEntity companion, SkillContext ctx);
}
