package dev.aicompanion.mod.skill;

import java.util.List;

/**
 * Fast-path route descriptor for CommandIntentRouter.
 * Maps deterministic trigger phrases to a skill.
 */
public record RouteDescriptor(
    String skillName,
    List<String> phrases,
    boolean needsArgs
) {}
