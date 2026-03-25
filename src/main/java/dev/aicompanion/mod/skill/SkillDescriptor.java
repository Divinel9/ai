package dev.aicompanion.mod.skill;

import java.util.List;

/**
 * Full metadata for a registered skill: prompt visibility, router eligibility,
 * request-only flag, aliases, and example arguments.
 */
public record SkillDescriptor(
    String name,
    boolean promptVisible,
    boolean routerEligible,
    boolean explicitRequestOnly,
    List<String> aliases,
    List<String> exampleArgs
) {}
