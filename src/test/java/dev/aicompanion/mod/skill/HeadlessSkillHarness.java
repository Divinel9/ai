package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;

/**
 * Headless execution harness for testing skill tick() behavior without a running Minecraft world.
 * <p>
 * This is NOT a mock framework. It is a thin wrapper that:
 * <ul>
 *   <li>Creates a skill via DefaultSkillRegistry</li>
 *   <li>Creates a SkillContext with given args</li>
 *   <li>Calls tick() once or multiple times</li>
 *   <li>Captures the SkillResult or exception info</li>
 * </ul>
 * If the skill throws because the world is null, that is captured as an expected failure mode.
 */
public final class HeadlessSkillHarness {

    private final DefaultSkillRegistry registry;

    public HeadlessSkillHarness() {
        this.registry = new DefaultSkillRegistry();
    }

    public HeadlessSkillHarness(DefaultSkillRegistry registry) {
        this.registry = registry;
    }

    // ── Status enum ─────────────────────────────────────────────────────────

    public enum Status {
        /** Skill was created and tick() returned a SkillResult. */
        COMPLETED,
        /** Skill creation returned null — unknown skill name. */
        CREATION_FAILED,
        /** Skill tick() threw NullPointerException — expected when companion/world is null. */
        NEEDS_COMPANION,
        /** Skill tick() threw an unexpected exception — a real bug. */
        CRASHED
    }

    // ── TickOutcome record ──────────────────────────────────────────────────

    public record TickOutcome(
        String skill,
        Status status,
        SkillResult result,
        String errorMessage,
        Throwable exception
    ) {
        public static TickOutcome creationFailed(String skillName) {
            return new TickOutcome(skillName, Status.CREATION_FAILED, null,
                "Skill creation returned null for: " + skillName, null);
        }

        public static TickOutcome completed(String skillName, SkillResult result) {
            return new TickOutcome(skillName, Status.COMPLETED, result, null, null);
        }

        public static TickOutcome needsCompanion(String skillName, NullPointerException e) {
            return new TickOutcome(skillName, Status.NEEDS_COMPANION, null,
                "NPE (needs companion/world): " + firstFrame(e), e);
        }

        public static TickOutcome crashed(String skillName, Exception e) {
            return new TickOutcome(skillName, Status.CRASHED, null,
                e.getClass().getSimpleName() + ": " + e.getMessage(), e);
        }

        private static String firstFrame(Exception e) {
            StackTraceElement[] frames = e.getStackTrace();
            if (frames.length == 0) return "(no stack)";
            return frames[0].toString();
        }
    }

    // ── Core methods ────────────────────────────────────────────────────────

    /**
     * Try to tick a skill once with null companion. Returns a TickOutcome capturing
     * the result or exception info.
     */
    public TickOutcome tickOnce(String skillName, JsonObject args) {
        Skill skill = registry.create(skillName, args);
        if (skill == null) {
            return TickOutcome.creationFailed(skillName);
        }

        SkillContext ctx = buildContext(args);
        return doTick(skillName, skill, null, ctx);
    }

    /**
     * Try to tick a skill N times with null companion. Returns the outcome of the last tick,
     * or the first non-COMPLETED outcome if it fails early.
     */
    public TickOutcome tickN(String skillName, JsonObject args, int times) {
        Skill skill = registry.create(skillName, args);
        if (skill == null) {
            return TickOutcome.creationFailed(skillName);
        }

        SkillContext ctx = buildContext(args);
        TickOutcome last = null;
        for (int i = 0; i < times; i++) {
            last = doTick(skillName, skill, null, ctx);
            if (last.status() != Status.COMPLETED) {
                return last;
            }
            // If the result is SUCCESS or FAILED, no point continuing
            if (last.result() != null && last.result().status() != SkillResult.Status.RUNNING) {
                return last;
            }
        }
        return last;
    }

    /**
     * Create a skill instance without ticking it. Returns null if creation fails.
     */
    public Skill createSkill(String skillName, JsonObject args) {
        return registry.create(skillName, args);
    }

    public DefaultSkillRegistry getRegistry() {
        return registry;
    }

    // ── Internal ────────────────────────────────────────────────────────────

    private TickOutcome doTick(String skillName, Skill skill, CompanionEntity companion, SkillContext ctx) {
        try {
            SkillResult result = skill.tick(companion, ctx);
            return TickOutcome.completed(skillName, result);
        } catch (NullPointerException e) {
            return TickOutcome.needsCompanion(skillName, e);
        } catch (Exception e) {
            return TickOutcome.crashed(skillName, e);
        }
    }

    private SkillContext buildContext(JsonObject args) {
        return new SkillContext(
            0L, 0L, SkillSource.PLAYER_FAST_PATH, 0,
            args != null ? args : new JsonObject(),
            null, null, null, null,
            null, 0,
            null, java.util.Map.of()
        );
    }
}
