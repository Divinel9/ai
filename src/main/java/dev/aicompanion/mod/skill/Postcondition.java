package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.entity.CompanionEntity;

@FunctionalInterface
public interface Postcondition {
    /**
     * Verify the postcondition after skill execution.
     * Returns null if the postcondition is satisfied, or a FailureCode if not.
     */
    FailureCode verify(CompanionEntity companion, SkillContext ctx);

    Postcondition NONE = (c, ctx) -> null;
}
