package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.personality.SocialStyle;

/**
 * 대화 페이스 제어기.
 * 너무 자주 말하지 않도록 제한 (최소 100틱 간격),
 * 격렬한 전투 중 침묵, 유휴 시 말 많이,
 * 수다 설정에 따른 조절.
 */
public final class DialoguePaceController {
    public static final String STATUS_PACE = "dialogue:pace";
    public static final long MIN_SPEAK_GAP_TICKS = 100L;
    public static final long COMBAT_SPEAK_GAP_TICKS = 200L;
    public static final long IDLE_SPEAK_GAP_TICKS = 60L;
    public static final double TALKATIVENESS_DEFAULT = 1.0D;
    public static final double TALKATIVENESS_MIN = 0.1D;
    public static final double TALKATIVENESS_MAX = 3.0D;

    private long lastSpeakTick = Long.MIN_VALUE;
    private double talkativenessMultiplier = TALKATIVENESS_DEFAULT;

    public boolean canSpeak(long currentTick, boolean inCombat, boolean isIdle) {
        try {
            if (this.lastSpeakTick == Long.MIN_VALUE) {
                return true;
            }
            long gap = computeGap(inCombat, isIdle);
            return currentTick - this.lastSpeakTick >= gap;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialoguePaceController: canSpeak failed", e);
            return true;
        }
    }

    public boolean shouldSuppressInCombat(boolean inIntenseCombat) {
        return inIntenseCombat;
    }

    public void recordSpeak(long currentTick) {
        this.lastSpeakTick = currentTick;
    }

    public boolean trySpeak(long currentTick, boolean inCombat, boolean isIdle) {
        try {
            if (shouldSuppressInCombat(inCombat)) {
                return false;
            }
            if (!canSpeak(currentTick, inCombat, isIdle)) {
                return false;
            }
            recordSpeak(currentTick);
            return true;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialoguePaceController: trySpeak failed", e);
            return false;
        }
    }

    public void setTalkativeness(double multiplier) {
        this.talkativenessMultiplier = Math.max(TALKATIVENESS_MIN, Math.min(TALKATIVENESS_MAX, multiplier));
    }

    public void applyStyle(SocialStyle style) {
        try {
            SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
            this.talkativenessMultiplier = resolved.dialogueFrequencyMultiplier();
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DialoguePaceController: applyStyle failed", e);
        }
    }

    public double getTalkativeness() {
        return this.talkativenessMultiplier;
    }

    public String getStatusCode() {
        return STATUS_PACE + ":multiplier=" + String.format("%.2f", this.talkativenessMultiplier);
    }

    private long computeGap(boolean inCombat, boolean isIdle) {
        long baseGap;
        if (inCombat) {
            baseGap = COMBAT_SPEAK_GAP_TICKS;
        } else if (isIdle) {
            baseGap = IDLE_SPEAK_GAP_TICKS;
        } else {
            baseGap = MIN_SPEAK_GAP_TICKS;
        }
        double adjusted = baseGap / Math.max(TALKATIVENESS_MIN, this.talkativenessMultiplier);
        return Math.max(20L, Math.round(adjusted));
    }
}
