package dev.aicompanion.mod.diagnostic;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.RuntimeBlackboard;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.ControlLane;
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

    public enum Violation {
        CLAIMED_MOVING_BUT_STATIONARY,    // "가는 중" but no MOVE lane acquired
        CLAIMED_DONE_BUT_FAILED,          // "끝났어요" but skill failed
        CLAIMED_GAVE_BUT_DIDNT,           // "드렸어요" but no give_item skill
        CLAIMED_DESTINATION_NO_POI,       // "집으로 갑니다" but no home POI
        PROMISED_BUT_NO_ACTION,           // said something but no skill started
        FALSE_SUCCESS_REPORT              // "성공!" but result was FAILED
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
        }

        if (stats != null) {
            stats.recordSpeech(false);
        }
        return false;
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
