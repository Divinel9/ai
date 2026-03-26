package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.ai.CompanionBrainV2;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.InventoryController;

import java.util.Map;

/**
 * Minimal read-only snapshot of runtime state that speech and planning can share.
 * Captured cheaply from BrainV2's existing fields — no new computation.
 */
public record SharedTruth(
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
    String lastCompletedSummary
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
                }
                promiseCount = brain.dialogueGenerator() != null
                    ? brain.dialogueGenerator().pendingCount() : 0;
            }
        } catch (Exception ignored) { /* safety */ }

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
        } catch (Exception ignored) { /* safety */ }

        try {
            CompanionPerceptionSnapshot perception = companion.getPerceptionSnapshot();
            if (perception != null) {
                threatCount = perception.nearbyHostileCount();
                if (perception.nearbyEntities() != null) {
                    for (String entity : perception.nearbyEntities()) {
                        String lower = entity.toLowerCase(java.util.Locale.ROOT);
                        if (lower.contains("zombie") || lower.contains("skeleton") || lower.contains("creeper")
                            || lower.contains("spider") || lower.contains("enderman") || lower.contains("witch")
                            || lower.contains("blaze") || lower.contains("warden")) {
                            threat = entity;
                            break;
                        }
                    }
                }
            }
        } catch (Exception ignored) { /* safety */ }

        return new SharedTruth(skill, planId, failure, promiseCount, inventory, dest, threatCount, threat,
            lastPlayerMessage, lastSpeechText, lastCompletedSkill, lastCompletedSummary);
    }
}
