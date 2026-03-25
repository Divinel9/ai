package dev.aicompanion.mod.skill;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Structured replan policy that decides whether to trigger a replan after a skill completes or fails.
 * Uses per-reason cooldowns, repeat suppression via ReplanKey, and a global rate limit.
 */
public final class ReplanPolicy {

    private static final int MAX_REPLANS_PER_MINUTE = 5;
    private static final long TICKS_PER_MINUTE = 1200L;
    private static final int MAX_REPEAT_COUNT = 3;

    private static final Map<ReplanReason, Long> COOLDOWNS = new EnumMap<>(ReplanReason.class);
    static {
        COOLDOWNS.put(ReplanReason.COMPLETED_STEP, 10L);
        COOLDOWNS.put(ReplanReason.THREAT_ESCALATED, 20L);
        COOLDOWNS.put(ReplanReason.TIMEOUT, 40L);
        COOLDOWNS.put(ReplanReason.STUCK, 60L);
        COOLDOWNS.put(ReplanReason.RESOURCE_MISSING, 100L);
        COOLDOWNS.put(ReplanReason.TARGET_INVALIDATED, 40L);
        COOLDOWNS.put(ReplanReason.POSTCONDITION_FAILED, 60L);
        COOLDOWNS.put(ReplanReason.PLAYER_INTERRUPTED, 0L);
    }

    public record ReplanKey(long originPlanId, String skillName, String normalizedArgs, FailureCode failureCode) {}

    private final Map<ReplanReason, Long> lastTickByReason = new EnumMap<>(ReplanReason.class);
    private final Map<ReplanKey, Integer> repeatCount = new HashMap<>();
    private final Deque<Long> recentReplanTicks = new ArrayDeque<>();

    /**
     * Classifies a SkillResult into a ReplanReason.
     * Forward-compatible: takes individual parameters instead of a full SkillExecution record.
     *
     * @param result       the result of the skill execution
     * @param originPlanId the plan ID that originally scheduled this skill
     * @param skillName    the name of the skill that completed
     * @return the classified ReplanReason, or null if no replan is warranted
     */
    public ReplanReason classify(SkillResult result, long originPlanId, String skillName) {
        if (result == null) return null;

        return switch (result.status()) {
            case SUCCESS -> ReplanReason.COMPLETED_STEP;
            case INTERRUPTED -> ReplanReason.PLAYER_INTERRUPTED;
            case FAILED -> classifyFailure(result);
            case RUNNING -> null;
        };
    }

    private ReplanReason classifyFailure(SkillResult result) {
        FailureCode code = result.failureCode();
        if (code == null) return null;

        return switch (code) {
            case TIMEOUT -> ReplanReason.TIMEOUT;
            case NO_ITEM, NO_RECIPE, INVENTORY_FULL -> ReplanReason.RESOURCE_MISSING;
            case TARGET_GONE, TARGET_TOO_FAR -> ReplanReason.TARGET_INVALIDATED;
            case POSTCONDITION_FAILED, RECEIVER_NOT_CONFIRMED -> ReplanReason.POSTCONDITION_FAILED;
            case STUCK, NO_PATH -> ReplanReason.STUCK;
            default -> null;
        };
    }

    /**
     * Determines whether a replan should be triggered based on cooldowns, repeat suppression,
     * and global rate limiting.
     *
     * @param reason        the classified replan reason
     * @param currentTick   the current server tick
     * @param originPlanId  the plan ID that originally scheduled the skill
     * @param skillName     the name of the skill
     * @param normalizedArgs the normalized arguments of the skill (for repeat suppression)
     * @param failureCode   the failure code, if any
     * @return true if a replan should be triggered
     */
    public boolean shouldReplan(
            ReplanReason reason,
            long currentTick,
            long originPlanId,
            String skillName,
            String normalizedArgs,
            FailureCode failureCode) {

        if (reason == null) return false;

        if (reason == ReplanReason.PLAYER_INTERRUPTED) {
            recordReplan(reason, currentTick);
            return true;
        }

        if (!checkCooldown(reason, currentTick)) return false;
        if (!checkGlobalRateLimit(currentTick)) return false;

        ReplanKey key = new ReplanKey(originPlanId, skillName, normalizedArgs, failureCode);
        if (!checkRepeatSuppression(key)) return false;

        recordReplan(reason, currentTick);
        incrementRepeatCount(key);
        return true;
    }

    /**
     * Overload for simpler usage when SkillResult is available.
     */
    public boolean shouldReplan(
            SkillResult result,
            long currentTick,
            long originPlanId,
            String skillName,
            String normalizedArgs) {

        ReplanReason reason = classify(result, originPlanId, skillName);
        if (reason == null) return false;

        FailureCode code = result.failureCode();
        return shouldReplan(reason, currentTick, originPlanId, skillName, normalizedArgs, code);
    }

    /**
     * Resets all tracking state. Called on death, respawn, or dimension change.
     */
    public void reset() {
        lastTickByReason.clear();
        repeatCount.clear();
        recentReplanTicks.clear();
    }

    private boolean checkCooldown(ReplanReason reason, long currentTick) {
        Long lastTick = lastTickByReason.get(reason);
        if (lastTick == null) return true;
        long cooldown = COOLDOWNS.getOrDefault(reason, 40L);
        return (currentTick - lastTick) >= cooldown;
    }

    private boolean checkGlobalRateLimit(long currentTick) {
        long windowStart = currentTick - TICKS_PER_MINUTE;
        while (!recentReplanTicks.isEmpty() && recentReplanTicks.peekFirst() < windowStart) {
            recentReplanTicks.pollFirst();
        }
        return recentReplanTicks.size() < MAX_REPLANS_PER_MINUTE;
    }

    private boolean checkRepeatSuppression(ReplanKey key) {
        int count = repeatCount.getOrDefault(key, 0);
        return count < MAX_REPEAT_COUNT;
    }

    private void recordReplan(ReplanReason reason, long currentTick) {
        lastTickByReason.put(reason, currentTick);
        recentReplanTicks.addLast(currentTick);
    }

    private void incrementRepeatCount(ReplanKey key) {
        repeatCount.merge(key, 1, Integer::sum);
    }
}
