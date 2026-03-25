package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.entity.CompanionEntity;

@FunctionalInterface
public non-sealed interface BasicPrecondition extends Precondition {
    FailureCode check(CompanionEntity companion);

    @Override
    default FailureCode check(CompanionEntity companion, SkillContext ctx) {
        return check(companion);
    }
}
