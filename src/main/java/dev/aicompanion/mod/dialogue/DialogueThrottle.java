package dev.aicompanion.mod.dialogue;

/**
 * 전역 대화 쿨다운.
 * 동료가 너무 자주 말하지 않도록 제한합니다.
 * 모든 채팅/음성 출력 전에 canSpeak()을 확인하세요.
 */
public final class DialogueThrottle {
    private static final long MIN_SPEAK_INTERVAL_TICKS = 60L; // 3초
    private static final long COMBAT_SPEAK_INTERVAL_TICKS = 40L; // 전투 중 2초
    private static final int MAX_MESSAGES_PER_MINUTE = 8; // 1분에 최대 8개

    private long lastSpeakTick = Long.MIN_VALUE;
    private int messagesThisMinute = 0;
    private long minuteStartTick = 0L;

    /**
     * 지금 말해도 되는지 확인.
     * @param currentTick 현재 게임 틱
     * @param inCombat 전투 중인지
     * @return true면 말해도 됨
     */
    public boolean canSpeak(long currentTick, boolean inCombat) {
        // 분당 제한 리셋
        if (currentTick - this.minuteStartTick >= 1200L) {
            this.messagesThisMinute = 0;
            this.minuteStartTick = currentTick;
        }

        // 분당 최대 초과
        if (this.messagesThisMinute >= MAX_MESSAGES_PER_MINUTE) {
            return false;
        }

        // 최소 간격 체크
        long interval = inCombat ? COMBAT_SPEAK_INTERVAL_TICKS : MIN_SPEAK_INTERVAL_TICKS;
        return currentTick - this.lastSpeakTick >= interval;
    }

    /**
     * 말했음을 기록.
     */
    public void recordSpeak(long currentTick) {
        this.lastSpeakTick = currentTick;
        this.messagesThisMinute++;
    }

    /**
     * canSpeak 확인 + 기록을 한번에.
     */
    public boolean trySpeak(long currentTick, boolean inCombat) {
        if (!canSpeak(currentTick, inCombat)) {
            return false;
        }
        recordSpeak(currentTick);
        return true;
    }
}
