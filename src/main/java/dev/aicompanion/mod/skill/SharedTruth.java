package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.CompanionBrainV2;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Read-only snapshot of runtime state that speech, planning, and truth-checking can share.
 * Captured cheaply from BrainV2's existing fields — no new computation beyond POI summary.
 * <p>
 * SharedTruth 2.0: single source of truth for dialogue and behavior.
 * All new fields are populated best-effort with safe defaults.
 */
public record SharedTruth(
    // ── Original fields ─────────────────────────────────────────────────────
    String currentSkill,
    long currentPlanId,
    String lastFailure,
    int activePromiseCount,
    String inventorySummary,
    String destination,
    int visibleThreatCount,
    String nearestThreat,
    String lastPlayerMessage,
    String lastSpeechText,
    String lastCompletedSkill,
    String lastCompletedSummary,

    // ── NEW: Plan awareness ─────────────────────────────────────────────────
    String currentGoal,
    String currentStep,
    String currentTargetEntity,
    String currentTargetPos,

    // ── NEW: Promise tracking ───────────────────────────────────────────────
    List<String> activePromises,

    // ── NEW: Evidence ───────────────────────────────────────────────────────
    List<String> recentEvidence,
    String confidenceHint,

    // ── NEW: POI awareness ──────────────────────────────────────────────────
    String nearbyPoiSummary,

    // ── NEW: Reserved items ─────────────────────────────────────────────────
    String reservedItems,

    // ── NEW: Autonomy awareness (V37-V39 통합) ────────────────────────────
    String autonomyGoal,
    String autonomyGoalReason,
    String autonomyIntentSource,
    int autonomyActiveIntentCount,
    String autonomyCriticStatus
) {
    /**
     * Captures a SharedTruth snapshot from the companion's BrainV2 runtime state.
     * Every field access is wrapped in try/catch for safety.
     */
    public static SharedTruth capture(CompanionEntity companion) {
        String skill = "";
        long planId = -1L;
        String failure = "NONE";
        int promiseCount = 0;
        String inventory = "unknown";
        String dest = "";
        int threatCount = 0;
        String threat = "none";
        String lastPlayerMessage = "";
        String lastSpeechText = "";
        String lastCompletedSkill = "";
        String lastCompletedSummary = "";

        // New fields defaults
        String currentGoal = "";
        String currentStep = "";
        String currentTargetEntity = "";
        String currentTargetPos = "";
        List<String> activePromises = List.of();
        List<String> recentEvidence = List.of();
        String confidenceHint = "unknown";
        String nearbyPoiSummary = "";
        String reservedItems = "";

        // ── Brain & Blackboard state ────────────────────────────────────────
        try {
            CompanionBrainV2 brain = companion.getBrainV2();
            if (brain != null) {
                RuntimeBlackboard bb = brain.runtimeBlackboard();
                if (bb != null) {
                    skill = bb.currentSkillName();
                    planId = bb.activePlanId();
                    failure = bb.lastFailureCode();
                    dest = bb.destination();
                    lastPlayerMessage = bb.lastPlayerMessage();
                    lastSpeechText = bb.lastSpeechText();
                    lastCompletedSkill = bb.lastCompletedSkill();
                    lastCompletedSummary = bb.lastCompletedSummary();

                    // Plan awareness
                    currentGoal = !dest.isEmpty() ? dest : skill;
                    currentStep = skill;

                    // Reserved items from resource reservations
                    Map<String, RuntimeBlackboard.Reservation> reservations = bb.snapshotReservations();
                    if (!reservations.isEmpty()) {
                        StringBuilder resSb = new StringBuilder();
                        int shown = 0;
                        for (String key : reservations.keySet()) {
                            if (shown >= 5) break;
                            if (shown > 0) resSb.append(", ");
                            resSb.append(key);
                            shown++;
                        }
                        reservedItems = resSb.toString();
                    }

                    // Evidence from recent completions and failures
                    recentEvidence = buildRecentEvidence(bb);

                    // Confidence hint based on failure state and stuck status
                    confidenceHint = deriveConfidence(bb);
                }

                // Promise count
                promiseCount = brain.dialogueGenerator() != null
                    ? brain.dialogueGenerator().pendingCount() : 0;

                // Active execution context for target entity/pos
                try {
                    SkillExecutorV2 executor = brain.skillExecutor();
                    if (executor != null) {
                        Map<UUID, SkillExecutorV2.SkillExecution> active = executor.activeExecutions();
                        if (!active.isEmpty()) {
                            SkillExecutorV2.SkillExecution first = active.values().iterator().next();
                            SkillContext ctx = first.context();
                            if (ctx.hasTargetEntity()) {
                                currentTargetEntity = ctx.targetEntityId().toString();
                            }
                            if (ctx.hasTargetPos()) {
                                BlockPos tp = ctx.targetPos();
                                currentTargetPos = tp.getX() + "," + tp.getY() + "," + tp.getZ();
                            }
                        }
                    }
                } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage()); }
            }
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage()); }

        // ── Inventory ───────────────────────────────────────────────────────
        try {
            InventoryController inv = companion.getInventoryController();
            if (inv != null) {
                Map<String, Integer> counts = inv.snapshotStoredItemCounts();
                if (counts.isEmpty()) {
                    inventory = "empty";
                } else {
                    StringBuilder sb = new StringBuilder();
                    int shown = 0;
                    for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                        if (shown >= 8) break;
                        if (shown > 0) sb.append(", ");
                        sb.append(entry.getKey()).append("x").append(entry.getValue());
                        shown++;
                    }
                    inventory = sb.toString();
                }
            }
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage()); }

        // ── Perception ──────────────────────────────────────────────────────
        try {
            CompanionPerceptionSnapshot perception = companion.getPerceptionSnapshot();
            if (perception != null) {
                threatCount = perception.nearbyHostileCount();
                if (perception.nearbyEntities() != null) {
                    for (String entity : perception.nearbyEntities()) {
                        String lower = entity.toLowerCase(java.util.Locale.ROOT);
                        if (lower.contains("zombie") || lower.contains("skeleton") || lower.contains("creeper")
                            || lower.contains("spider") || lower.contains("enderman") || lower.contains("witch")
                            || lower.contains("blaze") || lower.contains("warden")
                            || lower.contains("pillager") || lower.contains("phantom") || lower.contains("drowned")
                            || lower.contains("husk") || lower.contains("stray") || lower.contains("vindicator")
                            || lower.contains("evoker") || lower.contains("ravager") || lower.contains("vex")
                            || lower.contains("hoglin") || lower.contains("piglin_brute") || lower.contains("shulker")
                            || lower.contains("guardian") || lower.contains("elder_guardian")) {
                            threat = entity;
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage()); }

        // ── POI awareness ───────────────────────────────────────────────────
        try {
            MemorySystem mem = companion.getMemorySystem();
            if (mem != null) {
                BlockPos companionPos = companion.getBlockPos();
                nearbyPoiSummary = buildNearbyPoiSummary(mem, companionPos);
            }
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage()); }

        // ── Active promises (from pending speech queue as proxy) ─────────────
        // Real promise tracking would come from a PromiseLedger; for now
        // we treat pending speech items and active plan as implicit promises.
        try {
            if (promiseCount > 0 || !skill.isEmpty()) {
                List<String> promises = new ArrayList<>();
                if (!skill.isEmpty()) {
                    promises.add("executing:" + skill);
                }
                if (!dest.isEmpty()) {
                    promises.add("heading:" + dest);
                }
                activePromises = Collections.unmodifiableList(promises);
            }
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage()); }

        // Autonomy awareness
        String autonomyGoal = "";
        String autonomyGoalReason = "";
        String autonomyIntentSource = "";
        int autonomyActiveIntentCount = 0;
        String autonomyCriticStatus = "";
        try {
            var brain2 = companion.getBrainV2();
            if (brain2 != null && brain2.autonomyLoop() != null) {
                var loop = brain2.autonomyLoop();
                var deliberator = loop.deliberator();
                if (deliberator.currentGoal() != null) {
                    var goal = deliberator.currentGoal();
                    autonomyGoal = goal.description();
                    autonomyIntentSource = goal.type().name();
                }
                var decisions = deliberator.recentDecisions();
                if (!decisions.isEmpty()) {
                    autonomyGoalReason = decisions.getLast().reason();
                }
                autonomyActiveIntentCount = loop.arena().activeCount();
                autonomyCriticStatus = loop.critic().statusSummary();
            }
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage()); }

        return new SharedTruth(
            skill, planId, failure, promiseCount, inventory, dest, threatCount, threat,
            lastPlayerMessage, lastSpeechText, lastCompletedSkill, lastCompletedSummary,
            currentGoal, currentStep, currentTargetEntity, currentTargetPos,
            activePromises, recentEvidence, confidenceHint, nearbyPoiSummary, reservedItems,
            autonomyGoal, autonomyGoalReason, autonomyIntentSource,
            autonomyActiveIntentCount, autonomyCriticStatus
        );
    }

    // ── Private helpers ─────────────────────────────────────────────────────

    private static List<String> buildRecentEvidence(RuntimeBlackboard bb) {
        List<String> evidence = new ArrayList<>(5);
        try {
            String lastSkill = bb.lastCompletedSkill();
            String lastSummary = bb.lastCompletedSummary();
            String lastFailCode = bb.lastFailureCode();

            if (!lastSkill.isEmpty()) {
                evidence.add("completed:" + lastSkill + "=" + (lastSummary.isEmpty() ? "ok" : lastSummary));
            }
            if (!"NONE".equals(lastFailCode)) {
                evidence.add("failure:" + lastFailCode + "=" + bb.lastFailureSummary());
            }
            String lastReplan = bb.lastReplanReason();
            if (!"NONE".equals(lastReplan)) {
                evidence.add("replan:" + lastReplan);
            }
            String safetyRejection = bb.lastSafetyRejection();
            if (!"NONE".equals(safetyRejection)) {
                evidence.add("safety:" + safetyRejection);
            }
        } catch (Exception e) { AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage()); }
        return Collections.unmodifiableList(evidence);
    }

    private static String deriveConfidence(RuntimeBlackboard bb) {
        try {
            String failCode = bb.lastFailureCode();
            String stuckPhase = bb.stuckPhase();
            int stuckTicks = bb.stuckTicks();

            if (stuckTicks > 100) return "low";
            if (!"NONE".equals(stuckPhase) && !"NONE".equals(failCode)) return "low";
            if (!"NONE".equals(failCode)) return "medium";
            if (bb.lastSkillSuccessTick() > 0) return "high";
            return "medium";
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[SharedTruth] capture error: {}", e.getMessage());
            return "unknown";
        }
    }

    private static String buildNearbyPoiSummary(MemorySystem mem, BlockPos origin) {
        List<PointOfInterestMemory> allPois = mem.snapshotPointsOfInterest();
        if (allPois.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        int shown = 0;
        double maxDist = 64.0;

        for (PointOfInterestMemory poi : allPois) {
            if (shown >= 5) break;
            double dist = Math.sqrt(poi.position().getSquaredDistance(origin));
            if (dist > maxDist) continue;
            if (shown > 0) sb.append("; ");
            sb.append(poi.kind()).append(":").append(poi.label())
              .append("@").append(String.format("%.0f", dist)).append("m");
            shown++;
        }

        return sb.toString();
    }
}
