package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;

import java.util.List;

/**
 * Single source of truth for all skill metadata, factory creation,
 * prompt catalog generation, and fast-path route definitions.
 */
public interface SkillRegistry {
    /** Factory for runtime skill creation. Returns null if skillName is unknown. */
    Skill create(String skillName, JsonObject args);

    /** Manifest metadata, aliases, prompt visibility, route hints. */
    SkillDescriptor descriptor(String skillName);

    /** Used by TaskPlanner prompt builder. Only includes promptVisible skills. */
    List<PromptSkillDescriptor> promptCatalog();

    /** Convenience helper for simple UIs/logging. */
    List<String> promptVisibleSkillNames();

    /** Used by CommandIntentRouter for deterministic fast-path routing. */
    List<RouteDescriptor> fastPathRoutes();

    /** Returns all registered skill names (including non-prompt-visible ones). */
    List<String> allSkillNames();

    /** Returns true if the given skill name is registered. */
    default boolean hasSkill(String skillName) {
        return skillName != null && allSkillNames().contains(skillName);
    }
}
