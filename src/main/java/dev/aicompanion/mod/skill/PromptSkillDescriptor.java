package dev.aicompanion.mod.skill;

import java.util.List;

/**
 * Lightweight descriptor used by TaskPlanner prompt builder.
 * Contains only what the LLM needs to see.
 */
public record PromptSkillDescriptor(
    String name,
    List<String> exampleArgs,
    boolean explicitRequestOnly
) {}
