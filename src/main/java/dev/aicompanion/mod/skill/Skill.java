package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.entity.CompanionEntity;

/**
 * Core skill contract.
 *
 * Existing (V1) skills override {@link #tick(CompanionEntity)} and {@link #cancel()}.
 * New (V2) skills override {@link #tick(CompanionEntity, SkillContext)},
 * {@link #cancel(CompanionEntity, SkillContext, FailureCode)}, and {@link #manifest()}.
 *
 * Both signatures have defaults that delegate to each other, so either one works.
 */
public interface Skill {

    /**
     * New canonical tick with context. Override this in new/migrated skills.
     * Called only by SkillExecutorV2.
     */
    default SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        return tick(companion);
    }

    /**
     * Legacy tick. Override this OR tick(companion, ctx).
     * Existing 44 skills use this signature.
     */
    default SkillResult tick(CompanionEntity companion) {
        throw new UnsupportedOperationException(
            "Skill must override tick(CompanionEntity) or tick(CompanionEntity, SkillContext)");
    }

    /**
     * Immutable execution contract. Override when migrating to V2.
     * Default returns a generic manifest based on the skill name.
     */
    default SkillManifest manifest() {
        return SkillManifest.builder(name()).build();
    }

    /** Skill name (must match the name LLM uses to select this skill). */
    String name();

    /**
     * New cancel with context and reason. Override in V2 skills.
     * Default delegates to legacy cancel().
     */
    default void cancel(CompanionEntity companion, SkillContext ctx, FailureCode reason) {
        cancel();
    }

    /**
     * Legacy cancel. Override this OR cancel(companion, ctx, reason).
     * Must be idempotent.
     */
    default void cancel() {}
}
