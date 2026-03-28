package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.ai.emotion.EmotionState;

/**
 * 감정에 따른 점프 행동.
 * EXCITED → 가끔 기쁨 점프. HAPPY → 드물게 점프. 나머지 → 점프 안 함.
 *
 * TODO: This controller only handles emotion-based jumps. It does NOT handle
 *       navigation-related jumping (e.g., jumping over 1-block gaps or fences
 *       while following the player). Navigation jump logic should be added here
 *       or in a separate NavigationJumpController that checks the path ahead
 *       for 1-block gaps/obstacles and triggers jumps proactively.
 */
public final class CompanionJumpController {
    private static final int EXCITED_JUMP_INTERVAL = 100;
    private static final int HAPPY_JUMP_INTERVAL = 300;

    private int cooldown;

    public void tick(CompanionEntity companion, EmotionState emotion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        if (emotion == EmotionState.EXCITED) {
            companion.getJumpControl().setActive();
            this.cooldown = EXCITED_JUMP_INTERVAL;
        } else if (emotion == EmotionState.HAPPY) {
            companion.getJumpControl().setActive();
            this.cooldown = HAPPY_JUMP_INTERVAL;
        }
    }
}
