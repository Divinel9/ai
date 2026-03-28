package dev.aicompanion.mod.diagnostic;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.SharedTruth;
import dev.aicompanion.mod.skill.SkillResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Checks if the companion's speech matches its actual actions.
 * <p>
 * This is a DIAGNOSTIC-ONLY system. It logs violations but NEVER blocks speech delivery.
 * Violations are fed back into RuntimeStats for FeelScore grounding calculation.
 */
public final class TruthChecker {

    private LatencyTracer latencyTracer;

    /**
     * Wires in a LatencyTracer so truth violations are recorded per-trace.
     * Optional — if not set, violations are only logged.
     */
    public void setLatencyTracer(LatencyTracer tracer) {
        this.latencyTracer = tracer;
    }

    public enum Violation {
        CLAIMED_MOVING_BUT_STATIONARY,    // "가는 중" but no MOVE lane acquired
        CLAIMED_DONE_BUT_FAILED,          // "끝났어요" but skill failed
        CLAIMED_GAVE_BUT_DIDNT,           // "드렸어요" but no give_item skill
        CLAIMED_DESTINATION_NO_POI,       // "집으로 갑니다" but no home POI
        PROMISED_BUT_NO_ACTION,           // said something but no skill started
        FALSE_SUCCESS_REPORT,             // "성공!" but result was FAILED
        CLAIMED_ITEM_NOT_IN_INVENTORY,    // referenced item but inventory doesn't have it
        CONTRADICTS_EVIDENCE,             // speech contradicts recent evidence
        CONFIDENCE_MISMATCH,              // high-confidence speech when confidence is low
        CLAIMED_AUTONOMY_BUT_NO_GOAL,     // "자율"/"혼자"/"스스로" but no autonomy goal active
        CLAIMED_MOVING_BUT_NO_MOVE_SKILL, // "가는 중"/"이동" but no movement skill active
        CLAIMED_COMPLETED_BUT_NOTHING     // "완료"/"끝났" but no lastCompletedSkill
    }

    // ── Korean pattern groups ───────────────────────────────────────────────

    private static final String[] MOVING_PATTERNS = {
        "가는 중", "가고 있어", "이동", "따라갈", "갈게", "가자", "쪽으로"
    };

    private static final String[] DONE_PATTERNS = {
        "했어", "완료", "끝났", "성공", "해냈", "다 됐"
    };

    private static final String[] GIVE_PATTERNS = {
        "드릴게", "줄게", "줬어", "드렸어", "여기!", "받아"
    };

    private static final String[] HOME_PATTERNS = {
        "집으로", "집에"
    };

    // ── Check ───────────────────────────────────────────────────────────────

    /**
     * Checks speech text against current runtime state for truth violations.
     *
     * @param speechText   the speech text about to be delivered
     * @param currentSkill the currently active skill name (or empty/"idle")
     * @param lastResult   the most recent skill result (may be null)
     * @param bb           the runtime blackboard for state queries
     * @param laneClaims   current lane claims snapshot from ControlArbiter
     * @return list of detected violations (empty if speech is truthful)
     */
    public List<Violation> check(
            String speechText,
            String currentSkill,
            SkillResult lastResult,
            RuntimeBlackboard bb,
            Map<ControlLane, ControlArbiter.LaneClaim> laneClaims) {

        if (speechText == null || speechText.isBlank()) {
            return List.of();
        }

        List<Violation> violations = new ArrayList<>();

        // Rule 1: Claims moving but no MOVE lane acquired
        if (containsAny(speechText, MOVING_PATTERNS)) {
            boolean hasMoveLane = laneClaims != null && laneClaims.containsKey(ControlLane.MOVE);
            if (!hasMoveLane) {
                violations.add(Violation.CLAIMED_MOVING_BUT_STATIONARY);
            }
        }

        // Rule 2: Claims done/success but last result was FAILED
        if (containsAny(speechText, DONE_PATTERNS)) {
            if (lastResult != null && lastResult.status() == SkillResult.Status.FAILED) {
                violations.add(Violation.CLAIMED_DONE_BUT_FAILED);
            }
        }

        // Rule 3: Claims giving item but give_item is not the current skill
        if (containsAny(speechText, GIVE_PATTERNS)) {
            if (currentSkill == null || !currentSkill.contains("give")) {
                violations.add(Violation.CLAIMED_GAVE_BUT_DIDNT);
            }
        }

        // Rule 4: Claims going home but no destination set that contains "home"/"shelter"
        if (containsAny(speechText, HOME_PATTERNS)) {
            String dest = bb != null ? bb.destination() : "";
            if (dest == null || dest.isBlank()) {
                violations.add(Violation.CLAIMED_DESTINATION_NO_POI);
            }
        }

        // Rule 5: Said "성공!" explicitly but last result was FAILED
        if (speechText.contains("성공")) {
            if (lastResult != null && lastResult.status() == SkillResult.Status.FAILED) {
                violations.add(Violation.FALSE_SUCCESS_REPORT);
            }
        }

        return violations;
    }

    /**
     * Logs all violations and feeds them into RuntimeStats.
     * Returns true if the speech was truthful (no violations).
     */
    public boolean logAndRecord(
            List<Violation> violations,
            String speechText,
            String currentSkill,
            SkillResult lastResult,
            RuntimeStats stats) {

        if (violations.isEmpty()) {
            if (stats != null) {
                stats.recordSpeech(true);
            }
            return true;
        }

        for (Violation v : violations) {
            String lastStatus = lastResult != null ? lastResult.status().name() : "NONE";
            AiCompanionMod.LOGGER.warn(
                "[TRUTH-CHECK] VIOLATION: {} speech=\"{}\" skill={} lastStatus={}",
                v.name(), truncate(speechText, 40), currentSkill, lastStatus
            );
            if (latencyTracer != null) {
                latencyTracer.recordTruthMismatch(v.name());
            }
        }

        if (stats != null) {
            stats.recordSpeech(false);
        }
        return false;
    }

    // ── Korean pattern groups for enhanced checks ─────────────────────────

    private static final String[] ITEM_CLAIM_PATTERNS = {
        "있어", "갖고 있", "가지고", "인벤토리에"
    };

    private static final String[] HIGH_CONFIDENCE_PATTERNS = {
        "확실해", "반드시", "꼭", "100%", "분명히", "틀림없이"
    };

    private static final String[] AUTONOMY_PATTERNS = {
        "자율", "혼자", "스스로"
    };

    private static final String[] MOVING_CLAIM_PATTERNS = {
        "가는 중", "이동"
    };

    private static final String[] COMPLETION_PATTERNS = {
        "완료", "끝났"
    };

    private static final String[] MOVEMENT_SKILLS = {
        "goto", "follow", "explore", "flee", "move", "patrol", "regroup"
    };

    // ── Enhanced check with SharedTruth ─────────────────────────────────────

    /**
     * Enhanced truth-check that uses SharedTruth for deeper violation detection.
     * Falls back to the basic check if truth is null.
     */
    public List<Violation> checkWithTruth(
            String speechText,
            SharedTruth truth,
            SkillResult lastResult,
            RuntimeBlackboard bb,
            Map<ControlLane, ControlArbiter.LaneClaim> laneClaims) {

        String currentSkill = truth != null ? truth.currentSkill() : (bb != null ? bb.currentSkillName() : "");
        List<Violation> violations = new ArrayList<>(check(speechText, currentSkill, lastResult, bb, laneClaims));

        if (truth == null || speechText == null || speechText.isBlank()) {
            return violations;
        }

        // Rule 6: Claims having item but inventory doesn't show it
        if (containsAny(speechText, ITEM_CLAIM_PATTERNS)) {
            String inv = truth.inventorySummary();
            if ("empty".equals(inv) || "unknown".equals(inv)) {
                violations.add(Violation.CLAIMED_ITEM_NOT_IN_INVENTORY);
            }
        }

        // Rule 7: High-confidence speech when confidence is actually low
        if (containsAny(speechText, HIGH_CONFIDENCE_PATTERNS)) {
            String confidence = truth.confidenceHint();
            if ("low".equals(confidence)) {
                violations.add(Violation.CONFIDENCE_MISMATCH);
            }
        }

        // Rule 8: Claims contradicting recent evidence
        List<String> evidence = truth.recentEvidence();
        if (evidence != null && !evidence.isEmpty()) {
            // If speech claims success but evidence shows failure
            if (containsAny(speechText, DONE_PATTERNS)) {
                for (String ev : evidence) {
                    if (ev.startsWith("failure:")) {
                        violations.add(Violation.CONTRADICTS_EVIDENCE);
                        break;
                    }
                }
            }
        }

        // Rule 9: Claims autonomous action but no autonomy goal is active
        if (containsAny(speechText, AUTONOMY_PATTERNS)) {
            String autonomyGoal = truth.autonomyGoal();
            if (autonomyGoal == null || autonomyGoal.isBlank()) {
                violations.add(Violation.CLAIMED_AUTONOMY_BUT_NO_GOAL);
            }
        }

        // Rule 10: Claims moving/traveling but no movement-related skill active
        if (containsAny(speechText, MOVING_CLAIM_PATTERNS)) {
            String skill = truth.currentSkill();
            if (skill == null || !containsAny(skill.toLowerCase(java.util.Locale.ROOT), MOVEMENT_SKILLS)) {
                violations.add(Violation.CLAIMED_MOVING_BUT_NO_MOVE_SKILL);
            }
        }

        // Rule 11: Claims completion but no lastCompletedSkill recorded
        if (containsAny(speechText, COMPLETION_PATTERNS)) {
            String lastCompleted = truth.lastCompletedSkill();
            if (lastCompleted == null || lastCompleted.isBlank()) {
                violations.add(Violation.CLAIMED_COMPLETED_BUT_NOTHING);
            }
        }

        return violations;
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private static boolean containsAny(String text, String[] patterns) {
        for (String pattern : patterns) {
            if (text.contains(pattern)) {
                return true;
            }
        }
        return false;
    }

    private static String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
